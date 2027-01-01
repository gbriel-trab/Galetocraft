package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Noite dos nove Mestres (ideia 23): quem já venceu os nove os chama ao seu terreiro pela página das plumas. De dia fica
 * combinado e eles chegam ao anoitecer; de noite, chegam em seguida. Aqui ficam o convite, os pacotes e a lista das noites
 * em curso; o que acontece em cada uma é com {@link NoiteEmCurso}.
 */
public final class NoiteDosMestres {
	/** Duas rodas não cabem no mesmo terreiro. */
	private static final double ENTRE_RODAS = 48;
	/** O aviso de que falta espaço se repete, no mais, a cada tanto. */
	private static final int REPETE_AVISO = 200;

	/**
	 * O que o jogador combinou.
	 *
	 * @param ultima  o número da última noite em que eles vieram (veja {@link NoiteRegras#noite})
	 * @param marcada a noite para a qual ele chamou (-1 = nenhuma)
	 * @param lugar   onde ele estava quando chamou
	 */
	public record Convite(long ultima, long marcada, Optional<GlobalPos> lugar) {
		static final Codec<Convite> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.optionalFieldOf("ultima", -1L).forGetter(Convite::ultima),
				Codec.LONG.optionalFieldOf("marcada", -1L).forGetter(Convite::marcada),
				GlobalPos.CODEC.optionalFieldOf("lugar").forGetter(Convite::lugar)).apply(i, Convite::new));
		static final Convite NENHUM = new Convite(-1, -1, Optional.empty());
	}

	public static final AttachmentType<Convite> TIPO = AttachmentRegistry.create(GaletocraftMod.id("noite_dos_sete"),
			b -> b.persistent(Convite.CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(Convite.CODEC), AttachmentSyncPredicate.targetOnly()));

	/** O {@link Dia} da última roda deste jogador. */
	private static final AttachmentType<Long> DIA = AttachmentRegistry.create(GaletocraftMod.id("noite_dos_sete_dia"), b -> b.persistent(Codec.LONG).copyOnDeath());

	/** O que o botão da página das plumas pode fazer agora. */
	public enum Situacao {
		/** Falta vencer algum Mestre. */
		FALTA,
		/** É só chamar. */
		LIVRE,
		/** Combinado: eles vêm ao anoitecer. */
		MARCADA,
		/** Esta noite já teve roda. */
		JA_FOI
	}

	/** Cliente → servidor: chamar os Mestres. */
	public record Chamar() implements CustomPacketPayload {
		public static final Type<Chamar> TIPO = new Type<>(GaletocraftMod.id("noite_chamar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chamar> CODEC = StreamCodec.unit(new Chamar());

		@Override
		public Type<Chamar> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: o sorteado mostra o trio dele e espera o jogador escolher o seu. */
	public record Escolher(int mestre, int luta, List<String> trio) implements CustomPacketPayload {
		public static final Type<Escolher> TIPO = new Type<>(GaletocraftMod.id("noite_escolher"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Escolher> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Escolher::mestre,
				ByteBufCodecs.VAR_INT, Escolher::luta, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)),
				Escolher::trio, Escolher::new);

		@Override
		public Type<Escolher> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: o time do jogador, na ordem em que entra. */
	public record Lutar(List<UUID> time) implements CustomPacketPayload {
		public static final Type<Lutar> TIPO = new Type<>(GaletocraftMod.id("noite_lutar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lutar> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(GerenciadorRinhas.TAMANHO_EQUIPE_RINHA)), Lutar::time, Lutar::new);

		@Override
		public Type<Lutar> type() {
			return TIPO;
		}
	}

	private static final Map<UUID, NoiteEmCurso> NOITES = new HashMap<>();

	private NoiteDosMestres() {}

	public static void registrar() {
		NoiteRoda.registrar();
		Presentes.registrar();
		PayloadTypeRegistry.playC2S().register(Chamar.TIPO, Chamar.CODEC);
		PayloadTypeRegistry.playC2S().register(Lutar.TIPO, Lutar.CODEC);
		PayloadTypeRegistry.playS2C().register(Escolher.TIPO, Escolher.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Chamar.TIPO, (p, ctx) -> chamar(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(Lutar.TIPO, (p, ctx) -> {
			final NoiteEmCurso n = NOITES.get(ctx.player().getUUID());
			if (n != null)
				n.lutar(ctx.player(), p.time());
		});
		ServerTickEvents.END_SERVER_TICK.register(NoiteDosMestres::tick);
		ServerPlayerEvents.LEAVE.register(p -> desfazer(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> List.copyOf(NOITES.keySet()).forEach(NoiteDosMestres::desfazer));
		// uma Rinha interrompida (morte, saída) não passa por aqui: a noite se desfaz pelo próprio tick
		EventosRinha.TERMINOU.register(r -> {
			final NoiteEmCurso n = NOITES.get(r.jogador().getUUID());
			if (n != null)
				n.terminou(r);
		});
	}

	public static Convite convite(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, Convite.NENHUM);
	}

	/**
	 * O que dá para fazer agora. Vale nos dois lados: o cliente também sabe as horas. Quem já teve uma roda, no tempo em que os Mestres
	 * eram sete, continua podendo chamar.
	 */
	public static Situacao situacao(Player jogador) {
		final Convite c = convite(jogador);
		if (!Plumas.todas(jogador) && c.ultima() < 0)
			return Situacao.FALTA;
		final long noite = NoiteRegras.get().noite(jogador.level().getDayTime());
		return c.ultima() == noite ? Situacao.JA_FOI : c.marcada() == noite ? Situacao.MARCADA : Situacao.LIVRE;
	}

	/** A noite deste jogador, se os Mestres estão com ele agora. */
	static NoiteEmCurso emCurso(Player jogador) {
		return NOITES.get(jogador.getUUID());
	}

	/** O jogador chamou os Mestres para a noite de hoje, no lugar onde ele está. Devolve se o convite valeu. */
	public static boolean chamar(ServerPlayer p) {
		if (!p.isAlive() || p.isSpectator() || GerenciadorRinhas.emRinha(p) || situacao(p) != Situacao.LIVRE)
			return false;
		if (NOITES.containsKey(p.getUUID())) { // a roda entrou pela madrugada, e o botão já é o da noite seguinte
			avisar(p, "noite.outra_roda");
			return false;
		}
		if (p.level().dimension() != Level.OVERWORLD) {
			avisar(p, "noite.so_no_mundo");
			return false;
		}
		if (NoiteLugar.procurar(p.level(), p.position(), p.getYRot()) == null) {
			avisar(p, "noite.sem_lugar");
			return false;
		}
		final long hora = p.level().getDayTime();
		p.setAttached(TIPO, new Convite(convite(p).ultima(), NoiteRegras.get().noite(hora), Optional.of(GlobalPos.of(p.level().dimension(), p.blockPosition()))));
		Recados.avisar(p, Recados.Assunto.NOITE, Textos.t(NoiteRegras.get().escuro(hora) ? "noite.ja_vem" : "noite.combinado"), ChatFormatting.GOLD, false, p.blockPosition());
		p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), ModSons.BERRANTE, SoundSource.NEUTRAL, 1.2f, 1.0f);
		return true;
	}

	private static void avisar(ServerPlayer p, String chave) {
		p.displayClientMessage(Textos.t(chave).withStyle(ChatFormatting.GRAY), true);
	}

	private static void tick(MinecraftServer servidor) {
		for (Map.Entry<UUID, NoiteEmCurso> n : List.copyOf(NOITES.entrySet()))
			if (!n.getValue().tick())
				desfazer(n.getKey());
		if (servidor.getTickCount() % 20 == 0)
			for (ServerPlayer p : List.copyOf(servidor.getPlayerList().getPlayers()))
				conferir(p, servidor.getTickCount());
	}

	/** Uma vez por segundo, para cada jogador: chegou a hora combinada? */
	private static void conferir(ServerPlayer p, int agora) {
		if (NOITES.containsKey(p.getUUID()))
			return;
		final NoiteRegras r = NoiteRegras.get();
		final ServerLevel mundo = p.level().getServer().overworld();
		final long hora = mundo.getDayTime(), noite = r.noite(hora);
		Convite c = convite(p);
		// o relógio parou ou voltou atrás, e a noite que já foi não acaba nunca: um dia inteiro de jogo depois ela vale de novo
		if (c.ultima() == noite && p.getAttachedOrElse(DIA, -1L) != Dia.hoje(mundo)) {
			c = new Convite(-1, c.marcada(), c.lugar());
			p.setAttached(TIPO, c);
		}
		if (c.marcada() < 0)
			return;
		if (noite < c.marcada() && noite != c.ultima()) {
			// "/time set night" volta ao primeiro dia do calendário: o combinado vale para a noite que vem agora
			c = new Convite(c.ultima(), noite, c.lugar());
			p.setAttached(TIPO, c);
		}
		if (noite != c.marcada()) {
			// a noite passou (ele dormiu, estava longe): o combinado acabou
			p.setAttached(TIPO, new Convite(c.ultima(), -1, Optional.empty()));
			if (noite > c.marcada())
				Recados.avisar(p, Recados.Assunto.NOITE, Textos.t("noite.desencontro"), ChatFormatting.GRAY, false, null);
			return;
		}
		if (!r.escuro(hora) || p.level() != mundo || !p.isAlive() || p.isSpectator() || p.isSleeping() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p)
				|| c.lugar().isPresent() && !c.lugar().get().pos().closerThan(p.blockPosition(), r.perto()))
			return;
		final NoiteLugar l = NoiteLugar.procurar(mundo, p.position(), p.getYRot());
		if (l == null || NOITES.values().stream().anyMatch(n -> n.perto(mundo, l.meio(), ENTRE_RODAS))) {
			if (agora % REPETE_AVISO < 20)
				avisar(p, l == null ? "noite.sem_lugar" : "noite.outra_roda");
			return;
		}
		p.setAttached(TIPO, new Convite(noite, -1, Optional.empty()));
		p.setAttached(DIA, Dia.hoje(mundo));
		NOITES.put(p.getUUID(), new NoiteEmCurso(p, l));
	}

	/** Acaba com a noite deste jogador agora, sem deixar nada no mundo. */
	static void desfazer(UUID jogador) {
		final NoiteEmCurso n = NOITES.remove(jogador);
		if (n != null)
			n.desfazer();
	}

	/** Há uma roda da Noite dos Mestres a menos desta distância? */
	public static boolean perto(ServerLevel mundo, Vec3 onde, double distancia) {
		return NOITES.values().stream().anyMatch(n -> n.perto(mundo, onde, distancia));
	}

	/** Só para o teste automático: em que pé está a noite deste jogador ("" = nenhuma). */
	public static String testeFase(ServerPlayer p) {
		final NoiteEmCurso n = emCurso(p);
		return n == null ? "" : n.fase().name();
	}

	/** Só para o teste automático: quem foi sorteado, na ordem. */
	public static List<String> testeSorteados(ServerPlayer p) {
		final NoiteEmCurso n = emCurso(p);
		return n == null ? List.of() : new ArrayList<>(n.sorteados());
	}

	/** Só para o teste automático: o time que ele escolheu na tela. */
	public static void testeLutar(ServerPlayer p, List<UUID> time) {
		final NoiteEmCurso n = emCurso(p);
		if (n != null)
			n.lutar(p, time);
	}

	/** Só para o teste automático: as três lutas vencidas, direto para a festa. */
	public static void testeVencerAsTres(ServerPlayer p) {
		emCurso(p).testeVencerAsTres();
	}

	/** Só para o teste automático: o galeto que canta e a Lenda que responde, no fim da história (null = fora da cena). */
	public static GaloEntity @Nullable [] testeResposta(ServerPlayer p) {
		final NoiteEmCurso n = emCurso(p);
		final Resposta r = n == null ? null : n.testeResposta();
		return r == null ? null : r.testeCorpos();
	}

	/** Só para o teste automático: quem trouxe cada presente, pelo nome do item. */
	public static Map<String, UUID> testePresentes(ServerPlayer p) {
		return emCurso(p).testePresentes();
	}

	/** Só para o teste automático: acaba agora o tempo de escolher o presente. */
	public static void testeAcabarAEspera(ServerPlayer p) {
		emCurso(p).testeAcabarAEspera();
	}

	/** Só para o teste automático: quantas Noites ele já venceu e os bonecos que levou. */
	public static void testeLevados(ServerPlayer p, int noites, List<String> bonecos) {
		Presentes.testePor(p, new Presentes.Levados(noites, bonecos));
	}

	/** Só para o teste automático: quantas Noites ele já venceu. */
	public static int testeNoites(ServerPlayer p) {
		return Presentes.de(p).noites();
	}

	/** Este jogador já venceu a Noite dos Mestres? É o que abre a conversa com o velho do Fim. */
	public static boolean venceu(ServerPlayer p) {
		return Presentes.de(p).noites() > 0;
	}

	/** Só para o teste automático: a noite deste jogador acaba agora. */
	public static void testeDesfazer(ServerPlayer p) {
		desfazer(p.getUUID());
	}

	static Component nome(String slug) {
		return Mestres.nome(slug);
	}
}
