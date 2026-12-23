package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Leva a equipe do servidor para a tela do dono, mandando só o galeto que mudou (cartão 30). Antes a equipe inteira viajava a
 * cada mudança: com 300 galetos ela não cabia num pacote e derrubava a conexão. A comparação é pela forma gravada, e não pela
 * referência, porque o {@link br.galetocraft.galo.Individuo} muda no lugar (XP, golpes).
 *
 * <p>Quem lê no cliente não muda: {@code jogador.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA)}.
 */
public final class SincroniaEquipe {
	/** Bytes de galetos por pacote: a equipe inteira (entrada, respawn, troca de dimensão) vai em pedaços deste tamanho. */
	static final int PEDACO = 24_000;

	private static final StreamCodec<ByteBuf, Guardado> UM_GALETO = ByteBufCodecs.fromCodec(Guardado.CODEC);

	/** O que cada jogador conectado já recebeu. */
	private static final Map<UUID, Sabido> SABIDO = new HashMap<>();
	/** O que já chegou neste computador (só o cliente usa). */
	private static final Chegado CHEGADO = new Chegado();

	private SincroniaEquipe() {}

	/** Como uma fila vira outra: a partir de {@code onde} saem {@code fora} galetos e entram {@code novos}. */
	public record Remendo(int onde, int fora, List<UUID> novos) {
		static final StreamCodec<ByteBuf, Remendo> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Remendo::onde,
				ByteBufCodecs.VAR_INT, Remendo::fora, UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), Remendo::novos, Remendo::new);

		static Remendo entre(List<UUID> antes, List<UUID> depois) {
			int inicio = 0, fimAntes = antes.size(), fimDepois = depois.size();
			while (inicio < fimAntes && inicio < fimDepois && antes.get(inicio).equals(depois.get(inicio)))
				inicio++;
			while (fimAntes > inicio && fimDepois > inicio && antes.get(fimAntes - 1).equals(depois.get(fimDepois - 1))) {
				fimAntes--;
				fimDepois--;
			}
			return new Remendo(inicio, fimAntes - inicio, List.copyOf(depois.subList(inicio, fimDepois)));
		}

		List<UUID> aplicar(List<UUID> fila) {
			final List<UUID> l = new ArrayList<>(fila);
			l.subList(onde, onde + fora).clear();
			l.addAll(onde, novos);
			return l;
		}
	}

	/** O fim de uma leva: quem saiu, a ordem nova e as marcas do treinador. É ele que manda montar a equipe. */
	public record Fecho(List<UUID> sairam, Remendo bando, Remendo plantel, boolean recebeuPena, boolean escolheuInicial) {
		static final StreamCodec<ByteBuf, Fecho> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), Fecho::sairam,
				Remendo.CODEC, Fecho::bando, Remendo.CODEC, Fecho::plantel, ByteBufCodecs.BOOL, Fecho::recebeuPena,
				ByteBufCodecs.BOOL, Fecho::escolheuInicial, Fecho::new);
	}

	/** Servidor → cliente: um pedaço da equipe. {@code doZero} joga fora o que o cliente tinha. */
	public record Pacote(boolean doZero, List<byte[]> galetos, Optional<Fecho> fecho) implements CustomPacketPayload {
		public static final Type<Pacote> TIPO = new Type<>(GaletocraftMod.id("equipe"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pacote> CODEC = StreamCodec.<ByteBuf, Pacote, Boolean, List<byte[]>, Optional<Fecho>>composite(
				ByteBufCodecs.BOOL, Pacote::doZero, ByteBufCodecs.BYTE_ARRAY.apply(ByteBufCodecs.list()), Pacote::galetos,
				ByteBufCodecs.optional(Fecho.CODEC), Pacote::fecho, Pacote::new).cast();

		@Override
		public Type<Pacote> type() {
			return TIPO;
		}
	}

	/** Lado do servidor: o que um jogador já recebeu, na forma gravada. */
	static final class Sabido {
		private final Map<UUID, byte[]> galetos = new HashMap<>();
		private List<UUID> bando = List.of(), plantel = List.of();
		private boolean recebeuPena, escolheuInicial, nada = true;

		/** Os pacotes que levam o cliente do que ele sabe até {@code agora}, na ordem de envio (nenhum, se ele já sabe tudo). */
		List<Pacote> ate(EquipeTreinador agora) {
			final List<UUID> bandoNovo = ids(agora.equipe()), plantelNovo = ids(agora.reservas());
			final List<Pacote> leva = new ArrayList<>();
			List<byte[]> pedaco = new ArrayList<>();
			int tamanho = 0;
			for (Guardado g : agora.todos()) {
				final byte[] forma = forma(g);
				if (Arrays.equals(forma, galetos.put(g.id(), forma)))
					continue;
				if (tamanho + forma.length > PEDACO && !pedaco.isEmpty()) {
					leva.add(new Pacote(nada && leva.isEmpty(), pedaco, Optional.empty()));
					pedaco = new ArrayList<>();
					tamanho = 0;
				}
				pedaco.add(forma);
				tamanho += forma.length;
			}
			final Set<UUID> ficam = new HashSet<>(bandoNovo);
			ficam.addAll(plantelNovo);
			final List<UUID> sairam = galetos.keySet().stream().filter(id -> !ficam.contains(id)).toList();
			if (!nada && leva.isEmpty() && pedaco.isEmpty() && sairam.isEmpty() && bandoNovo.equals(bando) && plantelNovo.equals(plantel)
					&& recebeuPena == agora.recebeuPena() && escolheuInicial == agora.escolheuInicial())
				return leva;
			leva.add(new Pacote(nada && leva.isEmpty(), pedaco, Optional.of(new Fecho(sairam, Remendo.entre(bando, bandoNovo),
					Remendo.entre(plantel, plantelNovo), agora.recebeuPena(), agora.escolheuInicial()))));
			sairam.forEach(galetos::remove);
			bando = bandoNovo;
			plantel = plantelNovo;
			recebeuPena = agora.recebeuPena();
			escolheuInicial = agora.escolheuInicial();
			nada = false;
			return leva;
		}

		private static List<UUID> ids(List<Guardado> l) {
			return l.stream().map(Guardado::id).toList();
		}
	}

	/** Lado do cliente: junta os pedaços e monta a equipe no fecho. */
	static final class Chegado {
		private final Map<UUID, Guardado> galetos = new HashMap<>();
		private List<UUID> bando = List.of(), plantel = List.of();

		/** A equipe montada, ou null no meio de uma leva. */
		EquipeTreinador receber(Pacote p) {
			if (p.doZero()) {
				galetos.clear();
				bando = List.of();
				plantel = List.of();
			}
			for (byte[] forma : p.galetos()) {
				final Guardado g = UM_GALETO.decode(Unpooled.wrappedBuffer(forma));
				galetos.put(g.id(), g);
			}
			if (p.fecho().isEmpty())
				return null;
			final Fecho f = p.fecho().get();
			f.sairam().forEach(galetos::remove);
			bando = f.bando().aplicar(bando);
			plantel = f.plantel().aplicar(plantel);
			return new EquipeTreinador(bando.stream().map(galetos::get).toList(), plantel.stream().map(galetos::get).toList(),
					f.recebeuPena(), f.escolheuInicial());
		}
	}

	/** O galeto como ele é gravado: um retrato do momento, que não muda quando o Individuo muda. */
	public static byte[] forma(Guardado g) {
		final ByteBuf b = Unpooled.buffer(512);
		UM_GALETO.encode(b, g);
		return ByteBufUtil.getBytes(b);
	}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Pacote.TIPO, Pacote.CODEC);
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> tudo(conexao.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((conexao, servidor) -> SABIDO.remove(conexao.getPlayer().getUUID()));
		// no respawn o jogador é outro objeto: só depois de o Fabric passar a equipe para ele
		final Identifier depoisDaCopia = GaletocraftMod.id("depois_da_copia");
		ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, depoisDaCopia);
		ServerPlayerEvents.AFTER_RESPAWN.register(depoisDaCopia, (antes, agora, vivo) -> tudo(agora));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((jogador, saiu, entrou) -> tudo(jogador));
	}

	/** Manda a equipe inteira de novo. */
	static void tudo(ServerPlayer jogador) {
		SABIDO.remove(jogador.getUUID());
		mandar(jogador, EquipeTreinador.de(jogador));
	}

	/** Manda só o que mudou desde a última vez (tudo, se o jogador ainda não recebeu nada). */
	static void mandar(ServerPlayer jogador, EquipeTreinador agora) {
		if (jogador.connection == null || !ServerPlayNetworking.canSend(jogador, Pacote.TIPO))
			return;
		for (Pacote p : SABIDO.computeIfAbsent(jogador.getUUID(), id -> new Sabido()).ate(agora))
			ServerPlayNetworking.send(jogador, p);
	}

	/** Cliente: chegou um pedaço (GaletocraftClient). */
	public static void receber(Player jogador, Pacote p) {
		final EquipeTreinador montada = CHEGADO.receber(p);
		if (montada != null)
			jogador.setAttached(EquipeTreinador.TIPO, montada);
	}
}
