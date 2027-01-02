package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiPredicate;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Escolhido;
import br.galetocraft.captura.Memoria;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.mato.Achados;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.jogador.PenaQueVolta;
import br.galetocraft.jogador.Preferencias;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Maos;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.Achadinho;
import br.galetocraft.trabalho.base.BaseRegras;
import br.galetocraft.trabalho.base.Expediente;
import br.galetocraft.trabalho.obraprima.ObraPrima;
import br.galetocraft.trabalho.area.NaArea;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O companheiro que ajuda, do lado do servidor: ouve a tecla, escolhe quem vai, faz o serviço andar e cuida do que o galeto faz só de
 * estar por perto. Os passos do corpo são de {@link AoLado}, e o serviço espera por eles: longe do bloco, nada se quebra.
 */
public final class Companheiro {
	/** Chaves em {@link Preferencias}: ele trabalha? E trabalha sem ninguém pedir? */
	public static final String AJUDA = "ajuda", SOZINHO = "ajuda_sozinho";
	/** Entre um gesto e outro (ticks): mais depressa que isto, um corta o outro. O que ele já fez vai para a conta dele a cada minuto. */
	private static final int GESTO = 12, MINUTO = 1200;
	/** Quantos segundos de trabalho vale, na conta do dia, cada coisa que o companheiro faz. */
	private static final int SUOR = 4;
	/** Com tantos feitos num serviço só, ele canta baixo no fim. */
	private static final int CANTA = 4;
	/** Sem chão para o corpo dele por este tempo todo (ticks), ele larga o serviço. */
	private static final int SEM_CHAO = 200;

	/** De quanto em quanto quem trabalhava numa área vê se há mais o que fazer (ticks), e até que distância da pessoa ela pode estar. */
	private static final int VOLTA = 60, VOLTA_DE = 32;

	/** O que há com o galeto que está fora com uma pessoa. */
	private static final class Lida {
		final UUID galeto;
		/** O serviço de agora (null = à toa), de onde veio (null = a pessoa não pediu), de que trabalho é, e quantos já foram para a conta. */
		@Nullable Tarefa tarefa;
		@Nullable Ordem ordem;
		Talento talento = Talento.CARGA;
		int contados;
		/** O que a pessoa começou com as mãos dela agora mesmo ou enquanto ele estava ocupado: é o próximo. */
		@Nullable Gesto depois;
		final Map<Talento, Integer> feitos = new EnumMap<>(Talento.class);
		final Cuidado.Sossego sossego = new Cuidado.Sossego();
		/** O que ele derrubou e ainda não chegou à pessoa. */
		final Papo papo = new Papo();
		/** A estaca em que ele trabalhava: se aparece serviço nela, ele volta (null = nenhuma, ou a pessoa o fez parar). */
		@Nullable BlockPos area;
		int gestoEm, gravaEm, farejaEm, ninhoEm, curou, escondido, voltaEm;
		/** O último ninho que ele mostrou. */
		@Nullable BlockPos ninho;
		Andamento mandado = Andamento.NINGUEM;

		Lida(UUID galeto, int agora) {
			this.galeto = galeto;
			this.gravaEm = agora + MINUTO;
			this.farejaEm = agora + Medidas.um("faro") / 4;
		}

		void somar(Talento t, int quantos) {
			if (quantos > 0)
				feitos.merge(t, quantos, Integer::sum);
		}
	}

	/** A pessoa quebrou isto aqui: um tronco, um minério ou uma planta madura. Das plantas, ficam anotadas todas, para nenhuma cova ficar vazia. */
	private record Gesto(BlockPos onde, BlockState oque, Talento talento, Map<BlockPos, BlockState> plantas) {}

	private static final Map<UUID, Lida> LIDAS = new HashMap<>();
	/** O que outras partes do mod fazem com a tecla, antes das ordens: cada uma diz se este alvo era com ela. */
	private static final List<BiPredicate<ServerPlayer, BlockPos>> OUTROS = new ArrayList<>();
	/** Quando as plantas de cada pessoa deram o último pulo, na hora do mundo. */
	private static final Map<UUID, Long> REGOU = new HashMap<>();

	private Companheiro() {}

	// ---------------------------------------------------------------- pacotes

	/** Cliente → servidor: a tecla. Leva só para onde a pessoa olha; quem confere e decide é o servidor. */
	public record Pedido(Optional<BlockPos> alvo, Direction face, boolean segurou) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("ajuda"));
		static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Pedido::alvo,
				Direction.STREAM_CODEC, Pedido::face, ByteBufCodecs.BOOL, Pedido::segurou, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	/**
	 * Servidor → a própria pessoa: quem está fora com ela e o que ele está fazendo.
	 *
	 * @param galeto  vazio = ninguém está fora
	 * @param talento vazio = à toa
	 * @param total   quantos são ao todo (0 = não se sabe)
	 * @param aVista  false = ele espera escondido por um lugar em que possa ficar
	 */
	public record Andamento(Optional<UUID> galeto, Optional<Talento> talento, int feitos, int total, boolean aVista) implements CustomPacketPayload {
		public static final Andamento NINGUEM = new Andamento(Optional.empty(), Optional.empty(), 0, 0, false);
		public static final Type<Andamento> TIPO = new Type<>(GaletocraftMod.id("ajuda_andamento"));
		static final StreamCodec<RegistryFriendlyByteBuf, Andamento> CODEC = StreamCodec.composite(ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Andamento::galeto,
				ByteBufCodecs.optional(um(Talento.values())), Andamento::talento, ByteBufCodecs.VAR_INT, Andamento::feitos, ByteBufCodecs.VAR_INT, Andamento::total, ByteBufCodecs.BOOL, Andamento::aVista,
				Andamento::new);

		@Override
		public Type<Andamento> type() {
			return TIPO;
		}
	}

	/** De que um {@link Aviso} fala: ninguém do Bando sabe este trabalho; quem sabe não tem nível para isto; ele acaba de aprender. */
	public enum Assunto { NINGUEM_SABE, PEDE_NIVEL, APRENDEU }

	/**
	 * Servidor → a própria pessoa: um aviso com desenho.
	 *
	 * @param retrato quem sabe e a pessoa já conhece, ou quem aprendeu ("" = ninguém)
	 * @param nivel   o nível que falta, ou a que ele chegou
	 * @param guardado o do retrato já é dela, e está no Plantel
	 */
	public record Aviso(Assunto assunto, Talento talento, String retrato, int nivel, boolean guardado) implements CustomPacketPayload {
		public static final Type<Aviso> TIPO = new Type<>(GaletocraftMod.id("ajuda_aviso"));
		static final StreamCodec<RegistryFriendlyByteBuf, Aviso> CODEC = StreamCodec.composite(um(Assunto.values()), Aviso::assunto, um(Talento.values()), Aviso::talento,
				ByteBufCodecs.STRING_UTF8, Aviso::retrato, ByteBufCodecs.VAR_INT, Aviso::nivel, ByteBufCodecs.BOOL, Aviso::guardado, Aviso::new);

		@Override
		public Type<Aviso> type() {
			return TIPO;
		}
	}

	private static <E extends Enum<E>> StreamCodec<io.netty.buffer.ByteBuf, E> um(E[] todos) {
		return ByteBufCodecs.VAR_INT.map(i -> todos[Math.floorMod(i, todos.length)], Enum::ordinal);
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Companheiro: {} {}", Dupla.TIPO, Dupla.PEDIDOS);
		Alforje.registrar();
		Ordens.registrar(5, new Desenterrar());
		br.galetocraft.trabalho.area.NaArea.registrar();
		Ordens.registrar(10, new Lenha());
		Ordens.registrar(20, new Mina());
		Ordens.registrar(30, new Plantio());
		Ordens.registrar(40, new Carga());
		Ordens.registrar(50, new Fogo(false));
		Ordens.registrar(60, new Energia());
		Ordens.registrar(65, new Fogo(true));
		Ordens.registrar(70, new Rega());
		Ordens.registrar(75, new Rega.Lava());
		Ordens.registrar(80, new Pesca());
		Ordens.registrar(85, new Cuidado());
		Ordens.registrar(90, new Plantio.Semear());
		Ordens.registrar(100, new Obra());
		Ordens.registrar(110, new Mina.Tunel());

		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		PayloadTypeRegistry.playS2C().register(Andamento.TIPO, Andamento.CODEC);
		PayloadTypeRegistry.playS2C().register(Aviso.TIPO, Aviso.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> pedir(ctx.player(), p));
		PlayerBlockBreakEvents.AFTER.register((mundo, quem, p, estado, memoria) -> quebrou(quem, mundo, p, estado));
		// a moita e o cipó de fruta se colhem com um clique, sem quebrar nada
		UseBlockCallback.EVENT.register((quem, mundo, mao, onde) -> {
			final BlockState s = mundo.getBlockState(onde.getBlockPos());
			if (!mundo.isClientSide() && !quem.isSecondaryUseActive() && Plantio.seColheComAMao(s) && Roca.madura(mundo, onde.getBlockPos()))
				quebrou(quem, mundo, onde.getBlockPos(), s);
			return InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> PenaQueVolta.quemEsta(s).forEach(p -> viver(p, s.getTickCount())));
		ServerPlayerEvents.LEAVE.register(Companheiro::sair);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> PenaQueVolta.quemEsta(s).forEach(Companheiro::sair));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			LIDAS.clear();
			REGOU.clear();
		});
	}

	// ---------------------------------------------------------------- a tecla

	private static boolean podeAgora(ServerPlayer quem) {
		return quem.isAlive() && !quem.isSpectator() && !quem.isSleeping() && !GerenciadorRinhas.emRinha(quem) && !GerenciadorRinhas.emCena(quem)
				&& !Evolucao.corre(quem);
	}

	public static void pedir(ServerPlayer quem, Pedido p) {
		if (!podeAgora(quem))
			return;
		if (p.segurou()) {
			ColoEMontaria.recolher(quem);
			return;
		}
		final Guardado fora = ColoEMontaria.guardadoFora(quem);
		if (p.alvo().isPresent() && Preferencias.de(quem, AJUDA)) {
			if (!alcanca(quem, p.alvo().get()) || OUTROS.stream().anyMatch(o -> o.test(quem, p.alvo().get())))
				return;
			final Ordens.Escolha e = Ordens.escolher(quem, p.alvo().get(), p.face(), quem.getMainHandItem(), fora, Escolhido.time(quem));
			if (e != null) {
				servir(quem, e, p.alvo().get(), p.face());
				return;
			}
		}
		emNada(quem, fora);
	}

	private static void servir(ServerPlayer quem, Ordens.Escolha e, BlockPos alvo, Direction face) {
		final Talento t = e.ordem().talento();
		if (e.quem() == null) {
			quemSabe(quem, t, e.nivel());
			return;
		}
		final Lida antes = LIDAS.get(quem.getUUID());
		if (antes != null && antes.tarefa != null && antes.ordem != null && antes.ordem.getClass() == e.ordem().getClass() && antes.galeto.equals(e.quem().id())) {
			final Tarefa.DeNovo deNovo = antes.tarefa.deNovo(alvo);
			if (deNovo == Tarefa.DeNovo.PARA) {
				largar(quem, antes);
				antes.area = null;
			}
			if (deNovo != Tarefa.DeNovo.OUTRO)
				return;
		}
		final Tarefa nova = e.ordem().comecar(quem, e.quem(), alvo, face, quem.getMainHandItem());
		if (nova == null)
			return;
		if (antes != null)
			largar(quem, antes);
		ColoEMontaria.porAoLado(quem, e.quem());
		final Lida l = lida(quem, e.quem().id());
		l.depois = null;
		comecar(l, t, nova, e.ordem());
		if (e.ordem() instanceof NaArea)
			l.area = alvo.immutable();
		Dupla.pediu(quem, t);
		final GaloEntity c = corpo(quem);
		if (c != null)
			Vozes.tocar(Vozes.Som.CHAMADO, quem.level(), c, c.especie(), 0.35f);
	}

	/**
	 * Outra parte do mod pede em nome da pessoa: quem está fora com ela e sabe este trabalho vai, se está à toa.
	 *
	 * @param chama ninguém que saiba está fora, mas há quem saiba no Bando? Ele sai para ajudar
	 * @return alguém foi
	 */
	public static boolean mandar(ServerPlayer quem, Ordem ordem, BlockPos alvo, boolean chama) {
		if (!podeAgora(quem) || !Preferencias.de(quem, AJUDA))
			return false;
		final Guardado fora = ColoEMontaria.guardadoFora(quem);
		final Lida l = LIDAS.get(quem.getUUID());
		if (l != null && l.tarefa != null || ColoEMontaria.montado(quem) && !chama)
			return false;
		final Ordens.Escolha e = Ordens.quemFaz(ordem, ordem.nivelPedido(quem, alvo, quem.getMainHandItem()), fora, EquipeTreinador.de(quem).equipe());
		if (e.quem() == null || !chama && !e.quem().equals(fora))
			return false;
		servir(quem, e, alvo, Direction.UP);
		return true;
	}

	/** A tecla neste alvo é com outra parte do mod: ela responde se cuidou dele. */
	public static void outroServico(BiPredicate<ServerPlayer, BlockPos> qual) {
		OUTROS.add(qual);
	}

	/** Outra parte do mod já escolheu quem vai e o que ele faz. O que ele estava fazendo antes para. */
	public static void fazer(ServerPlayer quem, Guardado galeto, Talento gesto, Tarefa nova) {
		if (!podeAgora(quem))
			return;
		final Lida antes = LIDAS.get(quem.getUUID());
		if (antes != null)
			largar(quem, antes);
		ColoEMontaria.porAoLado(quem, galeto);
		final Lida l = lida(quem, galeto.id());
		l.depois = null;
		comecar(l, gesto, nova, null);
		final GaloEntity c = corpo(quem);
		if (c != null)
			Vozes.tocar(Vozes.Som.CHAMADO, quem.level(), c, c.especie(), 0.35f);
	}

	/** O serviço em que o galeto desta pessoa está agora (null = à toa). */
	public static @Nullable Tarefa fazendo(ServerPlayer quem) {
		final Lida l = LIDAS.get(quem.getUUID());
		return l == null ? null : l.tarefa;
	}

	private static void emNada(ServerPlayer quem, @Nullable Guardado fora) {
		final Lida l = LIDAS.get(quem.getUUID());
		if (fora == null) {
			final List<Guardado> bando = EquipeTreinador.de(quem).equipe();
			if (bando.isEmpty()) {
				avisar(quem, "colo.vazio");
				return;
			}
			ColoEMontaria.porAoLado(quem, bando.stream().filter(g -> !Talentos.de(g).isEmpty()).findFirst().orElse(bando.getFirst()));
			Dupla.chamou(quem);
		} else if (l != null && l.tarefa != null) {
			l.depois = null;
			l.area = null;
			largar(quem, l);
		} else if (!ColoEMontaria.montado(quem))
			ColoEMontaria.recolher(quem);
	}

	/** Ninguém do Bando dá conta: mostra de que trabalho se trata e um galeto que ela conhece e que sabe. */
	public static void quemSabe(ServerPlayer quem, Talento t, int nivel) {
		final EquipeTreinador eq = EquipeTreinador.de(quem);
		final Guardado dela = Talentos.melhor(eq.reservas().stream().filter(g -> Talentos.nivel(g, t) >= nivel).toList(), t);
		final boolean alguemSabe = eq.equipe().stream().anyMatch(g -> Talentos.nivel(g, t) > 0);
		ServerPlayNetworking.send(quem, new Aviso(alguemSabe ? Assunto.PEDE_NIVEL : Assunto.NINGUEM_SABE, t,
				dela != null ? dela.especie() : conhecido(Descobertas.de(quem).especies().keySet(), t, nivel), nivel, dela != null));
	}

	/** Das espécies que a pessoa já viu, a que mais sabe deste trabalho ("" = nenhuma chega a este nível). */
	static String conhecido(java.util.Collection<String> especies, Talento t, int nivel) {
		return especies.stream().filter(e -> Talentos.nivel(e, t) >= nivel).max(Comparator.<String>comparingInt(e -> Talentos.nivel(e, t)).thenComparing(Comparator.reverseOrder())).orElse("");
	}

	/** Isto está perto o bastante de quem olha? */
	static boolean aoAlcance(Vec3 olhos, BlockPos alvo) {
		return olhos.closerThan(Vec3.atCenterOf(alvo), Medidas.ALCANCE + 1);
	}

	/** A pessoa enxerga mesmo este bloco, e de perto? O pedido pode vir de um jogo mexido. */
	private static boolean alcanca(ServerPlayer quem, BlockPos alvo) {
		final Vec3 olhos = quem.getEyePosition(), meio = Vec3.atCenterOf(alvo);
		if (!aoAlcance(olhos, alvo) || !quem.level().isLoaded(alvo))
			return false;
		if (quem.pick(Medidas.ALCANCE + 1, 1, true) instanceof BlockHitResult h && h.getBlockPos().closerThan(alvo, 1.5) || aVista(quem, olhos, meio, alvo))
			return true;
		for (Direction d : Direction.values())
			if (aVista(quem, olhos, meio.relative(d, 0.49), alvo))
				return true;
		return false;
	}

	private static boolean aVista(ServerPlayer quem, Vec3 olhos, Vec3 ponto, BlockPos alvo) {
		final BlockHitResult h = quem.level().clip(new ClipContext(olhos, ponto, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quem));
		return h.getType() == HitResult.Type.MISS || h.getBlockPos().equals(alvo);
	}

	// ---------------------------------------------------------------- sozinho

	/** A pessoa quebrou um bloco com as mãos dela: para quem escolheu assim nas opções, o galeto que está fora continua o que ela começou, se é do ofício dele. */
	private static void quebrou(net.minecraft.world.entity.player.Player pessoa, Level mundo, BlockPos p, BlockState s) {
		if (Maos.trabalhando() || !(pessoa instanceof ServerPlayer quem) || quem instanceof FakePlayer || !sozinho(quem))
			return;
		final Guardado g = ColoEMontaria.guardadoFora(quem);
		final Lida agora = LIDAS.get(quem.getUUID());
		final Talento t = Natureza.tora(s) ? Talento.LENHA : Natureza.minerio(s) ? Talento.MINA
				: Plantio.eraMadura(mundo, p, s) || agora != null && Plantio.acabouDePlantar(agora.tarefa, p) ? Talento.PLANTIO : null;
		if (g == null || t == null || Talentos.nivel(g, t) == 0)
			return;
		final Lida l = lida(quem, g.id());
		if (l.tarefa != null && l.tarefa.total() == 0)
			return; // quem pesca ou cuida da fornalha só larga se for chamado
		final Map<BlockPos, BlockState> plantas = new LinkedHashMap<>();
		if (t == Talento.PLANTIO) {
			if (l.depois != null)
				plantas.putAll(l.depois.plantas);
			plantas.put(p.immutable(), s);
		}
		l.depois = new Gesto(p.immutable(), s, t, plantas);
	}

	private static boolean sozinho(ServerPlayer quem) {
		return Preferencias.de(quem, AJUDA) && Preferencias.de(quem, SOZINHO) && podeAgora(quem);
	}

	private static @Nullable Tarefa continuar(ServerPlayer quem, Guardado g, Gesto gesto) {
		if (Vec3.atCenterOf(gesto.onde).distanceTo(quem.position()) > Medidas.LONGE_DO_SERVICO)
			return null;
		return switch (gesto.talento) {
			case LENHA -> Lenha.sozinho(quem, gesto.onde, gesto.oque);
			case MINA -> Mina.seguir(quem, g, gesto.onde, gesto.oque);
			default -> Plantio.colher(quem, g, gesto.onde, gesto.plantas);
		};
	}

	/** O que ele faz só de estar por perto. */
	private static void porPerto(ServerPlayer quem, Guardado g, Lida l, int agora) {
		final GaloEntity c = corpo(quem);
		if (c == null && !ColoEMontaria.noBraco(quem))
			return;
		final Vec3 onde = c == null ? quem.position() : c.position();
		for (Talento t : Talentos.de(g).keySet()) {
			final int nivel = Talentos.nivel(g, t);
			switch (t) {
				case REGA -> {
					if (agora % 20 == 0)
						Rega.perto(quem, onde, nivel, Talentos.ritmo(g, t));
				}
				case ENERGIA -> {
					if (agora % 20 == 0)
						Energia.perto(quem, onde, nivel);
				}
				case CARGA -> {
					if (agora % 10 == 0)
						Carga.procurar(quem, onde, l.papo, nivel);
				}
				case PESCA -> Pesca.perto(quem, onde, Talentos.ritmo(g, t));
				case CUIDADO -> {
					if (l.sossego.fora(quem) && quem.getHealth() < quem.getMaxHealth()) {
						if (++l.curou * nivel >= Medidas.um("ticks.coracao")) {
							l.curou = 0;
							Cuidado.curar(quem);
							l.somar(t, 1);
						}
					} else
						l.curou = 0;
				}
				case MINA -> {
					if (l.tarefa == null && agora >= l.farejaEm && farejar(quem, c, nivel, agora))
						l.farejaEm = agora + Medidas.um("faro");
				}
				default -> {}
			}
		}
	}

	/** Debaixo da terra, à toa e parado: há minério por perto? Ele só aponta. False = agora não deu para farejar. */
	private static boolean farejar(ServerPlayer quem, @Nullable GaloEntity c, int nivel, int agora) {
		final AoLado passos = ColoEMontaria.aoLado(quem);
		if (c == null || passos == null || !passos.parado(agora) || c.level().canSeeSky(c.blockPosition().above()))
			return false;
		final BlockPos veio = Mina.farejar(quem.level(), c.blockPosition(), Medidas.de("faro", nivel));
		if (veio != null)
			passos.apontar(c, Vec3.atCenterOf(veio), agora);
		return true;
	}

	// ---------------------------------------------------------------- a cada tick

	private static Lida lida(ServerPlayer quem, UUID galeto) {
		final Lida l = LIDAS.get(quem.getUUID());
		if (l != null && l.galeto.equals(galeto))
			return l;
		if (l != null)
			fechar(quem, l);
		final Lida nova = new Lida(galeto, quem.level().getServer().getTickCount());
		LIDAS.put(quem.getUUID(), nova);
		return nova;
	}

	private static void viver(ServerPlayer quem, int agora) {
		final Guardado g = ColoEMontaria.guardadoFora(quem);
		if (g == null) {
			sair(quem);
			return;
		}
		final Lida l = lida(quem, g.id());
		if (!podeAgora(quem)) {
			l.depois = null;
			largar(quem, l);
		} else {
			if (l.tarefa != null)
				trabalhar(quem, g, l, agora);
			if (l.tarefa == null && l.depois != null) {
				final Gesto gesto = l.depois;
				l.depois = null;
				final Tarefa t = continuar(quem, g, gesto);
				if (t != null) {
					ColoEMontaria.porAoLado(quem, g);
					comecar(l, gesto.talento, t, null);
				}
			}
			if (Preferencias.de(quem, AJUDA) && podeAgora(quem))
				porPerto(quem, g, l, agora);
			final int catou = l.papo.viver(quem, corpo(quem), agora);
			if (catou > 0 && (l.tarefa == null || l.tarefa instanceof Catar))
				l.somar(Talento.CARGA, Talentos.nivel(g, Talento.CARGA) > 0 ? catou : 0);
			if (l.tarefa == null && l.depois == null && !l.papo.entregando() && l.papo.haPerto(quem.position(), new Catar(l.papo, quem.position()).longe()))
				comecar(l, l.talento, new Catar(l.papo, quem.position()), null);
			if (l.area != null && l.tarefa == null && l.depois == null && !l.papo.entregando() && agora >= l.voltaEm)
				voltarAArea(quem, g, l, agora);
			if (agora % 20 == 0 && l.tarefa == null && l.depois == null && !l.papo.entregando())
				obraPrima(quem, g, l, agora);
			if (agora >= l.ninhoEm && ninhoPerto(quem, l, agora))
				l.ninhoEm = agora + Medidas.um("ninho");
		}
		if (agora >= l.gravaEm) {
			gravar(quem, l);
			l.gravaEm = agora + MINUTO;
		}
		if (agora % 4 == 0)
			mostrar(quem, l);
	}

	/** A roça amadureceu, puseram mudas ou blocos na estaca: ele volta ao trabalho dele sem ninguém pedir outra vez. */
	private static void voltarAArea(ServerPlayer quem, Guardado g, Lida l, int agora) {
		l.voltaEm = agora + VOLTA;
		if (ColoEMontaria.montado(quem) || !l.area.closerToCenterThan(quem.position(), VOLTA_DE))
			return;
		final Optional<Ordem> o = NaArea.deVolta(quem, l.area);
		if (o == null)
			l.area = null;
		else if (o.isPresent() && o.get().comecar(quem, g, l.area, Direction.UP, ItemStack.EMPTY) instanceof Tarefa t) {
			ColoEMontaria.porAoLado(quem, g);
			comecar(l, o.get().talento(), t, o.get());
		}
	}

	/** Há um ninho cheio por perto? Qualquer galeto percebe: à toa e parado, olha para lá e cisca, uma vez para cada ninho. False = agora não deu para olhar. */
	private static boolean ninhoPerto(ServerPlayer quem, Lida l, int agora) {
		final GaloEntity c = corpo(quem);
		final AoLado passos = ColoEMontaria.aoLado(quem);
		if (c == null || passos == null || l.tarefa != null || !passos.parado(agora))
			return false;
		Achados.ninhoPerto(quem.level(), c.blockPosition(), Achados.FAREJA).filter(n -> !n.equals(l.ninho)).ifPresent(n -> {
			l.ninho = n;
			passos.apontar(c, Vec3.atCenterOf(n), agora);
			quem.displayClientMessage(Textos.t("trabalho.ninho", Apelidos.nome(ColoEMontaria.guardadoFora(quem))), true);
		});
		return true;
	}

	/** Virou mestre num ofício e está parado ao lado da pessoa: faz a obra-prima dele, na frente dela. */
	private static void obraPrima(ServerPlayer quem, Guardado g, Lida l, int agora) {
		final GaloEntity c = corpo(quem);
		final AoLado passos = ColoEMontaria.aoLado(quem);
		if (c == null)
			return;
		c.labuta().conhecer(g, Expediente.doDia(quem, g.id()));
		final Talento t = Talentos.deveObraPrima(g);
		if (t != null && passos != null && passos.parado(agora) && c.onGround() && ObraPrima.haQuemVeja(quem, c))
			comecar(l, t, new FazObraPrima(quem, c, g, t), null);
		else
			c.pedir(t == null ? GaloEntity.PEDE_NADA : GaloEntity.PEDE_MOSTRAR);
	}

	private static void comecar(Lida l, Talento t, Tarefa nova, @Nullable Ordem ordem) {
		l.tarefa = nova;
		l.ordem = ordem;
		l.talento = t;
		l.contados = 0;
	}

	private static void trabalhar(ServerPlayer quem, Guardado g, Lida l, int agora) {
		final Tarefa t = l.tarefa;
		final GaloEntity c = corpo(quem);
		final AoLado passos = ColoEMontaria.aoLado(quem);
		l.escondido = c == null ? l.escondido + 1 : 0;
		if (!t.foco().closerThan(quem.position(), t.longe()) || l.escondido > SEM_CHAO) {
			largar(quem, l);
			return;
		}
		if (l.papo.entregando())
			return;
		if (c != null && passos != null && passos.naoAlcanca(t.onde()) && !t.semLugar()) {
			avisar(quem, "companheiro.nao_alcanco");
			largar(quem, l);
			return;
		}
		final boolean chegou = c != null && passos != null && passos.chegou(t.onde()), segue = t.andar(quem, Talentos.ritmo(g, l.talento) * (Expediente.doDia(quem, g.id()) ? 1 + BaseRegras.oficio().doDia() / 100.0 : 1), chegou);
		final int novos = t.feitos() - l.contados;
		if (novos > 0) {
			l.contados += novos;
			if (t.ensina()) {
				l.somar(l.talento, novos);
				if (c != null && Achadinho.achou(g.id(), novos, c.getRandom()))
					Achadinho.oque(quem.level(), c.blockPosition()).forEach(s -> Achadinho.mostrar(quem.level(), c, s));
			}
		}
		if (c != null && chegou && !t.bica() && agora >= l.gestoEm && (novos > 0 || t.total() == 0)) {
			t.gesto(c, l.talento);
			l.gestoEm = agora + (novos > 0 ? GESTO : 4 * GESTO);
		}
		if (segue)
			return;
		if (c != null && t.feitos() >= CANTA)
			Vozes.tocar(Vozes.Som.ALEGRIA, quem.level(), c, c.especie(), 0.3f);
		largar(quem, l);
	}

	/** Larga o que estava fazendo, resolve o que ficou pela metade e põe na conta dele o que já fez. */
	private static void largar(ServerPlayer quem, Lida l) {
		final Tarefa t = l.tarefa;
		if (t == null)
			return;
		if (t.ensina())
			l.somar(l.talento, t.feitos() - l.contados);
		l.tarefa = null;
		l.ordem = null;
		t.encerrar(quem);
		l.voltaEm = quem.level().getServer().getTickCount() + VOLTA;
		gravar(quem, l);
	}

	private static void fechar(ServerPlayer quem, Lida l) {
		largar(quem, l);
		l.papo.esvaziar(quem);
		gravar(quem, l);
	}

	private static void sair(ServerPlayer quem) {
		final Lida l = LIDAS.get(quem.getUUID());
		if (l == null)
			return;
		fechar(quem, l); // com ela ainda aqui: a árvore que estava no ar cai no papo dele, e dele vai para a pessoa
		LIDAS.remove(quem.getUUID());
		ServerPlayNetworking.send(quem, Andamento.NINGUEM);
	}

	/** Os serviços vão para a memória do galeto de uma vez. Passou da conta de aprender: ele sobe um nível naquele trabalho, e a pessoa vê. */
	private static void gravar(ServerPlayer quem, Lida l) {
		final EquipeTreinador eq = EquipeTreinador.de(quem);
		final Guardado antes = eq.achar(l.galeto);
		if (antes != null && !l.feitos.isEmpty()) {
			Memoria m = antes.memoria();
			for (Map.Entry<Talento, Integer> e : l.feitos.entrySet())
				m = m.comServicos(e.getKey(), e.getValue());
			final Guardado depois = antes.comMemoria(m);
			EquipeTreinador.gravar(quem, eq.mudar(l.galeto, g -> depois));
			l.feitos.forEach((t, n) -> Expediente.somar(quem, l.galeto, t, n, SUOR));
			for (Talento t : l.feitos.keySet())
				if (!Talentos.aprendeu(antes, t) && Talentos.aprendeu(depois, t))
					ServerPlayNetworking.send(quem, new Aviso(Assunto.APRENDEU, t, depois.especie(), Talentos.nivel(depois, t), false));
			XpBando.trabalhou(quem, Map.of(l.galeto, l.feitos.values().stream().mapToInt(Integer::intValue).sum()), 1);
		}
		l.feitos.clear();
	}

	private static void mostrar(ServerPlayer quem, Lida l) {
		final Tarefa t = l.tarefa;
		final boolean aVista = corpo(quem) != null || ColoEMontaria.noBraco(quem);
		final Andamento a = new Andamento(Optional.of(l.galeto), Optional.ofNullable(t == null ? null : l.talento), t == null ? 0 : t.feitos(), t == null ? 0 : t.total(), aVista);
		if (a.equals(l.mandado))
			return;
		l.mandado = a;
		ServerPlayNetworking.send(quem, a);
	}

	// ---------------------------------------------------------------- para as ordens e para o corpo

	/** O galeto desta pessoa no mundo agora (null = está no braço, escondido ou nenhum). */
	static @Nullable GaloEntity corpo(ServerPlayer quem) {
		return ColoEMontaria.corpo(quem);
	}

	/** O serviço a que o corpo dele tem de ir agora (null = à toa, ou levando para a pessoa o que já catou). */
	static @Nullable Tarefa vaiA(ServerPlayer quem) {
		final Lida l = LIDAS.get(quem.getUUID());
		return l == null || l.papo.entregando() ? null : l.tarefa;
	}

	/** Ainda há coisa no papo dele, ou no chão para ele catar? */
	public static boolean leva(ServerPlayer quem) {
		final Lida l = LIDAS.get(quem.getUUID());
		return l != null && (l.papo.leva() || l.papo.noChao() > 0);
	}

	/** O que saiu deste bloco cai ali mesmo, e ele cata depois. */
	static void cair(ServerPlayer quem, Vec3 onde, List<ItemStack> oque) {
		cair(quem, quem.level(), onde, oque);
	}

	/** O mesmo, no mundo em que o bloco estava: se a pessoa já foi para outro, ele leva junto. */
	static void cair(ServerPlayer quem, ServerLevel mundo, Vec3 onde, List<ItemStack> oque) {
		final Lida l = LIDAS.get(quem.getUUID());
		if (l != null)
			l.papo.cair(quem, mundo, onde, oque);
	}

	/** O que ele fisgou pula da água para o lado dele. */
	static void pular(ServerPlayer quem, Vec3 deOnde, List<ItemStack> oque) {
		final Lida l = LIDAS.get(quem.getUUID());
		if (l != null)
			l.papo.pular(quem, deOnde, corpo(quem), oque);
	}

	/** As plantas desta pessoa podem dar um pulo agora? Só de tempos em tempos; perguntar já gasta a vez. */
	static boolean podeRegar(ServerPlayer quem) {
		final long agora = quem.level().getGameTime();
		if (agora - REGOU.getOrDefault(quem.getUUID(), Long.MIN_VALUE / 2) < Medidas.um("rega_de_novo"))
			return false;
		REGOU.put(quem.getUUID(), agora);
		return true;
	}

	static void avisar(ServerPlayer quem, String chave) {
		quem.displayClientMessage(Textos.t(chave).withStyle(ChatFormatting.GRAY), true);
	}
}
