package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.jogador.Recados;
import br.galetocraft.registro.ModSons;
import br.galetocraft.meta.Cartelas;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Os quadros das alas: quem já capturou um de cada da turma ganha o retrato dela, uma vez só por ala. É o quadro do próprio
 * Minecraft com a pintura presa nele ({@code painting_variant/ala_*.json}, desenhos de {@code ferramentas/gerar_quadros.py});
 * as nossas pinturas ficam fora do sorteio do quadro comum. Só enfeite: não dá força nenhuma.
 */
public final class QuadrosDasAlas {
	/** Uma ala e quem é dela (pela principal ou pela secundária), na ordem do Galetário. */
	public record Ala(String slug, List<Especie> turma) {
		/** O nome da ala, na língua de quem lê. */
		public MutableComponent nome() {
			return Textos.t("ala." + slug);
		}

		public int capturados(Descobertas d) {
			return (int) turma.stream().filter(e -> d.conhecimento(e.id()) == Descobertas.Conhecimento.CAPTURADA).count();
		}

		public boolean completa(Descobertas d) {
			return capturados(d) == turma.size();
		}

		public ResourceKey<PaintingVariant> pintura() {
			return ResourceKey.create(Registries.PAINTING_VARIANT, GaletocraftMod.id("ala_" + slug));
		}
	}

	/** De quanto em quanto tempo olha quem espera um quadro (ticks). */
	private static final int INTERVALO = 10;

	/** As alas cujo quadro o jogador já recebeu. Continua ao morrer; só ele fica sabendo. */
	public static final AttachmentType<List<String>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("quadros_das_alas"),
			b -> b.persistent(Codec.STRING.listOf()).initializer(List::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.STRING.listOf()), AttachmentSyncPredicate.targetOnly()));

	private static List<Ala> alas;
	/** Quem talvez tenha quadro a receber; {@code false} = acabou de entrar: entrega sem festa. */
	private static final Map<UUID, Boolean> ESPERANDO = new HashMap<>();

	private QuadrosDasAlas() {}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Quadros das alas: {}", TIPO);
		// quem já tinha a turma toda (mundo antigo, ou saiu antes de receber) recebe ao entrar
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> ESPERANDO.put(conexao.getPlayer().getUUID(), false));
		ServerPlayerEvents.LEAVE.register(p -> ESPERANDO.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> ESPERANDO.clear());
		ServerTickEvents.END_SERVER_TICK.register(QuadrosDasAlas::tick);
	}

	/** As oito alas, da ficha das espécies. Quem não tem ala (Quetzalcocó e Wukocó) e as primeiras formas ficam de fora: quadro que já se ganhou não volta a faltar. */
	public static List<Ala> alas() {
		if (alas == null)
			alas = juntar(DadosGaletocraft.get().adultas());
		return alas;
	}

	static List<Ala> juntar(Iterable<Especie> especies) {
		final Map<String, List<Especie>> turmas = new LinkedHashMap<>();
		for (Especie e : especies)
			if (e.alaPrincipal() != null)
				turmas.computeIfAbsent(slug(e.alaPrincipal()), k -> new ArrayList<>());
		for (Especie e : especies)
			for (String ala : new String[] { e.alaPrincipal(), e.alaSecundaria() })
				if (ala != null)
					turmas.computeIfAbsent(slug(ala), k -> new ArrayList<>()).add(e);
		return turmas.entrySet().stream().map(t -> new Ala(t.getKey(), List.copyOf(t.getValue()))).toList();
	}

	/** "Couraçados" → "couracados": o nome da pintura e da chave de texto. */
	static String slug(String ala) {
		return ala.toLowerCase(Locale.ROOT).replace('ç', 'c').replace('í', 'i');
	}

	/** As alas cujo quadro este jogador já recebeu. */
	public static List<String> recebidos(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, List.of());
	}

	/** As alas completas cujo quadro ainda não foi entregue. */
	static List<Ala> aReceber(Descobertas d, List<String> recebidos) {
		return alas().stream().filter(a -> !recebidos.contains(a.slug()) && a.completa(d)).toList();
	}

	/** Uma espécie acabou de ser capturada: confere as alas assim que o jogador estiver livre. */
	static void aoCapturar(ServerPlayer jogador) {
		ESPERANDO.putIfAbsent(jogador.getUUID(), true);
	}

	private static void tick(MinecraftServer servidor) {
		if (ESPERANDO.isEmpty() || servidor.getTickCount() % INTERVALO != 0)
			return;
		ESPERANDO.entrySet().removeIf(e -> {
			final ServerPlayer p = servidor.getPlayerList().getPlayer(e.getKey());
			// no meio da Rinha, da cena dela, da festa da cartela (um letreiro apagaria o outro), caído ou ainda na tela de carregar
			// (o aviso passaria sem ninguém ler), o quadro espera
			if (p == null || !p.isAlive() || !p.connection.hasClientLoaded() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p) || Cartelas.emFesta(p))
				return p == null;
			entregar(p, e.getValue());
			return true;
		});
	}

	private static void entregar(ServerPlayer jogador, boolean festa) {
		final List<Ala> ganhos = new ArrayList<>();
		final List<String> recebidos = new ArrayList<>(recebidos(jogador));
		boolean noChao = false;
		for (Ala ala : aReceber(Descobertas.de(jogador), recebidos)) {
			final Optional<Holder.Reference<PaintingVariant>> pintura = jogador.registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).get(ala.pintura());
			if (pintura.isEmpty())
				continue; // um pacote de dados tirou a pintura: quando ela voltar, o quadro ainda é dele
			final ItemStack quadro = item(pintura.get());
			// no criativo, a mochila cheia "aceita" o que não cabe e some com ele: por isso olha a vaga antes
			if (jogador.getInventory().getFreeSlot() < 0 || !jogador.getInventory().add(quadro)) {
				jogador.drop(quadro, false);
				noChao = true;
			}
			recebidos.add(ala.slug());
			ganhos.add(ala);
		}
		if (ganhos.isEmpty())
			return;
		jogador.setAttached(TIPO, List.copyOf(recebidos));
		final MutableComponent nomes = Component.empty();
		for (int i = 0; i < ganhos.size(); i++)
			nomes.append(i == 0 ? Component.empty() : i < ganhos.size() - 1 ? Component.literal(", ") : Textos.t("alas.e")).append(ganhos.get(i).nome());
		if (festa) {
			jogador.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 14));
			jogador.connection.send(new ClientboundSetSubtitleTextPacket(nomes.copy().withStyle(ChatFormatting.YELLOW)));
			jogador.connection.send(new ClientboundSetTitleTextPacket(Textos.t("alas.completou").withStyle(ChatFormatting.GOLD)));
			// a Torcida inteira cacareja junto: três vozes de alturas diferentes
			for (float tom : new float[] { 0.85f, 1.2f, 1.55f })
				jogador.level().playSound(null, jogador.blockPosition(), ModSons.VOZ, SoundSource.PLAYERS, 0.9f, tom);
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.1f);
			Recados.avisar(jogador, Recados.Assunto.ALA, Textos.t(ganhos.size() == 1 ? "alas.ganhou" : "alas.ganhou.varios", nomes), ChatFormatting.GOLD, false, null);
		} else {
			jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PAINTING_PLACE, SoundSource.PLAYERS, 1, 1);
			Recados.avisar(jogador, Recados.Assunto.ALA, Textos.t(ganhos.size() == 1 ? "alas.ja_tinha" : "alas.ja_tinha.varios", nomes), ChatFormatting.GOLD, false, null);
		}
		if (noChao)
			GerenciadorRinhas.dizer(jogador, Textos.t("alas.no_chao").withStyle(ChatFormatting.YELLOW));
	}

	// ---------------------------------------------------------------- o quadro

	/** A ala desta pintura, ou null se ela não é nossa. */
	public static Ala daPintura(Holder<PaintingVariant> pintura) {
		for (Ala a : alas())
			if (pintura.is(a.pintura()))
				return a;
		return null;
	}

	/** O quadro (item do Minecraft) com esta pintura nossa presa nele e o nome da ala. */
	public static ItemStack item(Holder<PaintingVariant> pintura) {
		final ItemStack quadro = new ItemStack(Items.PAINTING);
		final Ala ala = daPintura(pintura);
		if (ala != null) {
			quadro.set(DataComponents.PAINTING_VARIANT, pintura);
			quadro.set(DataComponents.ITEM_NAME, Textos.t("alas.quadro", ala.nome()));
		}
		return quadro;
	}

	/** Um quadro de cada ala, para a aba do criativo. */
	public static List<ItemStack> todos(HolderLookup.Provider registros) {
		final var pinturas = registros.lookupOrThrow(Registries.PAINTING_VARIANT);
		return alas().stream().flatMap(a -> pinturas.get(a.pintura()).stream()).map(QuadrosDasAlas::item).toList();
	}

	/** O quadro da ala, tirado do registro (cenas e testes). */
	public static Optional<ItemStack> item(RegistryAccess registros, String slug) {
		return alas().stream().filter(a -> a.slug().equals(slug)).findFirst()
				.flatMap(a -> registros.lookupOrThrow(Registries.PAINTING_VARIANT).get(a.pintura())).map(QuadrosDasAlas::item);
	}
}
