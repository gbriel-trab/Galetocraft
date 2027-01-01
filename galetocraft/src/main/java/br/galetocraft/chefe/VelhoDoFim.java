package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.captura.Memoria;
import br.galetocraft.chefe.VelhoRegras.Pedido;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Roda;
import br.galetocraft.evolucao.Evolucao;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mestre.AssentoEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mundo.Dia;
import br.galetocraft.registro.EnfeitesDoVelho;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Mote;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vilas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O velho do Fim do mundo ({@link VelhoRegras}): sentado na beira da ilha do meio, de costas para quem chega, olhando o escuro. Quem já venceu
 * a Noite dos Mestres pode lutar com ele, cinco contra cinco; cumprir o pedido que ele faz a cada dia; sentar-se na pedra ao lado e olhar o céu; e
 * trazer um prato de cada povo do mundo, que acende um retalho do manto dele. Ninguém avisa que ele existe: um galista e o quadro de uma vila
 * cochicham, uma vez cada um.
 */
public final class VelhoDoFim {
	private static final VelhoRegras N = VelhoRegras.N;
	/** Até aqui dele dá para conversar. */
	private static final double ALCANCE = 8;
	/** Para que lados da ilha ele pode ficar, em graus: sempre entre duas das torres, que ficam de 36 em 36. O primeiro é o de quem o vê de costas ao chegar. */
	private static final int[] LADOS = { 162, 198, 126, 234, 90, 270, 54, 306 };
	/** A folga de cada canto em que se procura chão, e até onde dali se ajeita o lugar das duas pedras e da roda. */
	static final int FOLGA = 8;
	private static final int AJEITA = 5;
	/** O meio do canto dele, contando as duas pedras e a roda riscada: quantos blocos à frente e à esquerda da pedra dele. */
	private static final double[] MEIO = { 1.4, 0.7 };
	/** Em quantas passadas (de 5 ticks) ele tem de estar de volta à pedra, andando. */
	private static final int VOLTA = 40;
	private static final List<String> NO_FIM = List.of("#minecraft:is_end");

	/** Quem já falou dele a esta pessoa. */
	public static final int GALISTA = 1, QUADRO = 2;

	/**
	 * O que uma pessoa fez com ele. O jogo dela também sabe.
	 *
	 * @param vitorias   na Rinha grande
	 * @param pratos     os povos cujo retalho já acendeu
	 * @param manto      já ganhou o prêmio do manto inteiro
	 * @param escolhidos quantos presentes de escolher ela já levou
	 * @param diaRinha   o último dia em que venceu a Rinha grande
	 * @param diaPedido  o último dia em que cumpriu o pedido
	 * @param cochichos  {@link #GALISTA} e {@link #QUADRO}, somados
	 * @param conhece    já conversou com ele
	 */
	public record Livro(int vitorias, List<String> pratos, boolean manto, int escolhidos, long diaRinha, long diaPedido, int cochichos, boolean conhece) {
		static final Codec<Livro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("vitorias", 0).forGetter(Livro::vitorias),
				Codec.STRING.listOf().optionalFieldOf("pratos", List.of()).forGetter(Livro::pratos), Codec.BOOL.optionalFieldOf("manto", false).forGetter(Livro::manto),
				Codec.INT.optionalFieldOf("escolhidos", 0).forGetter(Livro::escolhidos), Codec.LONG.optionalFieldOf("dia_rinha", -1L).forGetter(Livro::diaRinha),
				Codec.LONG.optionalFieldOf("dia_pedido", -1L).forGetter(Livro::diaPedido), Codec.INT.optionalFieldOf("cochichos", 0).forGetter(Livro::cochichos),
				Codec.BOOL.optionalFieldOf("conhece", false).forGetter(Livro::conhece)).apply(i, Livro::new));
		public static final Livro NOVO = new Livro(0, List.of(), false, 0, -1, -1, 0, false);

		Livro venceu(long dia) {
			return new Livro(vitorias + 1, pratos, manto, escolhidos, dia, diaPedido, cochichos, conhece);
		}

		Livro cumpriu(long dia) {
			return new Livro(vitorias, pratos, manto, escolhidos, diaRinha, dia, cochichos, conhece);
		}

		Livro comPrato(String povo) {
			return new Livro(vitorias, Stream.concat(pratos.stream(), Stream.of(povo)).distinct().toList(), manto, escolhidos, diaRinha, diaPedido, cochichos, conhece);
		}

		Livro comManto() {
			return new Livro(vitorias, pratos, true, escolhidos, diaRinha, diaPedido, cochichos, conhece);
		}

		Livro escolheu() {
			return new Livro(vitorias, pratos, manto, escolhidos + 1, diaRinha, diaPedido, cochichos, conhece);
		}

		Livro ouviu(int quem) {
			return new Livro(vitorias, pratos, manto, escolhidos, diaRinha, diaPedido, cochichos | quem, conhece);
		}

		Livro conversou() {
			return new Livro(vitorias, pratos, manto, escolhidos, diaRinha, diaPedido, cochichos, true);
		}

		/** Os povos cujo retalho ainda está apagado. */
		public List<String> faltam() {
			return Povos.todos().stream().map(PovoDoMundo::id).filter(id -> !pratos.contains(id)).toList();
		}
	}

	private static final AttachmentType<Livro> LIVRO = AttachmentRegistry.create(GaletocraftMod.id("velho_do_fim"),
			b -> b.persistent(Livro.CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(Livro.CODEC), AttachmentSyncPredicate.targetOnly()));
	/** Onde ele se senta. Fica no mundo de cima, como tudo que é do mundo. */
	private static final AttachmentType<BlockPos> LUGAR = AttachmentRegistry.create(GaletocraftMod.id("pedra_do_velho"), b -> b.persistent(BlockPos.CODEC));

	/** O que se faz com ele. */
	public enum Acao { RINHA, PEDIDO, CEU, PRATO, PRESENTE }

	/** Por que a conversa se abre: clicaram nele, a luta acabou e há um presente a escolher, ou mudou alguma coisa com a tela já aberta. */
	public enum Vez { CLICOU, VOLTOU, MUDOU }

	/**
	 * Servidor → cliente: a conversa.
	 *
	 * @param riscado   o mote riscado no chão para a Rinha grande; vazio = nenhum
	 * @param bando     as espécies do Bando dele nela
	 * @param rendeu    a Rinha grande já deu XP hoje
	 * @param pedido    o de hoje ({@link VelhoRegras#pedidos})
	 * @param cumprido  a pessoa já o cumpriu hoje
	 * @param dele      quem ele manda no pedido, e quem ele empresta (vazio = ninguém)
	 * @param sorteou   quem ele escolheu do Bando da pessoa (vazio = ela escolhe)
	 * @param quer      o povo de que ele quer um prato; vazio = de nenhum que a pessoa conheça
	 * @param presentes os de escolher; vazio = nenhum esperando
	 * @param estatua   a espécie da estátua que também se pode escolher; vazio = nenhuma
	 */
	public record Abrir(int entidade, String riscado, List<String> bando, boolean rendeu, String pedido, boolean cumprido, List<String> dele, List<String> empresta, List<UUID> sorteou, String quer,
			List<ItemStack> presentes, String estatua, Vez vez) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("velho_abrir"));
		private static final StreamCodec<io.netty.buffer.ByteBuf, List<String>> TEXTOS = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8));
		private static final StreamCodec<io.netty.buffer.ByteBuf, List<UUID>> QUEM = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(8));
		private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> COISAS = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(8));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.of((b, a) -> {
			b.writeVarInt(a.entidade());
			b.writeUtf(a.riscado());
			TEXTOS.encode(b, a.bando());
			b.writeBoolean(a.rendeu());
			b.writeUtf(a.pedido());
			b.writeBoolean(a.cumprido());
			TEXTOS.encode(b, a.dele());
			TEXTOS.encode(b, a.empresta());
			QUEM.encode(b, a.sorteou());
			b.writeUtf(a.quer());
			COISAS.encode(b, a.presentes());
			b.writeUtf(a.estatua());
			b.writeEnum(a.vez());
		}, b -> new Abrir(b.readVarInt(), b.readUtf(), TEXTOS.decode(b), b.readBoolean(), b.readUtf(), b.readBoolean(), TEXTOS.decode(b), TEXTOS.decode(b), QUEM.decode(b), b.readUtf(),
				COISAS.decode(b), b.readUtf(), b.readEnum(Vez.class)));

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor. {@code qual}: qual dos três presentes (o último é a estátua, quando há uma); {@code vao}: quem vai no pedido, na ordem. */
	public record Fazer(int entidade, Acao acao, int qual, List<UUID> vao) implements CustomPacketPayload {
		public static final Type<Fazer> TIPO = new Type<>(GaletocraftMod.id("velho_fazer"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Fazer> CODEC = StreamCodec.of((b, f) -> {
			b.writeVarInt(f.entidade());
			b.writeEnum(f.acao());
			b.writeVarInt(f.qual());
			Abrir.QUEM.encode(b, f.vao());
		}, b -> new Fazer(b.readVarInt(), b.readEnum(Acao.class), b.readVarInt(), Abrir.QUEM.decode(b)));

		public Fazer(int entidade, Acao acao) {
			this(entidade, acao, 0, List.of());
		}

		@Override
		public Type<Fazer> type() {
			return TIPO;
		}
	}

	// só com o mundo aberto
	private static @Nullable VelhoEntity corpo;
	/** Com quem ele está lutando; e a de quem se espera a cena do fim para ele voltar à pedra. */
	private static @Nullable UUID luta, cena;
	private static int volta;
	/** De quem a luta acabou com um presente a escolher: a conversa se abre depois da cena. */
	private static final Set<UUID> VOLTA_A_TELA = new HashSet<>();

	private VelhoDoFim() {}

	public static void registrar() {
		VelhoEntity.registrarTipo();
		EnfeitesDoVelho.registrar();
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Fazer.TIPO, Fazer.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Fazer.TIPO, (f, ctx) -> fazer(ctx.player(), f));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			corpo = null;
			luta = cena = null;
			VOLTA_A_TELA.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(VelhoDoFim::tick);
		Lugares.fonte((p, saida) -> {
			final BlockPos onde = p.level().getServer().overworld().getAttached(LUGAR);
			if (onde != null && livro(p).conhece())
				saida.accept(new Lugares.Lugar("velho", Level.END, onde, Textos.t("velho.nome")));
		});
	}

	public static Livro livro(Player p) {
		return p.getAttachedOrElse(LIVRO, Livro.NOVO);
	}

	// ---------------------------------------------------------------- a pedra dele

	private static void tick(MinecraftServer s) {
		final ServerLevel fim = s.getLevel(Level.END);
		if (fim == null || corpo == null && fim.players().isEmpty())
			return;
		if (s.getTickCount() % 20 == 0)
			olhar(fim);
		if (s.getTickCount() % 5 == 0) {
			voltarAPedra(fim);
			VOLTA_A_TELA.removeIf(id -> reabrir(fim, id));
		}
	}

	private static void olhar(ServerLevel fim) {
		if (corpo != null && corpo.isRemoved()) {
			corpo = null;
			luta = null;
		}
		if (luta != null || fim.players().isEmpty())
			return;
		final BlockPos onde = lugar(fim);
		if (corpo != null && (onde == null || !corpo.casa().equals(Vec3.atBottomCenterOf(onde)) || Presenca.maisPerto(fim, corpo.casa()) > Presenca.LONGE)) {
			corpo.discard();
			corpo = null;
		}
		if (corpo != null || onde == null || Presenca.maisPerto(fim, Vec3.atBottomCenterOf(onde)) > Presenca.PERTO || !fim.isPositionEntityTicking(onde))
			return;
		final VelhoEntity v = new VelhoEntity(VelhoEntity.TIPO, fim);
		v.morar(onde, frente(onde));
		v.sentarSe();
		if (fim.addFreshEntity(v))
			corpo = v;
	}

	/** De costas para o meio da ilha. */
	private static float frente(BlockPos onde) {
		return (float) Math.toDegrees(Math.atan2(onde.getZ() + 0.5, onde.getX() + 0.5)) - 90;
	}

	/** O lugar de antes, se ainda serve; senão, um novo. Null = o terreno do melhor canto ainda não chegou, ou nenhum serve. */
	private static @Nullable BlockPos lugar(ServerLevel fim) {
		final ServerLevel principal = fim.getServer().overworld();
		final BlockPos antes = principal.getAttached(LUGAR);
		if (antes != null && (!fim.isPositionEntityTicking(antes) || Clareira.serve(fim, antes)))
			return antes;
		for (BlockPos canto : cantos()) {
			if (!Clareira.chegou(fim, canto, FOLGA))
				return null; // sempre o mesmo lugar, venha a pessoa de onde vier
			final BlockPos achou = Clareira.escolher(fim, canto, FOLGA, NO_FIM, false), onde = achou == null ? null : ajeitar((x, z) -> chao(fim, x, z), b -> Clareira.serve(fim, b), achou);
			if (onde == null)
				continue;
			principal.setAttached(LUGAR, onde);
			return onde;
		}
		return null;
	}

	/** Os cantos da ilha em que ele pode ficar, do melhor para o pior. */
	static List<BlockPos> cantos() {
		return N.longe().stream().flatMap(longe -> IntStream.of(LADOS).mapToObj(lado -> BlockPos.containing(Math.cos(Math.toRadians(lado)) * longe, 64, Math.sin(Math.toRadians(lado)) * longe))).toList();
	}

	/** Perto daqui, onde as duas pedras e a roda riscada ficam no mesmo chão; null = em lugar nenhum. */
	static @Nullable BlockPos ajeitar(IntBinaryOperator chao, Predicate<BlockPos> serve, BlockPos meio) {
		final List<BlockPos> perto = new ArrayList<>();
		for (int x = -AJEITA; x <= AJEITA; x++)
			for (int z = -AJEITA; z <= AJEITA; z++)
				perto.add(new BlockPos(meio.getX() + x, chao.applyAsInt(meio.getX() + x, meio.getZ() + z), meio.getZ() + z));
		return perto.stream().sorted(Comparator.comparingDouble(b -> b.distSqr(meio))).filter(b -> serve.test(b) && plano(chao, b)).findFirst().orElse(null);
	}

	private static boolean plano(IntBinaryOperator chao, BlockPos b) {
		final double a = Math.toRadians(frente(b));
		for (double f = -1; f <= 4; f++)
			for (double e = -1.5; e <= 2.5; e++) {
				final double x = b.getX() + 0.5 - Math.sin(a) * f + Math.cos(a) * e, z = b.getZ() + 0.5 + Math.cos(a) * f + Math.sin(a) * e;
				if (chao.applyAsInt((int) Math.floor(x), (int) Math.floor(z)) != b.getY())
					return false;
			}
		return true;
	}

	private static int chao(ServerLevel fim, int x, int z) {
		return fim.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	/** Acabou a luta e a cena: ele anda de volta e se senta. */
	private static void voltarAPedra(ServerLevel fim) {
		if (corpo == null || corpo.isRemoved() || corpo.sentado() || luta != null)
			return;
		if (cena != null && fim.getPlayerByUUID(cena) instanceof ServerPlayer p && GerenciadorRinhas.emCena(p))
			return;
		cena = null;
		final Vec3 casa = corpo.casa();
		if (corpo.position().distanceTo(casa) < 1.3 || ++volta > VOLTA)
			corpo.sentarSe();
		else
			corpo.getNavigation().moveTo(casa.x, casa.y, casa.z, 1);
	}

	// ---------------------------------------------------------------- a conversa

	/** A frase com que este alguém fala dele, uma vez só, a quem já venceu a Noite e ainda não o achou; null = nada a dizer. Ela fica nos recados. */
	public static @Nullable Component cochicho(ServerPlayer p, int quem) {
		final Livro b = livro(p);
		if (b.conhece() || (b.cochichos() & quem) != 0 || !NoiteDosMestres.venceu(p))
			return null;
		p.setAttached(LIVRO, b.ouviu(quem));
		final Component frase = Textos.t(quem == GALISTA ? "velho.cochicho.galista" : "velho.cochicho.quadro");
		Recados.guardar(p, quem == GALISTA ? Recados.Assunto.GALISTA : Recados.Assunto.VILA, frase, null);
		return frase;
	}

	static void clicar(ServerPlayer p, VelhoEntity v) {
		if (v != corpo || p.isSpectator() || GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p))
			return;
		if (ocupado(p))
			return;
		v.atender(p);
		if (!NoiteDosMestres.venceu(p)) {
			v.dizer(Textos.t("velho.ainda_nao"));
			return;
		}
		if (EquipeTreinador.de(p).equipe().isEmpty()) {
			p.displayClientMessage(Textos.t("rinha.aviso.bando_vazio").withStyle(ChatFormatting.GOLD), true);
			return;
		}
		if (!livro(p).conhece())
			p.setAttached(LIVRO, livro(p).conversou());
		abrir(p, Vez.CLICOU);
	}

	/** Ele está lutando com outra pessoa? Quem veio falar com ele fica sabendo. */
	private static boolean ocupado(ServerPlayer p) {
		if (luta == null)
			return false;
		if (p.level().getPlayerByUUID(luta) instanceof Player outro && outro != p)
			p.displayClientMessage(Textos.t("velho.espere", outro.getName()).withStyle(ChatFormatting.GRAY), true);
		return true;
	}

	private static boolean pode(ServerPlayer p) {
		return corpo != null && !corpo.isRemoved() && p.level() == corpo.level() && p.isAlive() && !p.isSpectator() && p.position().distanceTo(corpo.position()) <= ALCANCE && NoiteDosMestres.venceu(p)
				&& !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p) && !EquipeTreinador.de(p).equipe().isEmpty();
	}

	private static long semente(ServerPlayer p) {
		return p.level().getServer().overworld().getSeed();
	}

	private static void abrir(ServerPlayer p, Vez vez) {
		if (!pode(p))
			return;
		final Livro b = livro(p);
		final long hoje = Dia.hoje(p.level());
		final Mote m = N.riscado(b.vitorias());
		final Pedido q = N.hoje(semente(p), hoje);
		final VelhoRegras.Dia dia = N.galetos(q, semente(p), hoje);
		final String quer = quer(p, b, hoje);
		ServerPlayNetworking.send(p, new Abrir(corpo.getId(), m == null ? "" : m.id(), bando(p, b).stream().map(Guardado::especie).toList(), b.diaRinha() == hoje, q.id(), b.diaPedido() == hoje,
				dia.dele(), dia.empresta(), q.sorteia() ? sorteou(p, q, hoje).stream().map(Guardado::id).toList() : List.of(), quer == null ? "" : quer, presentes(p, b), estatua(p), vez));
	}

	/** O povo de que ele quer um prato: um que a pessoa já visitou e cujo retalho ainda está apagado. O mesmo o dia todo. */
	private static @Nullable String quer(ServerPlayer p, Livro b, long hoje) {
		final Set<String> visitou = new HashSet<>();
		Vilas.conhecidas(p, p.level().getServer().overworld()).forEach(v -> visitou.add(v.estilo()));
		final List<String> l = b.faltam().stream().filter(visitou::contains).toList();
		return l.isEmpty() ? null : l.get((int) Math.floorMod(hoje, l.size()));
	}

	/** O Bando dele contra esta pessoa. */
	private static List<Guardado> bando(ServerPlayer p, Livro b) {
		if (N.igual(b.vitorias()))
			return EquipeTreinador.de(p).equipe().stream().map(g -> new Guardado(UUID.randomUUID(), g.especie(), g.individuo().copia(), Memoria.NOVA.comApelido(g.memoria().apelido()))).toList();
		return N.time(comeco(p), p.getRandom());
	}

	/** A espécie que a pessoa escolheu no começo do jogo; se não a tem mais, outra das iniciais que ela tenha, ou a primeira delas. */
	private static String comeco(ServerPlayer p) {
		final List<Guardado> l = EquipeTreinador.de(p).todos();
		// as adultas das oito: ele luta de igual para igual, e é a adulta que as constelações conhecem
		final List<String> iniciais = EscolhaInicial.iniciais().stream().map(Especie::formaAdulta).toList();
		return Stream.concat(l.stream().filter(g -> g.memoria().inicial()), l.stream()).map(g -> Evolucao.adulta(g) == null ? g.especie() : Evolucao.adulta(g).id()).filter(iniciais::contains).findFirst().orElse(iniciais.getFirst());
	}

	/** Quem ele escolhe do Bando desta pessoa hoje. */
	private static List<Guardado> sorteou(ServerPlayer p, Pedido q, long hoje) {
		final List<Guardado> l = new ArrayList<>(EquipeTreinador.de(p).equipe());
		l.sort(Comparator.comparing(Guardado::id));
		Collections.shuffle(l, new Random(semente(p) * 13 + hoje * 6_113 + p.getUUID().getLeastSignificantBits()));
		return l.subList(0, Math.min(q.seus(), l.size()));
	}

	/** De quem é a estátua que ele dá: do primeiro do Bando que ainda não tem a dele. Vazio = todos têm (ou são primeiras formas, que não têm estátua). */
	private static String estatua(ServerPlayer p) {
		return EquipeTreinador.de(p).equipe().stream().map(Guardado::especie).filter(e -> Plantas.folha(Plantas.estatua(e)) != null && !br.galetocraft.trabalho.obra.Livro.tem(p, Plantas.estatua(e))).findFirst().orElse("");
	}

	/** Os de escolher, se há algum esperando: sempre os mesmos até ela escolher. Sem estátua a dar, o terceiro é uma marmita. */
	private static List<ItemStack> presentes(ServerPlayer p, Livro b) {
		if (b.vitorias() / N.escolha() <= b.escolhidos())
			return List.of();
		final Random r = new Random(p.getUUID().getLeastSignificantBits() + b.escolhidos() * 7_368_787L);
		final List<Map.Entry<String, Integer>> penas = List.copyOf(N.penas().entrySet());
		final Map.Entry<String, Integer> pena = penas.get(b.escolhidos() % penas.size());
		final List<ItemStack> l = new ArrayList<>(List.of(item(pena.getKey(), pena.getValue())));
		if (!Povos.todos().isEmpty())
			l.add(item(Povos.todos().get(r.nextInt(Povos.todos().size())).prato().id(), N.comida()));
		if (!estatua(p).isEmpty())
			return l;
		final List<ItemDeRinha> marmitas = Stream.of(ItemDeRinha.values()).filter(i -> i.uso == ItemDeRinha.Uso.MARMITA).toList();
		l.add(new ItemStack(marmitas.get(r.nextInt(marmitas.size())).item(), N.marmitas()));
		return l;
	}

	private static ItemStack item(String id, int quantos) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)), quantos);
	}

	private static void fazer(ServerPlayer p, Fazer f) {
		if (corpo == null || corpo.getId() != f.entidade() || !pode(p) || ocupado(p))
			return;
		switch (f.acao()) {
			case RINHA -> rinha(p);
			case PEDIDO -> pedido(p, f.vao());
			case CEU -> olharOCeu(p);
			case PRATO -> prato(p);
			case PRESENTE -> presente(p, f.qual());
		}
	}

	// ---------------------------------------------------------------- as lutas

	private static void rinha(ServerPlayer p) {
		final Livro b = livro(p);
		final long hoje = Dia.hoje(p.level());
		final Mote mote = N.riscado(b.vitorias());
		final Desafio d = new Desafio(Desafio.Tipo.FIM, Textos.em(p, "velho.nome"), Textos.em(p, "velho.nome"), bando(p, b))
				.falando(Textos.em(p, N.igual(b.vitorias()) ? "velho.abertura.igual" : mote == null ? "velho.abertura.primeira" : "velho.abertura"))
				.nofim(Textos.em(p, "velho.fim.perdeu"), Textos.em(p, "velho.fim.deixou")).aoVencer(Textos.em(p, "velho.fim.venceu"))
				.comAte(N.cabem()).aoTerminar(r -> acabouRinha(r, hoje));
		if (mote != null)
			d.comMote(mote, null);
		if (b.diaRinha() == hoje)
			d.semXp().semTempera();
		comecar(p, d, null);
	}

	private static void pedido(ServerPlayer p, List<UUID> vao) {
		final long hoje = Dia.hoje(p.level());
		final Pedido q = N.hoje(semente(p), hoje);
		final VelhoRegras.Dia dia = N.galetos(q, semente(p), hoje);
		final EquipeTreinador eq = EquipeTreinador.de(p);
		final List<Guardado> seus = q.empresta() ? dia.empresta().stream().map(e -> VelhoRegras.galeto(e, N.nivel(), p.getRandom())).toList()
				: q.sorteia() ? sorteou(p, q, hoje) : vao.stream().distinct().map(id -> eq.equipe().stream().filter(g -> g.id().equals(id)).findFirst().orElse(null)).filter(Objects::nonNull).limit(q.seus()).toList();
		final String barra = q.barra(seus.stream().map(g -> DadosGaletocraft.get().especie(g.especie())).filter(Objects::nonNull).toList());
		if (barra != null) {
			p.displayClientMessage(Textos.t("velho.barra." + barra).withStyle(ChatFormatting.GOLD), true);
			return;
		}
		final int nivel = N.nivel(q, RuinasRegras.media(seus.stream().map(g -> g.individuo().nivel()).toList()));
		final Desafio d = new Desafio(Desafio.Tipo.FIM, Textos.em(p, "velho.nome"), Textos.em(p, "velho.nome"), dia.dele().stream().map(e -> VelhoRegras.galeto(e, nivel, p.getRandom())).toList())
				.falando(Textos.em(p, "velho.pedido." + q.id() + ".regra"))
				.nofim(Textos.em(p, "velho.fim.perdeu"), Textos.em(p, "velho.fim.deixou")).aoVencer(Textos.em(p, "velho.fim.venceu"))
				.comAte(q.seus(), q.dele()).comAgrados(!q.semAgrado())
				.pedindo(new Desafio.Pedido(q.id(), Textos.em(p, "velho.pedido." + q.id()), Textos.em(p, "velho.pedido." + q.id() + ".regra"), q.rodadas(), q.emPe()))
				.aoTerminar(r -> acabouPedido(r, q, hoje));
		if (q.mote() != null)
			d.comMote(q.mote(), null);
		if (livro(p).diaPedido() == hoje)
			d.semXp().semTempera();
		if (q.empresta())
			d.emprestando(seus);
		comecar(p, d, q.empresta() ? null : seus.stream().map(Guardado::id).toList());
	}

	/** Ele se levanta e a arena se abre para o lado de quem veio: as pedras, a roda riscada e quem estiver olhando o céu ficam fora dela. */
	private static void comecar(ServerPlayer p, Desafio d, @Nullable List<UUID> vao) {
		final VelhoEntity v = corpo;
		p.stopRiding();
		final Vec3 pe = p.position(), roda = Roda.lugar(p, pe.add(pe.subtract(v.aPartirDaPedra(MEIO[0], MEIO[1]))), true);
		v.sentar(false);
		luta = p.getUUID();
		if (roda == null || !GerenciadorRinhas.iniciar(p, d.com(v).em(roda).comandadoPor(Comandante.MESTRE), vao)) {
			luta = null;
			v.sentarSe();
			v.dizer(Textos.t("galista.nao_cabe"));
		}
	}

	private static void acabou(ServerPlayer p) {
		luta = null;
		cena = p.getUUID();
		volta = 0;
	}

	private static void acabouRinha(EventosRinha.Resultado r, long dia) {
		final ServerPlayer p = r.jogador();
		acabou(p);
		if (!r.venceu())
			return;
		final Livro b = livro(p).venceu(dia);
		p.setAttached(LIVRO, b);
		if (b.vitorias() == 1)
			Trofeus.ganhar(p, "fim");
		if (b.vitorias() == N.riscada())
			dar(p, "velho.premio.riscada", item("roda_riscada", 1));
		if (!presentes(p, b).isEmpty())
			VOLTA_A_TELA.add(p.getUUID());
	}

	private static void acabouPedido(EventosRinha.Resultado r, Pedido q, long dia) {
		final ServerPlayer p = r.jogador();
		acabou(p);
		if (!r.venceu())
			return;
		final Livro b = livro(p);
		if (!q.cumpriu(r))
			GerenciadorRinhas.dizer(p, Textos.t("velho.pedido.quase").withStyle(ChatFormatting.GRAY));
		else if (b.diaPedido() != dia) {
			p.setAttached(LIVRO, b.cumpriu(dia));
			dar(p, "velho.premio.pedido", premio(p, q).toArray(ItemStack[]::new));
		}
	}

	/** As coisas do prêmio de um pedido; "prato" são pratos de povos diferentes. */
	private static List<ItemStack> premio(ServerPlayer p, Pedido q) {
		final List<ItemStack> l = new ArrayList<>();
		q.premio().forEach((id, quantos) -> {
			if (!id.equals("prato")) {
				l.add(item(id, quantos));
				return;
			}
			final List<PovoDoMundo> povos = new ArrayList<>(Povos.todos());
			Collections.shuffle(povos, new Random(p.getRandom().nextLong()));
			povos.stream().limit(quantos).forEach(x -> l.add(item(x.prato().id(), 1)));
		});
		return l;
	}

	/** Dá estas coisas e diz quais são: "3 × Pena do Vento, Buuz". */
	private static void dar(ServerPlayer p, String chave, ItemStack... coisas) {
		final net.minecraft.network.chat.MutableComponent nomes = Component.empty();
		for (ItemStack i : coisas) {
			if (!nomes.getSiblings().isEmpty())
				nomes.append(", ");
			nomes.append(i.getCount() == 1 ? i.getHoverName() : Component.literal(i.getCount() + " × ").append(i.getHoverName()));
		}
		for (ItemStack i : coisas)
			p.getInventory().placeItemBackInInventory(i.copy());
		Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t(chave, nomes), ChatFormatting.GOLD, false, null);
	}

	/** A cena do fim já acabou? Então a conversa se abre, com os presentes. Devolve se não há mais o que esperar. */
	private static boolean reabrir(ServerLevel fim, UUID quem) {
		if (!(fim.getPlayerByUUID(quem) instanceof ServerPlayer p))
			return true;
		if (GerenciadorRinhas.emRinha(p) || GerenciadorRinhas.emCena(p) || corpo != null && !corpo.sentado())
			return false;
		if (pode(p))
			abrir(p, Vez.VOLTOU);
		return true;
	}

	// ---------------------------------------------------------------- o céu, o prato e o presente

	private static void olharOCeu(ServerPlayer p) {
		final VelhoEntity v = corpo;
		final Vec3 pedra = v.outraPedra();
		if (!v.sentado())
			return;
		if (AssentoEntity.em(p.level(), BlockPos.containing(pedra)) instanceof Player outro && outro != p) {
			p.displayClientMessage(Textos.t("velho.pedra_ocupada", outro.getName()).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		p.stopRiding();
		if (AssentoEntity.sentar(p.level(), pedra, v.frente(), p, () -> v.isAlive() && v == corpo))
			p.displayClientMessage(Textos.t("velho.ceu.dica").withStyle(ChatFormatting.GOLD), true);
	}

	private static void prato(ServerPlayer p) {
		final Livro b = livro(p);
		final String quer = quer(p, b, Dia.hoje(p.level()));
		final PovoDoMundo povo = quer == null ? null : Povos.de(quer);
		if (povo == null)
			return;
		final Item prato = item(povo.prato().id(), 1).getItem();
		final int onde = p.getInventory().findSlotMatchingItem(new ItemStack(prato));
		if (onde < 0) {
			p.displayClientMessage(Textos.t("velho.prato.sem", new ItemStack(prato).getHoverName()).withStyle(ChatFormatting.GOLD), true);
			return;
		}
		p.getInventory().removeItem(onde, 1);
		Livro agora = b.comPrato(quer);
		final boolean inteiro = agora.faltam().isEmpty() && !b.manto();
		if (inteiro)
			agora = agora.comManto();
		p.setAttached(LIVRO, agora);
		p.level().playSound(null, corpo.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.9f, 0.9f);
		p.level().playSound(null, corpo.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2f, 0.7f + 0.1f * agora.pratos().size());
		corpo.atender(p);
		corpo.dizer(Textos.t("velho.prato.obrigado", Textos.t("povo." + quer)));
		if (inteiro)
			dar(p, "velho.premio.manto", item("manto_pendurado", 1), item("pena_mestra", 1));
		abrir(p, Vez.MUDOU);
	}

	private static void presente(ServerPlayer p, int qual) {
		final Livro b = livro(p);
		final List<ItemStack> l = presentes(p, b);
		final String estatua = l.isEmpty() ? "" : estatua(p);
		if (qual < 0 || qual >= l.size() + (estatua.isEmpty() ? 0 : 1))
			return;
		p.setAttached(LIVRO, b.escolheu());
		if (qual < l.size()) {
			dar(p, "velho.premio.escolhido", l.get(qual));
		} else {
			br.galetocraft.trabalho.obra.Livro.ganharEstatua(p, estatua);
			Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("velho.premio.estatua", Plantas.nome(Plantas.estatua(estatua))), ChatFormatting.GOLD, false, null);
		}
		abrir(p, Vez.MUDOU);
	}

	// ---------------------------------------------------------------- para as provas

	public static @Nullable VelhoEntity testeCorpo() {
		return corpo == null || corpo.isRemoved() ? null : corpo;
	}

	public static @Nullable BlockPos testeLugar(ServerLevel mundo) {
		return mundo.getServer().overworld().getAttached(LUGAR);
	}

	public static void testeLivro(ServerPlayer p, Livro b) {
		p.setAttached(LIVRO, b);
	}

	public static Pedido testePedido(ServerPlayer p) {
		return N.hoje(semente(p), Dia.hoje(p.level()));
	}

	/** Ninguém nunca falou com ele, e ele ainda não escolheu onde ficar. */
	public static void testeEsquecer(ServerPlayer p) {
		if (corpo != null)
			corpo.discard();
		corpo = null;
		luta = cena = null;
		VOLTA_A_TELA.clear();
		p.level().getServer().overworld().removeAttached(LUGAR);
		p.removeAttached(LIVRO);
	}
}
