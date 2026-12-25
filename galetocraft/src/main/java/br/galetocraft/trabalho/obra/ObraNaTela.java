package br.galetocraft.trabalho.obra;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.casa.Moradores;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.base.Postos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A conversa entre quem está com a prancheta aberta (ou com uma casa na mira) e o servidor. */
public final class ObraNaTela {
	/** Mais longe que isto da prancheta nada é aceito; quem encaixa uma casa pode estar do outro lado dela. */
	private static final double LONGE = 8, LONGE_NO_ENCAIXE = Custos.LONGE + 16;

	/**
	 * Servidor → quem está com a prancheta: o que ela não conta sozinha a quem passa.
	 *
	 * @param estoque quanto há de cada material na prancheta e nos baús que servem a ela, em décimos, na ordem de {@link Material}
	 * @param naBase  há uma base do dono em volta: é a turma dela que constrói
	 * @param abre    é para abrir a tela; senão, só para atualizar a que já está aberta
	 */
	public record Estado(BlockPos onde, List<Integer> estoque, boolean naBase, boolean abre) implements CustomPacketPayload {
		public static final Type<Estado> TIPO = new Type<>(GaletocraftMod.id("obra_estado"));
		static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Estado::onde,
				ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Estado::estoque, ByteBufCodecs.BOOL, Estado::naBase, ByteBufCodecs.BOOL, Estado::abre, Estado::new);

		@Override
		public Type<Estado> type() {
			return TIPO;
		}
	}

	/** Servidor → quem encaixou uma casa: por que não deu (vazio = a obra começou). */
	public record Resposta(BlockPos onde, Optional<Vistoria.Nao> nao) implements CustomPacketPayload {
		public static final Type<Resposta> TIPO = new Type<>(GaletocraftMod.id("obra_resposta"));
		static final StreamCodec<RegistryFriendlyByteBuf, Resposta> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Resposta::onde,
				ByteBufCodecs.optional(um(Vistoria.Nao.values())), Resposta::nao, Resposta::new);

		@Override
		public Type<Resposta> type() {
			return TIPO;
		}
	}

	/** Servidor → quem está por perto: um bloco voa da mão de um construtor até o lugar dele, ou de volta para a mão. */
	public record Voo(BlockPos alvo, Vec3 mao, BlockState bloco, boolean volta) implements CustomPacketPayload {
		public static final Type<Voo> TIPO = new Type<>(GaletocraftMod.id("obra_voo"));
		static final StreamCodec<RegistryFriendlyByteBuf, Voo> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Voo::alvo, Vec3.STREAM_CODEC, Voo::mao,
				ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY), Voo::bloco, ByteBufCodecs.BOOL, Voo::volta, Voo::new);

		@Override
		public Type<Voo> type() {
			return TIPO;
		}
	}

	/** O que a tela pede. */
	public enum Acao {
		/** Só olhar: o servidor responde com o {@link Estado}. */
		OLHAR,
		/** Levantar esta casa neste lugar. */
		COMECAR,
		/** Passar da mochila para cá o que faz falta. */
		ENTREGAR,
		/** Tirar o que os galetos puseram: o material volta. */
		DESFAZER,
		/** Parar por aqui: a casa fica como está. */
		LARGAR
	}

	/** Uma casa num lugar, como a tela a conta. */
	public record Lugar(String planta, String variante, BlockPos canto, Rotation giro) {
		static final StreamCodec<RegistryFriendlyByteBuf, Lugar> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Lugar::planta, ByteBufCodecs.STRING_UTF8, Lugar::variante,
				BlockPos.STREAM_CODEC, Lugar::canto, um(Rotation.values()), Lugar::giro, Lugar::new);

		public static Lugar de(Encaixe e) {
			return new Lugar(e.planta().id(), e.planta().variante(), e.canto(), e.giro());
		}
	}

	/** Cliente → servidor: o dono, na tela ou com a casa na mira, manda. O servidor confere tudo. */
	public record Pedido(BlockPos onde, Acao acao, Optional<Lugar> casa) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("obra_pedido"));
		static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Pedido::onde, um(Acao.values()), Pedido::acao,
				ByteBufCodecs.optional(Lugar.CODEC), Pedido::casa, Pedido::new);

		public Pedido(BlockPos onde, Acao acao) {
			this(onde, acao, Optional.empty());
		}

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	private ObraNaTela() {}

	private static <E extends Enum<E>> StreamCodec<io.netty.buffer.ByteBuf, E> um(E[] todos) {
		return ByteBufCodecs.VAR_INT.map(i -> todos[Math.floorMod(i, todos.length)], Enum::ordinal);
	}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Estado.TIPO, Estado.CODEC);
		PayloadTypeRegistry.playS2C().register(Resposta.TIPO, Resposta.CODEC);
		PayloadTypeRegistry.playS2C().register(Voo.TIPO, Voo.CODEC);
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> atender(ctx.player(), p));
	}

	static Estado estado(Prancheta p, ServerPlayer quem, boolean abre) {
		return new Estado(p.getBlockPos(), Arrays.stream(p.estoque(quem.level())).boxed().toList(), p.naBase(quem.level()), abre);
	}

	/** Confere e faz. Devolve se o pedido valeu. */
	public static boolean atender(ServerPlayer quem, Pedido p) {
		final ServerLevel mundo = quem.level();
		final double longe = p.acao == Acao.COMECAR ? LONGE_NO_ENCAIXE : LONGE;
		if (!quem.position().closerThan(Vec3.atCenterOf(p.onde), longe) || !mundo.isLoaded(p.onde) || !(mundo.getBlockEntity(p.onde) instanceof Prancheta prancheta))
			return false;
		if (p.acao == Acao.OLHAR) { // de quem é a obra não é segredo: quem passa também olha
			ServerPlayNetworking.send(quem, estado(prancheta, quem, false));
			return true;
		}
		if (!prancheta.ehDe(quem))
			return false;
		final Prancheta.Vista v = prancheta.vista();
		final boolean valeu = switch (p.acao) {
			case COMECAR -> p.casa.isPresent() && (v == null || !v.fase().emObra()) && comecar(quem, prancheta, p.casa.get());
			case ENTREGAR -> prancheta.entregar(quem) > 0;
			case DESFAZER -> v != null && v.fase() != Fase.DESFAZER && desfazer(mundo, prancheta);
			case LARGAR -> v != null && largar(mundo, prancheta);
			case OLHAR -> true;
		};
		if (valeu && p.acao != Acao.COMECAR)
			ServerPlayNetworking.send(quem, estado(prancheta, quem, false));
		return valeu;
	}

	private static boolean comecar(ServerPlayer quem, Prancheta p, Lugar l) {
		final Plantas.Folha f = Plantas.folha(l.planta);
		final Planta planta = f == null || !f.variantes().contains(l.variante) || !Livro.pode(quem, l.planta) ? null : Plantas.ler(l.planta, l.variante);
		if (planta == null)
			return false;
		final Encaixe casa = new Encaixe(planta, l.canto, l.giro);
		final Vistoria.Nao nao = vistoriar(quem, p, casa).primeiro();
		ServerPlayNetworking.send(quem, new Resposta(p.getBlockPos(), Optional.ofNullable(nao)));
		if (nao != null)
			return false;
		final ServerLevel mundo = quem.level();
		p.comecar(mundo, casa, quem.hasInfiniteMaterials());
		mundo.playSound(null, p.getBlockPos(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 1, 1);
		p.chamarGente(mundo);
		AjudarNaObra.chamar(quem, p);
		return true;
	}

	private static boolean desfazer(ServerLevel mundo, Prancheta p) {
		p.desfazer(mundo);
		p.chamarGente(mundo);
		return true;
	}

	private static boolean largar(ServerLevel mundo, Prancheta p) {
		p.largar(mundo);
		p.chamarGente(mundo);
		return true;
	}

	/** A vistoria que decide: a que o cliente também faz e mais o que só o servidor sabe. */
	static Vistoria vistoriar(ServerPlayer quem, Prancheta p, Encaixe casa) {
		final ServerLevel mundo = quem.level();
		final Vistoria v = Vistoria.de(mundo, p.getBlockPos(), casa);
		if (Moradores.poleiros(mundo).anyMatch(o -> !o.daVila() && o.dono() != null && !o.dono().equals(quem.getUUID()) && o.turma().alcanca(casa.caixa())))
			v.mais(Vistoria.Nao.BASE_DE_OUTRO, casa.canto());
		for (int i = 0; i < casa.planta().lugares(); i++)
			if (casa.estado(i) != null && !Maos.pode(mundo, quem, casa.onde(i)))
				v.mais(Vistoria.Nao.PROIBIDO, casa.onde(i));
		if (outraObra(Postos.todos(mundo), p, casa))
			v.mais(Vistoria.Nao.OUTRA_OBRA, casa.canto());
		return v;
	}

	/** Já há uma casa subindo neste lugar? */
	static boolean outraObra(List<? extends br.galetocraft.trabalho.base.PostoMemoria> postos, @Nullable Prancheta esta, Encaixe casa) {
		return postos.stream().anyMatch(o -> o != esta && o instanceof Prancheta outra && outra.vista() != null && outra.vista().fase().emObra() && outra.vista().casa().caixa().intersects(casa.caixa()));
	}
}
