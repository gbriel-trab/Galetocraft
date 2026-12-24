package br.galetocraft.meta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.desafio.Escada;
import br.galetocraft.jogador.Recados;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Cartela do terreiro: ouve o jogo, carimba as metas cumpridas e, com três em linha, dá ao Bando a XP de uma vitória e põe
 * outra {@link Cartela} no lugar. Tudo aqui é do servidor.
 * <p>
 * O carimbo é guardado na hora. O prêmio espera a Rinha e a cena do fim dela acabarem; se o jogador sair antes, a cartela
 * cheia fica guardada e é paga quando ele voltar.
 */
public final class Cartelas {
	/** A festa da Torcida: por quantos ticks, e as cores das penas que caem. */
	private static final int FESTA = 50;
	private static final int[] PENAS = { 0xC8372D, 0xFFC23D, 0xF6E8C4, 0x4F8F3A, 0xE07A2A };

	/** Quem fechou uma linha e ainda não recebeu; o valor diz se ela se fechou no meio de uma Rinha (captura). */
	private static final Map<UUID, Boolean> A_PAGAR = new HashMap<>();
	private static final Map<UUID, Integer> FESTAS = new HashMap<>();

	/** Nos testes do jogo ela fica parada, menos na cena dela: um carimbo sorteado daria XP no meio de uma conta de outra cena. */
	private static volatile boolean parada;

	private Cartelas() {}

	/** Servidor → cliente: estas metas acabaram de ganhar o carimbo. */
	public record Carimbou(List<String> metas) implements CustomPacketPayload {
		public static final Type<Carimbou> TIPO = new Type<>(GaletocraftMod.id("cartela_carimbou"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Carimbou> CODEC = StreamCodec.composite(
				ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(Cartela.CASAS)), Carimbou::metas, Carimbou::new);

		@Override
		public Type<Carimbou> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Cartela do terreiro: {}", Cartela.TIPO);
		PayloadTypeRegistry.playS2C().register(Carimbou.TIPO, Carimbou.CODEC);
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> entrou(conexao.getPlayer()));
		ServerPlayerEvents.LEAVE.register(p -> {
			A_PAGAR.remove(p.getUUID());
			FESTAS.remove(p.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			A_PAGAR.clear();
			FESTAS.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(Cartelas::tick);
		EventosRinha.TERMINOU.register(Cartelas::terminou);
		EventosRinha.CAPTUROU.register((jogador, novo, especieNova, naRinha) -> cumpriu(jogador, Set.of(MetaDaCartela.CAPTURA)));
	}

	/** Quem chega (de um mundo antigo, também) já tem cartela. A que ficou cheia da outra vez é paga agora. */
	private static void entrou(ServerPlayer jogador) {
		final Cartela c = Cartela.de(jogador);
		if (!c.vale())
			trocar(jogador, c.fechadas());
		else if (c.fechou())
			A_PAGAR.put(jogador.getUUID(), false);
	}

	private static void trocar(ServerPlayer jogador, int fechadas) {
		jogador.setAttached(Cartela.TIPO, Cartela.nova(quem(jogador), fechadas, new Random(jogador.getRandom().nextLong())));
	}

	static MetaDaCartela.Quem quem(ServerPlayer jogador) {
		final Descobertas sabe = Descobertas.de(jogador);
		return new MetaDaCartela.Quem(EquipeTreinador.de(jogador).equipe(), Escada.de(jogador).recorde() > 0, e -> sabe.conhecimento(e) == Descobertas.Conhecimento.CAPTURADA);
	}

	private static void terminou(EventosRinha.Resultado r) {
		final ServerPlayer p = r.jogador();
		if (Boolean.TRUE.equals(A_PAGAR.replace(p.getUUID(), false)))
			return; // a captura desta mesma Rinha já fechou a linha
		if (Cartela.de(p).fechou()) // a linha de outra Rinha, que ele emendou nesta sem esperar a festa
			pagar(p);
		final Descobertas sabe = Descobertas.de(p);
		final boolean escuro = p.level().isDarkOutside(), noite = noite(escuro, p.level().getDayTime());
		cumpriu(p, MetaDaCartela.cumpridas(new MetaDaCartela.Caso(r, (escuro || p.level().isBrightOutside()) && !noite, noite, EquipeTreinador.de(p).equipe(),
				e -> sabe.conhecimento(e) == Descobertas.Conhecimento.CAPTURADA)));
	}

	/** De noite mesmo? Um temporal ao meio-dia também escurece o céu, e quem vence nele venceu de dia. */
	static boolean noite(boolean escuro, long hora) {
		return escuro && Math.floorMod(hora, 24000L) >= 12000;
	}

	/** O jogador fez estas coisas agora: carimba as que estão na cartela dele. */
	static void cumpriu(ServerPlayer jogador, Set<MetaDaCartela> metas) {
		final Cartela antes = Cartela.de(jogador);
		if (parada || !antes.vale() || antes.fechou())
			return;
		final Cartela depois = antes.carimbar(metas);
		if (depois == antes)
			return;
		jogador.setAttached(Cartela.TIPO, depois);
		if (ServerPlayNetworking.canSend(jogador, Carimbou.TIPO))
			ServerPlayNetworking.send(jogador, new Carimbou(IntStream.range(0, Cartela.CASAS).filter(i -> depois.feita(i) && !antes.feita(i)).mapToObj(depois.metas()::get).toList()));
		if (depois.fechou())
			A_PAGAR.put(jogador.getUUID(), GerenciadorRinhas.emRinha(jogador));
	}

	/** Os três em linha dele estão na tela, ou vêm já: quem tem outro letreiro grande para mostrar espera. */
	public static boolean emFesta(ServerPlayer jogador) {
		return A_PAGAR.containsKey(jogador.getUUID()) || FESTAS.containsKey(jogador.getUUID());
	}

	private static void tick(MinecraftServer servidor) {
		for (UUID id : List.copyOf(A_PAGAR.keySet())) {
			final ServerPlayer p = servidor.getPlayerList().getPlayer(id);
			if (p == null)
				A_PAGAR.remove(id);
			else if (p.isAlive() && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p))
				pagar(p);
		}
		FESTAS.entrySet().removeIf(f -> {
			final ServerPlayer p = servidor.getPlayerList().getPlayer(f.getKey());
			if (p == null)
				return true;
			festejar(p, f.getValue());
			if (f.setValue(f.getValue() + 1) < FESTA)
				return false;
			if (ColoEMontaria.levando(p)) // já estava com um no braço quando esta cartela chegou: não precisa guardar e pegar de novo
				cumpriu(p, Set.of(MetaDaCartela.COLO));
			return true;
		});
	}

	/** Três em linha: outra cartela no lugar, a XP para o Bando e o grito da Torcida. */
	private static void pagar(ServerPlayer jogador) {
		A_PAGAR.remove(jogador.getUUID());
		final Cartela cheia = Cartela.de(jogador);
		if (!cheia.fechou())
			return;
		XpBando.cartela(jogador);
		final int fechadas = cheia.fechadas() + 1;
		trocar(jogador, fechadas);
		final Tinta tinta = Tinta.de(fechadas);
		final boolean outra = tinta.cartelas == fechadas;
		final Component nome = Textos.t("cartela.tinta." + tinta.id()).withColor(tinta.cor);
		if (outra)
			Recados.avisar(jogador, Recados.Assunto.CARTELA, Textos.t("cartela.tinta_nova.chat", fechadas, nome), ChatFormatting.GOLD, false, null);
		jogador.connection.send(new ClientboundSetTitlesAnimationPacket(5, 45, 15));
		jogador.connection.send(new ClientboundSetSubtitleTextPacket((outra ? Textos.t("cartela.tinta_nova", nome) : Textos.t("cartela.veio_outra")).withStyle(ChatFormatting.WHITE)));
		jogador.connection.send(new ClientboundSetTitleTextPacket(Textos.t("cartela.tres_em_linha").withStyle(ChatFormatting.GOLD)));
		FESTAS.put(jogador.getUUID(), 0);
	}

	/** A Torcida grita e chovem penas em volta dele. */
	private static void festejar(ServerPlayer p, int tick) {
		final ServerLevel mundo = (ServerLevel) p.level();
		if (tick == 0)
			mundo.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.8f, 1.2f);
		// umas dez vozes, cada uma no seu tom: juntas elas soam como a arquibancada inteira
		if (tick < 24 && tick % 2 == 0)
			mundo.playSound(null, p.blockPosition(), ModSons.VOZ, SoundSource.PLAYERS, 0.8f, 0.9f + mundo.getRandom().nextFloat() * 0.6f);
		if (tick < 30) {
			// um pouco para a frente: em primeira pessoa, pena que cai na nuca ninguém vê
			final Vec3 onde = p.position().add(p.getViewVector(1).multiply(1, 0, 1).normalize().scale(1.6)).add(0, p.getBbHeight() + 1.1, 0);
			for (int i = 0; i < 3; i++)
				mundo.sendParticles(ParticulasRinha.pena(PENAS[mundo.getRandom().nextInt(PENAS.length)]), onde.x, onde.y, onde.z, 1, 1.5, 0.35, 1.5, 0.05);
		}
	}

	/** Só para o teste automático: liga ou para a cartela de todos. */
	public static void testeParar(boolean parar) {
		parada = parar;
	}

	/** Só para o teste automático: esta cartela no lugar da que ele tem. */
	public static void testePor(ServerPlayer jogador, List<String> metas, int feitas, int fechadas) {
		jogador.setAttached(Cartela.TIPO, new Cartela(metas, feitas, fechadas));
	}
}
