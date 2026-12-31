package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.Dia;
import br.galetocraft.rinha.Chefe;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O Mutirão ({@link MutiraoRegras}): de tempos em tempos um galeto teimoso deita na saída de uma vila que alguém conhece e não sai. O sino
 * toca, uma linha na conversa chama todos, e cada pessoa tenta uma vez por dia, sozinha ou com as outras. Vencido, ele se levanta e vai
 * embora; quem ajudou, nem que tenha caído, ganha o prêmio inteiro e tem o nome escrito na placa da vila.
 */
public final class Mutirao extends DeTodos {
	public static final String TIPO = "mutirao";
	static final Mutirao ELE = new Mutirao();
	private static final MutiraoRegras N = MutiraoRegras.N;

	/** Em que horas ele chega, e a que distância repara em quem vem. */
	private static final int DE_MANHA = 500, ATE = 11000;
	private static final double REPARA = 16, FOI_EMBORA = 48;
	/** A primeira vez neste mundo: quantos dias depois de alguém conhecer uma vila e ter um time. */
	private static final int PRIMEIRA = 2;
	private static final long NUNCA = Long.MIN_VALUE;
	/** Entre as vilas conhecidas mais perto de alguém, quantas entram no sorteio. */
	private static final int VILAS = 3;
	/** Em ticks: um bocejo de vez em quando. */
	private static final int BOCEJA = 260;

	/** Quem já tentou contra este teimoso, com que galetos e em que nível: é a XP que ele ganha se os outros vencerem. */
	record Ajuda(String nome, int nivel, List<UUID> lutaram) {
		static final Codec<Ajuda> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Ajuda::nome), Codec.INT.fieldOf("nivel").forGetter(Ajuda::nivel),
				UUIDUtil.CODEC.listOf().fieldOf("lutaram").forGetter(Ajuda::lutaram)).apply(i, Ajuda::new));
	}

	/**
	 * O teimoso que está no mundo agora.
	 *
	 * @param onde     onde ele deitou; vazio até alguém chegar lá e o terreno existir
	 * @param dia      o dia de {@code tentaram}
	 * @param tentaram quem já entrou na roda hoje
	 */
	record Vez(String especie, BlockPos praca, Optional<BlockPos> onde, float giro, long chegou, long dia, List<UUID> tentaram, Map<UUID, Ajuda> ajudaram) {
		static final Codec<Vez> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Vez::especie), BlockPos.CODEC.fieldOf("praca").forGetter(Vez::praca),
				BlockPos.CODEC.optionalFieldOf("onde").forGetter(Vez::onde), Codec.FLOAT.optionalFieldOf("giro", 0f).forGetter(Vez::giro), Codec.LONG.fieldOf("chegou").forGetter(Vez::chegou),
				Codec.LONG.fieldOf("dia").forGetter(Vez::dia), UUIDUtil.CODEC.listOf().optionalFieldOf("tentaram", List.of()).forGetter(Vez::tentaram),
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Ajuda.CODEC).optionalFieldOf("ajudaram", Map.of()).forGetter(Vez::ajudaram)).apply(i, Vez::new));

		Vez em(BlockPos onde, float giro) {
			return new Vez(especie, praca, Optional.of(onde), giro, chegou, dia, tentaram, ajudaram);
		}

		/** Amanheceu: todos podem tentar de novo. */
		Vez noDia(long hoje) {
			return new Vez(especie, praca, onde, giro, chegou, hoje, List.of(), ajudaram);
		}

		Vez com(UUID quem, Ajuda ajuda) {
			final List<UUID> t = new ArrayList<>(tentaram);
			t.add(quem);
			final Map<UUID, Ajuda> a = new HashMap<>(ajudaram);
			a.put(quem, ajuda);
			return new Vez(especie, praca, onde, giro, chegou, dia, List.copyOf(t), Map.copyOf(a));
		}

	}

	/** @param ultimo o dia em que chegou o último ({@link #NUNCA} = ainda não veio nenhum), e {@code anterior} a espécie dele */
	record Livro(long ultimo, String anterior, Optional<Vez> vez) {
		static final Codec<Livro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("ultimo", NUNCA).forGetter(Livro::ultimo),
				Codec.STRING.optionalFieldOf("anterior", "").forGetter(Livro::anterior), Vez.CODEC.optionalFieldOf("vez").forGetter(Livro::vez)).apply(i, Livro::new));
		static final Livro NOVO = new Livro(NUNCA, "", Optional.empty());
	}

	/** No mundo de cima. */
	private static final AttachmentType<Livro> LIVRO = AttachmentRegistry.create(GaletocraftMod.id("mutirao"), b -> b.persistent(Livro.CODEC));

	// só com o mundo aberto
	private MutiraoRegras.Barra barra = new MutiraoRegras.Barra();
	private final Presenca corpo = new Presenca();
	private final Set<UUID> viu = new HashSet<>();
	private @Nullable NaSaida procura;
	private long cochilaAte;
	/** O vencido, ou o que cansou de ficar deitado. */
	private final VaiEmbora saindo = new VaiEmbora();

	private Mutirao() {}

	public static void registrar() {
		DeTodos.registrar();
		Prendas.registrar();
		ChefesNoMundo.registrar(TIPO, ELE);
		ServerTickEvents.END_SERVER_TICK.register(ELE::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> ELE.fechou());
		Lugares.fonte((p, saida) -> livro(p.level()).vez()
				.ifPresent(v -> saida.accept(new Lugares.Lugar("chefe", Level.OVERWORLD, ELE.noMapa(v), Textos.t("mutirao.lugar", ELE.nome(TIPO + ":" + v.especie()))))));
	}

	/** A praça da vila em que há um teimoso agora. */
	static Optional<BlockPos> praca(ServerLevel mundo) {
		return livro(mundo).vez().map(Vez::praca);
	}

	private static Livro livro(ServerLevel mundo) {
		return mundo.getServer().overworld().getAttachedOrElse(LIVRO, Livro.NOVO);
	}

	private static void gravar(ServerLevel mundo, Livro l) {
		mundo.getServer().overworld().setAttached(LIVRO, l);
	}

	private static void gravar(ServerLevel mundo, Vez v) {
		final Livro l = livro(mundo);
		gravar(mundo, new Livro(l.ultimo(), l.anterior(), Optional.of(v)));
	}

	// ---------------------------------------------------------------- quem é ele

	private static String especie(String quem) {
		return quem.substring(quem.indexOf(':') + 1);
	}

	@Override
	public Component nome(String quem) {
		return Textos.t("mutirao.nome", DadosGaletocraft.get().especie(especie(quem)).nome());
	}

	@Override
	public boolean canta(String quem) {
		return false; // de teimoso, nem canta
	}

	@Override
	public String trofeu(String quem) {
		return "mutirao_" + especie(quem);
	}

	@Override
	public String premio(String quem) {
		return "";
	}

	@Override
	public String textos() {
		return TIPO;
	}

	@Override
	protected Desafio.Tipo tipo() {
		return Desafio.Tipo.MUTIRAO;
	}

	@Override
	protected float tamanho() {
		return N.tamanho();
	}

	@Override
	protected int teimosia() {
		return N.teimosia();
	}

	@Override
	protected int torcida() {
		return N.torcida();
	}

	@Override
	protected int pessoas() {
		return N.pessoas();
	}

	@Override
	protected List<Integer> daRoda() {
		return N.daRoda();
	}

	@Override
	protected int entreRodas() {
		return N.entreRodas();
	}

	@Override
	protected Component vila(ServerLevel mundo) {
		return livro(mundo).vez().map(v -> nomeDaVila(mundo, v)).orElse(Component.empty());
	}

	private static Component nomeDaVila(ServerLevel mundo, Vez v) {
		final Vila vila = Vilas.conhecida(mundo.getServer().overworld(), v.praca());
		return vila == null ? Component.empty() : vila.nome();
	}

	@Override
	protected int falta(ServerLevel mundo) {
		return livro(mundo).vez().map(v -> (int) Math.max(1, N.fica() - (Dia.hoje(mundo) - v.chegou()))).orElse(1);
	}

	// ---------------------------------------------------------------- quando ele vem e quando vai

	private void tick(MinecraftServer s) {
		final ServerLevel mundo = s.overworld();
		saindo.tick();
		if (procura != null)
			procurar(mundo);
		acertar(mundo, corpo.corpo());
		if (s.getTickCount() % 20 != 0)
			return;
		final Livro l = livro(mundo);
		final long hoje = Dia.hoje(mundo);
		if (l.vez().isEmpty()) {
			final long hora = Math.floorMod(mundo.getDayTime(), 24000L);
			if (s.getTickCount() % 100 == 0 && hora >= DE_MANHA && hora < ATE && Calendario.livre(mundo) && (l.ultimo() == NUNCA || hoje - l.ultimo() >= N.cadaDias()))
				chamar(mundo, l, hoje);
			return;
		}
		Vez v = l.vez().get();
		if (v.dia() != hoje && naRoda().isEmpty())
			gravar(mundo, v = v.noDia(hoje));
		if (hoje - v.chegou() >= N.fica() && naRoda().isEmpty())
			cansou(mundo, v);
		else
			olhar(mundo, v);
	}

	/** Um teimoso escolhe uma vila: uma das conhecidas mais perto de alguém que já tenha um time. */
	private void chamar(ServerLevel mundo, Livro l, long hoje) {
		final Optional<BlockPos> dele = Insone.praca(mundo); // onde já está o que não dorme, ninguém deita
		final List<BlockPos> perto = pracasPertoDeAlguem(mundo, N.longe()).stream().filter(b -> !dele.equals(Optional.of(b))).limit(VILAS).toList();
		if (perto.isEmpty())
			return;
		if (l.ultimo() == NUNCA) { // a primeira vez não vem de supetão
			gravar(mundo, new Livro(hoje - N.cadaDias() + PRIMEIRA, "", Optional.empty()));
			return;
		}
		deitar(mundo, N.sortear(mundo.getRandom(), l.anterior()), perto.get(mundo.getRandom().nextInt(perto.size())), hoje);
	}

	private void deitar(ServerLevel mundo, String especie, BlockPos praca, long hoje) {
		final Vez v = new Vez(especie, praca, Optional.empty(), 0, hoje, hoje, List.of(), Map.of());
		gravar(mundo, new Livro(hoje, especie, Optional.of(v)));
		viu.clear();
		procura = null;
		Vilas.tocarSino(mundo, praca);
		for (ServerPlayer p : mundo.getServer().getPlayerList().getPlayers())
			Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("mutirao.chegou", DadosGaletocraft.get().especie(especie).nome(), nomeDaVila(mundo, v)), ChatFormatting.GOLD, false,
					p.level() == mundo ? praca : null);
	}

	/** Ninguém o venceu em três dias: ele se levanta e vai embora andando. */
	private void cansou(ServerLevel mundo, Vez v) {
		for (ServerPlayer p : mundo.getServer().getPlayerList().getPlayers())
			GerenciadorRinhas.dizer(p, Textos.t("mutirao.cansou", DadosGaletocraft.get().especie(v.especie()).nome(), nomeDaVila(mundo, v)).withStyle(ChatFormatting.GRAY));
		acabou(mundo, false);
	}

	/** Não há mais teimoso nenhum; o corpo, se está no mundo, ainda se levanta e vai embora. */
	private void acabou(ServerLevel mundo, boolean cantando) {
		final Livro l = livro(mundo);
		gravar(mundo, new Livro(l.ultimo(), l.anterior(), Optional.empty()));
		procura = null;
		saindo.comecar(corpo.largar(), cantando);
	}

	// ---------------------------------------------------------------- onde ele deita

	private void olhar(ServerLevel mundo, Vez v) {
		if (v.onde().isEmpty()) {
			if (procura == null)
				procura = NaSaida.comecar(mundo, v.praca(), this, null);
			return;
		}
		final BlockPos onde = v.onde().get();
		final GaloEntity g = corpo.olhar(mundo, Vec3.atBottomCenterOf(onde), () -> nascer(mundo, v, onde));
		if (g == null)
			return;
		final boolean cochila = mundo.getGameTime() < cochilaAte;
		if (cochila != g.isDormindo() || !cochila && !g.isDeitado()) {
			g.setDormindo(cochila);
			if (!cochila)
				g.setDeitado(true);
		}
		if (!cochila && mundo.getRandom().nextInt(BOCEJA / 20) == 0)
			g.bocejar();
		reparar(mundo, g);
	}

	private static @Nullable GaloEntity nascer(ServerLevel mundo, Vez v, BlockPos onde) {
		final RandomSource rnd = mundo.getRandom();
		final GaloEntity g = ChefesNoMundo.nascer(mundo, TIPO + ":" + v.especie(), v.especie(), Individuo.novo(DadosGaletocraft.get().especie(v.especie()), rnd, 50), Vec3.atBottomCenterOf(onde),
				v.giro(), N.tamanho(), 1);
		if (g != null)
			g.setDeitado(true);
		return g;
	}

	/** Quem chega perto lê, uma vez, o que ele faz ali. */
	private void reparar(ServerLevel mundo, GaloEntity g) {
		viu.removeIf(id -> !(mundo.getPlayerByUUID(id) instanceof ServerPlayer p) || p.distanceTo(g) > FOI_EMBORA);
		for (ServerPlayer p : mundo.players())
			if (p.isAlive() && !p.isSpectator() && p.distanceTo(g) < REPARA && !GerenciadorRinhas.emRinha(p) && viu.add(p.getUUID())) {
				g.bocejar();
				p.displayClientMessage(Textos.t("mutirao.repara", nome(g.chefe())).withStyle(ChatFormatting.GOLD), true);
			}
	}

	private void procurar(ServerLevel mundo) {
		final Vez v = livro(mundo).vez().orElse(null);
		if (v == null || v.onde().isPresent()) {
			procura = null;
			return;
		}
		if (!procura.passo(mundo))
			return;
		final NaSaida.Lugar l = procura.achou();
		procura = null;
		if (l == null) {
			GaletocraftMod.LOGGER.info("O teimoso não achou onde deitar perto de {}", v.praca());
			acabou(mundo, false);
			return;
		}
		gravar(mundo, v.em(l.onde(), l.giro()));
		mudouDeLugar();
	}

	/** Onde ele está; enquanto não se sabe, a saída da vila onde se procura primeiro, ou a vila. */
	private BlockPos noMapa(Vez v) {
		return v.onde().orElseGet(() -> procura == null ? v.praca() : procura.olhando());
	}

	// ---------------------------------------------------------------- a luta

	@Override
	protected Chefe.Poco barra() {
		return barra;
	}

	@Override
	protected boolean guarda() {
		return false; // caíram todos: ele descansa e começa inteiro
	}

	@Override
	protected double traz(ServerPlayer p, int nivel) {
		final String especie = livro(p.level()).vez().map(Vez::especie).orElse("");
		final double vigor = N.teimoso(especie) == null ? 0 : N.vigor(N.teimoso(especie), nivel);
		if (naRoda().isEmpty())
			barra = new MutiraoRegras.Barra(); // uma rodada nova: a barra volta cheia
		barra.entra(vigor);
		return vigor;
	}

	@Override
	protected Impede impede(ServerPlayer p) {
		final Vez v = livro(p.level()).vez().orElse(null);
		return v == null || v.tentaram().contains(p.getUUID()) ? Impede.JA_FOI : p.level().getGameTime() < cochilaAte ? Impede.COCHILA : Impede.NADA;
	}

	@Override
	protected void entrou(ServerPlayer p, Dentro d, List<UUID> vao) {
		final ServerLevel mundo = p.level();
		livro(mundo).vez().ifPresent(v -> gravar(mundo, v.com(d.quem, new Ajuda(d.nome, d.nivel, vao))));
		if (naRoda().size() > 1)
			return;
		// o primeiro da rodada: a vila chama os outros
		livro(mundo).vez().ifPresent(v -> {
			Vilas.tocarSino(mundo, v.praca());
			for (ServerPlayer outro : mundo.getServer().getPlayerList().getPlayers())
				if (outro != p)
					GerenciadorRinhas.dizer(outro, Textos.t("mutirao.comecou", d.nome, nomeDaVila(mundo, v)).withStyle(ChatFormatting.GOLD));
		});
	}

	@Override
	protected void desistiu(Dentro d) {
		barra.sai(d.trouxe - d.tirou); // quem vai embora leva o que trouxe: ninguém fica pior por ter tido companhia
	}

	@Override
	protected void perdeu(ServerPlayer p, EventosRinha.Resultado r, boolean ultima) {
		final ServerLevel mundo = p.level().getServer().overworld();
		final Vez v = livro(mundo).vez().orElse(null);
		if (v == null) { // caiu junto com ele: a vitória é de todos, e a XP também
			Prendas.receber(p);
			if (r.fim() == EventosRinha.Fim.DERROTA)
				vencido.ifPresent(e -> br.galetocraft.rinha.XpBando.ajudou(p, DadosGaletocraft.get().especie(e), r.nivelAdv(), r.lutaram().stream().map(EquipeTreinador.Guardado::id).toList()));
			return;
		}
		if (ultima)
			cochilaAte = mundo.getGameTime() + N.cochilo() * 20L;
	}

	/** A espécie do último vencido, para quem caiu no mesmo instante. */
	private Optional<String> vencido = Optional.empty();

	@Override
	protected void caiu(ServerPlayer p, EventosRinha.Resultado r) {
		final ServerLevel mundo = p.level().getServer().overworld();
		final Vez v = livro(mundo).vez().orElse(null);
		if (v == null) { // outro já o derrubou por todos
			Prendas.receber(p);
			return;
		}
		vencido = Optional.of(v.especie());
		final Vila vila = Vilas.conhecida(mundo, v.praca());
		final Component onde = nomeDaVila(mundo, v);
		final String prato = prato(vila == null ? "" : vila.estilo(), p.getRandom());
		final String nomes = String.join(", ", v.ajudaram().values().stream().map(Ajuda::nome).sorted().toList());
		acabou(mundo, true);
		v.ajudaram().forEach((quem, a) -> {
			// quem ainda está na roda ganha a XP na Rinha dele, que acaba agora
			final boolean pelaRinha = quem.equals(p.getUUID()) || naRoda(quem);
			// (e o prêmio também: ele espera a Rinha dele acabar)
			Prendas.dar(mundo, quem, new Prendas.Prenda("mutirao.premio", onde, trofeu(v.especie()), prato.isEmpty() ? List.of("espiga_grande") : List.of(prato, "espiga_grande"),
					pelaRinha ? Optional.empty() : Optional.of(new Prendas.Luta(v.especie(), a.nivel(), a.lutaram()))));
			if (vila != null)
				Vilas.agradecer(mundo, vila, a.nome());
		});
		Vilas.tocarSino(mundo, v.praca());
		for (ServerPlayer outro : mundo.getServer().getPlayerList().getPlayers())
			GerenciadorRinhas.dizer(outro, Textos.t("mutirao.venceram", onde, nomes).withStyle(ChatFormatting.GOLD));
	}

	/** O prato do povo da vila; nas vilas dos estilos de sempre, o de um povo qualquer. */
	private static String prato(String estilo, RandomSource rnd) {
		final PovoDoMundo dali = Povos.de(estilo);
		final List<PovoDoMundo> todos = Povos.todos();
		return dali != null ? dali.prato().id() : todos.isEmpty() ? "" : todos.get(rnd.nextInt(todos.size())).prato().id();
	}

	@Override
	protected void fechou() {
		super.fechou();
		barra = new MutiraoRegras.Barra();
		corpo.tirar();
		viu.clear();
		procura = null;
		saindo.esquecer();
		cochilaAte = 0;
		vencido = Optional.empty();
	}

	// ---------------------------------------------------------------- para as provas

	/** Este teimoso chega agora a esta vila (e o de antes, se havia, some). */
	public static void testeChegar(ServerLevel mundo, String especie, BlockPos praca) {
		ELE.fechou();
		ELE.deitar(mundo, especie, praca, Dia.hoje(mundo));
	}

	/** Como se nenhum tivesse vindo a este mundo. */
	public static void testeEsquecer(ServerLevel mundo) {
		ELE.fechou();
		mundo.getServer().overworld().removeAttached(LIVRO);
	}

	/** Onde ele deitou (null = ainda não deitou, ou não há nenhum). */
	public static @Nullable BlockPos testeOnde(ServerLevel mundo) {
		return livro(mundo).vez().flatMap(Vez::onde).orElse(null);
	}

	/** Onde o mapa o mostra. */
	public static @Nullable BlockPos testeNoMapa(ServerLevel mundo) {
		return livro(mundo).vez().map(ELE::noMapa).orElse(null);
	}

	/** A espécie do que está no mundo ("" = nenhum). */
	public static String testeQuem(ServerLevel mundo) {
		return livro(mundo).vez().map(Vez::especie).orElse("");
	}

	public static @Nullable GaloEntity testeCorpo() {
		return ELE.corpo.corpo();
	}

	public static Mutirao testeEle() {
		return ELE;
	}

	/** O cochilo acaba agora. */
	public static void testeAcordar() {
		ELE.cochilaAte = 0;
	}
}
