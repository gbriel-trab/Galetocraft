package br.galetocraft.trabalho.base;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.casa.PoleiroMemoria;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/** A conversa entre a aba Base do poleiro e o servidor: o que há na base agora, e o que o dono manda fazer nela. */
public final class BaseNaTela {
	/** Mais longe que isto do poleiro nada é aceito (a tela fecha antes). */
	private static final double LONGE = 8;

	/** Quanto a base já tem do que uma meta do próximo nível conta (e do que também serve no lugar), na ordem de {@link BaseRegras#metas}. */
	public record Alvo(int tem, int temOutro, boolean feita) {
		static final StreamCodec<RegistryFriendlyByteBuf, Alvo> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Alvo::tem, ByteBufCodecs.VAR_INT, Alvo::temOutro,
				ByteBufCodecs.BOOL, Alvo::feita, Alvo::new);
	}

	/**
	 * Um posto na lista.
	 *
	 * @param velocidade quantos serviços saem por tick (0 = parado)
	 * @param presos     quem o dono prendeu nele
	 * @param animo      o que apressa quem trabalha nele agora, em porcento: "cocho", "em_casa", "dom"...
	 */
	public record Linha(BlockPos onde, Item bloco, String talento, List<PostoMemoria.Escalado> turma, Optional<Parado> parado, boolean ligado, double andamento,
			double velocidade, List<UUID> presos, Map<String, Integer> animo) {
		static final StreamCodec<RegistryFriendlyByteBuf, Linha> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Linha::onde, ByteBufCodecs.registry(Registries.ITEM), Linha::bloco,
				ByteBufCodecs.STRING_UTF8, Linha::talento, ByteBufCodecs.fromCodec(PostoMemoria.Escalado.CODEC.listOf()).cast(), Linha::turma,
				ByteBufCodecs.optional(ByteBufCodecs.fromCodec(Parado.CODEC).cast()), Linha::parado, ByteBufCodecs.BOOL, Linha::ligado, ByteBufCodecs.DOUBLE, Linha::andamento,
				ByteBufCodecs.DOUBLE, Linha::velocidade, UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()).cast(), Linha::presos,
				ByteBufCodecs.fromCodec(com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, com.mojang.serialization.Codec.INT)).cast(), Linha::animo, Linha::new);
	}

	/** Um recanto da base: a região e quantas estrelas ele tem. */
	public record Recantinho(BlockPos onde, String regiao, int estrelas) {
		static final StreamCodec<RegistryFriendlyByteBuf, Recantinho> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Recantinho::onde, ByteBufCodecs.STRING_UTF8, Recantinho::regiao,
				ByteBufCodecs.VAR_INT, Recantinho::estrelas, Recantinho::new);
	}

	/**
	 * Servidor → cliente: a base deste poleiro neste instante.
	 *
	 * @param livres o que faz quem não está em posto: "carga" ou "cuidado"
	 * @param foco   o trabalho que o dono quer primeiro ("" = nenhum)
	 * @param mimos  os que há perto do poleiro ({@link Mimo#id})
	 */
	public record Estado(BlockPos onde, int nivel, List<Alvo> metas, List<Linha> postos, Map<UUID, String> livres, String foco, List<Recantinho> recantos, List<String> mimos) implements CustomPacketPayload {
		public static final Type<Estado> TIPO = new Type<>(GaletocraftMod.id("base_estado"));
		static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Estado::onde, ByteBufCodecs.VAR_INT, Estado::nivel,
				Alvo.CODEC.apply(ByteBufCodecs.list()), Estado::metas, Linha.CODEC.apply(ByteBufCodecs.list()), Estado::postos,
				ByteBufCodecs.fromCodec(com.mojang.serialization.Codec.unboundedMap(UUIDUtil.STRING_CODEC, com.mojang.serialization.Codec.STRING)).cast(), Estado::livres,
				ByteBufCodecs.STRING_UTF8, Estado::foco, Recantinho.CODEC.apply(ByteBufCodecs.list()), Estado::recantos,
				ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Estado::mimos, Estado::new);

		@Override
		public Type<Estado> type() {
			return TIPO;
		}
	}

	/** O que a aba pede. */
	public enum Acao {
		/** Só olhar: o servidor responde com o {@link Estado}. */
		OLHAR,
		/** Liga ou desliga o posto. */
		LIGAR,
		/** Liga todos, ou dá folga a todos. */
		LIGAR_TODOS, DESLIGAR_TODOS,
		/** Prende este morador neste posto; o solta. */
		PRENDER, SOLTAR,
		/** O trabalho deste posto vem primeiro; de novo, deixa de vir. */
		FOCAR
	}

	/** Cliente → servidor: o dono, na aba, manda. O servidor confere tudo e responde com o {@link Estado}. */
	public record Pedido(BlockPos onde, Acao acao, Optional<BlockPos> posto, Optional<UUID> galeto) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("base_pedido"));
		static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Pedido::onde,
				ByteBufCodecs.idMapper(i -> Acao.values()[Math.floorMod(i, Acao.values().length)], Acao::ordinal), Pedido::acao,
				ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Pedido::posto, ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Pedido::galeto, Pedido::new);

		public Pedido(BlockPos onde, Acao acao) {
			this(onde, acao, Optional.empty(), Optional.empty());
		}

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	private BaseNaTela() {}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Estado.TIPO, Estado.CODEC);
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> atender(ctx.player(), p));
	}

	/** Confere e faz. Devolve se o pedido valeu. */
	public static boolean atender(ServerPlayer jogador, Pedido p) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		if (!jogador.position().closerThan(Vec3.atCenterOf(p.onde), LONGE) || !(mundo.getBlockEntity(p.onde) instanceof PoleiroMemoria casa) || !casa.ehDe(jogador))
			return false;
		final Turma turma = casa.turma();
		final PostoMemoria posto = p.posto.flatMap(onde -> turma.postos().stream().filter(q -> !q.isRemoved() && q.getBlockPos().equals(onde)).findFirst()).orElse(null);
		final boolean valeu = switch (p.acao) {
			case OLHAR -> true;
			case LIGAR -> ligar(mundo, turma, posto == null ? List.of() : List.of(posto), posto != null && !posto.ligado());
			case LIGAR_TODOS, DESLIGAR_TODOS -> ligar(mundo, turma, turma.postos(), p.acao == Acao.LIGAR_TODOS);
			case PRENDER -> posto != null && p.galeto.isPresent() && turma.prender(p.galeto.get(), posto);
			case FOCAR -> posto != null && turma.focar(posto.talento());
			case SOLTAR -> p.galeto.isPresent() && turma.prender(p.galeto.get(), null);
		};
		if (valeu)
			ServerPlayNetworking.send(jogador, turma.estado(mundo));
		return valeu;
	}

	private static boolean ligar(ServerLevel mundo, Turma turma, List<PostoMemoria> quais, boolean sim) {
		quais.forEach(q -> q.ligar(mundo, sim));
		turma.refazer();
		return !quais.isEmpty();
	}
}
