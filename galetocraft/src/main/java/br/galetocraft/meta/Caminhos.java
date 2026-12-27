package br.galetocraft.meta;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.chefe.Donos;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.foto.Fundos;
import br.galetocraft.galista.Pistas;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.mundo.BuscaDeLugares;
import br.galetocraft.mundo.GaloDoTelhado;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/**
 * "Ver o caminho": onde fica, perto de quem pergunta, aquilo de que o compadre está falando no Galetário. Nada cria terreno: a conta só
 * pergunta que bioma, ou que vila, nasceria ali, e anda um pouco a cada tick para ninguém sentir.
 */
public final class Caminhos {
	/** Até onde se procura uma terra e uma vila, em blocos. As vilas até aqui já ficam sabidas para quem está por perto. */
	private static final int RAIO = 6400, RAIO_DA_VILA = 1500;
	/** Quanto as procuras de todo mundo podem gastar de cada tick, e quantas perguntas uma pessoa pode ter na fila. */
	private static final double MILISSEGUNDOS = 2;
	private static final int NA_FILA = 4, LOTE = 32;

	/** O que se procura. */
	public enum Que {
		/** A terra em que acampa um dos Mestres que faltam: a mais perto. */
		MESTRE,
		/** Onde mora uma espécie. */
		ESPECIE,
		/** O próximo Dono do Pedaço. */
		DONO,
		/** A vila mais perto. */
		VILA,
		/** A vila mais perto de um povo que a pessoa ainda não visitou. */
		POVO;

		private static final IntFunction<Que> POR_ORDEM = ByIdMap.continuous(Que::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
		static final StreamCodec<ByteBuf, Que> REDE = ByteBufCodecs.idMapper(POR_ORDEM, Que::ordinal);
	}

	/** Cliente → servidor. {@code especie}: a que se procura; nas outras perguntas, vazio. */
	public record Pergunta(Que que, String especie) implements CustomPacketPayload {
		public static final Type<Pergunta> TIPO = new Type<>(GaletocraftMod.id("caminho_pergunta"));
		static final StreamCodec<ByteBuf, Pergunta> CODEC = StreamCodec.composite(Que.REDE, Pergunta::que, ByteBufCodecs.stringUtf8(32), Pergunta::especie, Pergunta::new);

		@Override
		public Type<Pergunta> type() {
			return TIPO;
		}
	}

	/**
	 * Servidor → cliente.
	 *
	 * @param onde  o lugar, sem a altura; vazio = não há nenhum que dê para achar
	 * @param terra o fundo pintado de lá ({@link Fundos}); de uma vila, o povo dela
	 * @param quem  o Mestre, a espécie ou o Dono que está lá; de uma vila, vazio
	 * @param nome  o nome da vila; dos outros, vazio
	 */
	public record Resposta(Pergunta pergunta, Optional<BlockPos> onde, String terra, String quem, Component nome) implements CustomPacketPayload {
		public static final Type<Resposta> TIPO = new Type<>(GaletocraftMod.id("caminho_resposta"));
		static final StreamCodec<RegistryFriendlyByteBuf, Resposta> CODEC = StreamCodec.composite(Pergunta.CODEC, Resposta::pergunta, ByteBufCodecs.optional(BlockPos.STREAM_CODEC),
				Resposta::onde, ByteBufCodecs.STRING_UTF8, Resposta::terra, ByteBufCodecs.STRING_UTF8, Resposta::quem, ComponentSerialization.STREAM_CODEC, Resposta::nome, Resposta::new);

		static Resposta nada(Pergunta p) {
			return new Resposta(p, Optional.empty(), "", "", Component.empty());
		}

		/** Ele mora aqui. */
		static Resposta terra(Pergunta p, String quem, ServerLevel mundo, BlockPos onde) {
			return new Resposta(p, Optional.of(onde), terraEm(mundo, onde), quem, Component.empty());
		}

		@Override
		public Type<Resposta> type() {
			return TIPO;
		}
	}

	/** Uma pergunta que ainda está sendo resolvida: a conta das terras, ou a das vilas (null). */
	private record Procura(UUID quem, ServerLevel mundo, BlockPos daqui, Pergunta pergunta, @Nullable BuscaDeLugares<Holder<Biome>> terras) {}

	private static final List<Procura> FILA = new ArrayList<>();

	private Caminhos() {}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Pergunta.TIPO, Pergunta.CODEC);
		PayloadTypeRegistry.playS2C().register(Resposta.TIPO, Resposta.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pergunta.TIPO, (p, ctx) -> perguntar(ctx.player(), p));
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (!FILA.isEmpty())
				andar(System.nanoTime() + (long) (MILISSEGUNDOS * 1e6));
		});
		ServerPlayerEvents.LEAVE.register(p -> FILA.removeIf(x -> x.quem.equals(p.getUUID())));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> FILA.clear());
	}

	static void perguntar(ServerPlayer p, Pergunta q) {
		final ServerLevel mundo = p.level();
		final BlockPos daqui = p.blockPosition();
		switch (q.que) {
			case DONO -> responder(p, Optional.of(p).filter(x -> Donos.pareo(x) && GaloDoTelhado.oVentoAjuda(mundo)).flatMap(Donos::proximo)
					.map(d -> Resposta.terra(q, d.dono().especie(), mundo, d.onde())).orElseGet(() -> Resposta.nada(q)));
			case VILA, POVO -> entrar(new Procura(p.getUUID(), mundo, daqui, q, null));
			case MESTRE, ESPECIE -> {
				final Map<String, List<String>> lugares = lugares(p, q);
				if (lugares.isEmpty())
					responder(p, Resposta.nada(q));
				else
					entrar(new Procura(p.getUUID(), mundo, daqui, q, GaloDoTelhado.busca(mundo, daqui, 0, RAIO, 0, 0, lugares)));
			}
		}
	}

	/** Os biomas de cada um que serve. De uma espécie que ela não viu e de que ninguém lhe falou, nada: continua segredo. */
	private static Map<String, List<String>> lugares(ServerPlayer p, Pergunta q) {
		if (q.que == Que.MESTRE)
			return !GaloDoTelhado.oVentoAjuda(p.level()) ? Map.of() : Plumas.MESTRES.stream().filter(m -> !Plumas.venceu(p, m))
					.collect(Collectors.toMap(Function.identity(), m -> Aprendizado.get().mestre(m).biomas()));
		return Descobertas.de(p).ouviuFalar(q.especie) ? Map.of(q.especie, Pistas.biomas(q.especie)) : Map.of();
	}

	private static void entrar(Procura nova) {
		FILA.removeIf(x -> x.quem.equals(nova.quem) && x.pergunta.equals(nova.pergunta));
		if (FILA.stream().filter(x -> x.quem.equals(nova.quem)).count() < NA_FILA)
			FILA.add(nova);
	}

	/** Um pedaço de cada procura, uma volta por vez, até a hora de parar: nenhuma espera a outra acabar. */
	private static void andar(long ate) {
		do {
			for (Iterator<Procura> i = FILA.iterator(); i.hasNext();) {
				final Procura x = i.next();
				final ServerPlayer p = x.mundo.getServer().getPlayerList().getPlayer(x.quem);
				if (p == null || p.level() != x.mundo) {
					i.remove();
					continue;
				}
				final Resposta r = x.terras == null ? vila(p, x) : terra(x, x.terras);
				if (r != null) {
					i.remove();
					responder(p, r);
				}
				if (System.nanoTime() >= ate)
					return;
			}
		} while (!FILA.isEmpty());
	}

	/** Mais uns pontos do mapa, até o primeiro que serve; null = ainda não achou. */
	private static @Nullable Resposta terra(Procura x, BuscaDeLugares<Holder<Biome>> busca) {
		for (int i = 0; i < LOTE; i++)
			if (busca.andar()) {
				final Map.Entry<String, BlockPos> achou = busca.achados().entrySet().iterator().next();
				return Resposta.terra(x.pergunta, achou.getKey(), x.mundo, achou.getValue());
			}
		return busca.acabou() ? Resposta.nada(x.pergunta) : null;
	}

	/** O fundo pintado da terra que fica aqui. */
	private static String terraEm(ServerLevel mundo, BlockPos onde) {
		// no alto do céu a resposta é a da superfície, como na procura
		return Fundos.de(mundo.getUncachedNoiseBiome(QuartPos.fromBlock(onde.getX()), QuartPos.fromBlock(mundo.getMaxY()), QuartPos.fromBlock(onde.getZ())));
	}

	/** Mais um quadrado das vilas em volta; quando se sabe de todos, a mais perto que serve. */
	private static @Nullable Resposta vila(ServerPlayer p, Procura x) {
		if (!Vilas.saberEmVolta(x.mundo, x.daqui))
			return null;
		final List<Vila> conhece = Vilas.conhecidas(p, x.mundo);
		final Set<String> povos = x.pergunta.que == Que.POVO ? conhece.stream().map(Vila::estilo).collect(Collectors.toSet()) : Set.of();
		final Set<BlockPos> menos = conhece.stream().map(Vila::praca).collect(Collectors.toCollection(HashSet::new));
		while (true) {
			final Vila v = Vilas.maisPerto(x.mundo, x.daqui, RAIO_DA_VILA, menos);
			if (v == null)
				return Resposta.nada(x.pergunta);
			if (!povos.contains(v.estilo()))
				return new Resposta(x.pergunta, Optional.of(v.praca()), v.estilo(), "", v.nome());
			menos.add(v.praca());
		}
	}

	private static void responder(ServerPlayer p, Resposta r) {
		ServerPlayNetworking.send(p, r);
	}
}
