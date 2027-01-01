package br.galetocraft.itens;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.comercio.Papo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mixin.ItemNoChaoAcesso;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.texto.Textos;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Os prêmios que acompanham o jogo inteiro: os Grãos e a Espiga de toda Rinha vencida, o milho dos Mestres e os da coleção. */
public final class Premios {
	/**
	 * O que está em {@code galetocraft_dados/premios.json}.
	 *
	 * @param cada    de quantas em quantas espécies novas vem um prêmio
	 * @param colecao o prêmio de cada vez, na ordem; acabou a lista, vale o último
	 * @param outros  o que vem junto de cada coisa que se vence: "ruina" na primeira vez, "ruina_de_novo" nas outras
	 * @param pedido  um destes, sorteado, em cada pedido das vilas
	 */
	record Lista(int cada, List<String> colecao, Map<String, List<String>> outros, List<String> pedido) {}

	private static final Lista L = ler();
	/** Quantos prêmios da coleção esta pessoa já ganhou. O próprio computador também sabe: o Galetário mostra o próximo. */
	private static final AttachmentType<Integer> COLECAO = AttachmentRegistry.create(GaletocraftMod.id("premios_da_colecao"), b -> b.persistent(Codec.INT).copyOnDeath());
	/** O último dia em que cada Mestre pagou a revanche desta pessoa. */
	private static final AttachmentType<Map<String, Long>> REVANCHES = AttachmentRegistry.create(GaletocraftMod.id("premios_dos_mestres"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath());

	private Premios() {}

	private static Lista ler() {
		try (InputStream in = Premios.class.getResourceAsStream("/galetocraft_dados/premios.json")) {
			if (in == null)
				throw new IllegalStateException("premios.json ausente");
			return new Gson().fromJson(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)), Lista.class);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo premios.json", e);
		}
	}

	public static void registrar() {
		EventosRinha.TERMINOU.register(Premios::daRinha);
		EventosRinha.VENCEU_MESTRE.register(Premios::doMestre);
		ServerPlayConnectionEvents.JOIN.register((ligacao, saida, s) -> s.execute(() -> daColecao(ligacao.getPlayer())));
	}

	/** "2 galetocraft:milho_dourado" ou "2 milho_dourado". */
	public static ItemStack pilha(String texto) {
		final int espaco = texto.indexOf(' ');
		final String id = texto.substring(espaco + 1);
		return new ItemStack(BuiltInRegistries.ITEM.getValue(id.contains(":") ? Identifier.parse(id) : GaletocraftMod.id(id)), Integer.parseInt(texto.substring(0, espaco)));
	}

	/** O prêmio salta daqui e cai no caminho até a pessoa. Só ela pega o que é dela. */
	public static void saltar(ServerLevel mundo, Vec3 onde, ServerPlayer p, List<ItemStack> coisas) {
		final RandomSource sorte = mundo.getRandom();
		final Vec3 ate = p.position().subtract(onde).multiply(1, 0, 1), rumo = ate.lengthSqr() < 1 ? Vec3.ZERO : ate.normalize().scale(0.09);
		for (ItemStack pilha : coisas) {
			final double giro = sorte.nextDouble() * Math.PI * 2, forca = 0.05 + sorte.nextDouble() * 0.09;
			final ItemEntity e = new ItemEntity(mundo, onde.x, onde.y + 0.6, onde.z, pilha, rumo.x + Math.cos(giro) * forca, 0.38 + sorte.nextDouble() * 0.14, rumo.z + Math.sin(giro) * forca);
			e.setTarget(p.getUUID());
			e.setPickUpDelay(30);
			mundo.addFreshEntity(e);
		}
	}

	/** Este item no chão é prêmio de outra pessoa? */
	public static boolean deOutro(ItemEntity i, Player quem) {
		final UUID dono = ((ItemNoChaoAcesso) i).galetocraft$deQuem();
		return dono != null && !dono.equals(quem.getUUID());
	}

	/** As coisas saltam do chão, na frente da pessoa, e vão para ela. */
	private static void saltar(ServerPlayer p, List<ItemStack> coisas) {
		saltar(p.level(), p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(1.6)), p, coisas);
	}

	/** O prêmio que vem junto de uma destas coisas: "ruina", "dono_de_novo"... */
	public static void dar(ServerPlayer p, String qual) {
		saltar(p, L.outros().get(qual).stream().map(Premios::pilha).toList());
	}

	/** O prêmio de quem ganha em movimento, montado: não salta no chão, que ficaria para trás. Vai direto para a mochila, e um aviso diz o nome dele. */
	public static void darNaMao(ServerPlayer p, String qual, String aviso) {
		for (String texto : L.outros().get(qual)) {
			final ItemStack pilha = pilha(texto);
			Recados.avisar(p, Recados.Assunto.TROFEU, Textos.t(aviso, pilha.getHoverName()), ChatFormatting.GOLD, false, null);
			p.getInventory().placeItemBackInInventory(pilha);
		}
	}

	/** Além dos Grãos, cada pedido das vilas traz uma coisa. */
	public static void doPedido(ServerPlayer p) {
		saltar(p, List.of(pilha(L.pedido().get(p.getRandom().nextInt(L.pedido().size())))));
	}

	// ---------------------------------------------------------------- toda Rinha vale

	/** Os Grãos de uma vitória contra alguém deste nível. */
	public static int graos(int nivel) {
		return Numeros.VITORIA_GRAOS + nivel / Numeros.VITORIA_GRAOS_NIVEL;
	}

	/** Quantas vezes os Grãos desta vitória entram: em dobro se quem lutou leva o Cofrinho de Barro. */
	public static int vezesNosGraos(EventosRinha.Resultado r) {
		return r.lutaram().stream().anyMatch(g -> g.leva() == ItemDeRinha.COFRINHO) ? Numeros.COFRINHO_GRAOS : 1;
	}

	private static void daRinha(EventosRinha.Resultado r) {
		final ServerPlayer p = r.jogador();
		if (!p.isAlive() || r.premiadas().isEmpty())
			return;
		if (r.fim() != EventosRinha.Fim.CAPTURA) {
			final int vezes = vezesNosGraos(r), graos = r.premiadas().stream().mapToInt(Premios::graos).sum() * vezes;
			Papo.guardar(p, graos);
			p.displayClientMessage(Textos.t(vezes > 1 ? "premio.graos.cofrinho" : "premio.graos", graos).withStyle(ChatFormatting.GOLD), true);
		}
		final int espigas = (int) r.premiadas().stream().filter(n -> p.getRandom().nextInt(100) < Numeros.VITORIA_ESPIGA).count();
		if (espigas > 0)
			saltar(p, List.of(new ItemStack(ModItens.ESPIGA_PEQUENA, espigas)));
	}

	// ---------------------------------------------------------------- os Mestres

	private static void doMestre(ServerPlayer p, String slug, boolean primeira) {
		if (primeira) {
			dar(p, "mestre");
			return;
		}
		final long hoje = Dia.hoje(p.level());
		final Map<String, Long> pagou = new HashMap<>(p.getAttachedOrElse(REVANCHES, Map.of()));
		final Long antes = pagou.put(slug, hoje);
		if (antes != null && antes == hoje)
			return;
		p.setAttached(REVANCHES, Map.copyOf(pagou));
		dar(p, "mestre_de_novo");
	}

	// ---------------------------------------------------------------- a coleção

	private static ItemStack daVez(int vez) {
		return pilha(L.colecao().get(Math.min(vez, L.colecao().size() - 1)));
	}

	/** O próximo prêmio da coleção de quem tem tantas espécies, e quantas ainda faltam para ele. */
	public record Proximo(ItemStack pilha, int faltam) {}

	/** De quantas em quantas espécies vem um prêmio. */
	public static int cada() {
		return L.cada();
	}

	public static Proximo proximo(int especies) {
		return new Proximo(daVez(especies / L.cada()), L.cada() - especies % L.cada());
	}

	/** Uma espécie nova no Galetário: a cada tantas vem um prêmio. Quem já tinha muitas antes disto recebe os que faltavam. */
	public static void daColecao(ServerPlayer p) {
		if (p.connection == null)
			return;
		final int tem = Descobertas.de(p).capturadas(), merece = tem / L.cada();
		for (int vez = p.getAttachedOrElse(COLECAO, 0); vez < merece; vez++) {
			final ItemStack premio = daVez(vez);
			p.setAttached(COLECAO, vez + 1);
			Recados.avisar(p, Recados.Assunto.TROFEU, Textos.t("premio.colecao", (vez + 1) * L.cada(), premio.getHoverName()), ChatFormatting.GOLD, true, null);
			p.getInventory().placeItemBackInInventory(premio);
		}
	}

	/** Só para as provas: esquece o que já foi pago. */
	public static void testeEsquecer(ServerPlayer p) {
		p.removeAttached(COLECAO);
		p.removeAttached(REVANCHES);
	}

	/** Tudo o que o arquivo diz que se ganha. */
	static List<String> testeTudo() {
		return java.util.stream.Stream.concat(java.util.stream.Stream.concat(L.colecao().stream(), L.pedido().stream()), L.outros().values().stream().flatMap(List::stream)).toList();
	}

	static List<String> testeLista() {
		return L.colecao();
	}

	/** Só para as provas. */
	public static @Nullable Integer testePagos(Player p) {
		return p.getAttached(COLECAO);
	}
}
