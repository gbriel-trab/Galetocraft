package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import br.galetocraft.rinha.XpBando;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.DadosDaVila;
import br.galetocraft.vila.Estrada;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O galo que não dorme ({@link InsoneRegras}): um trovão acordou o Frankocó, e ele esqueceu como se dorme. Por algumas noites anda de vila em
 * vila, cantando fora de hora, e não foge de ninguém. O que cada Rinha tira dele não volta, seja ela de quem for. Cansado de vez, ele boceja,
 * vai para o largo e dorme um dia inteiro; quem ajudou, nem que tenha sido uma vez, ganha uma rede e tem o nome escrito na placa da vila.
 *
 * <p>Longe das pessoas ele é só uma conta: a linha reta de uma vila à outra, andada no tempo certo. Perto delas ele tem corpo, e aí quem
 * manda é o corpo, que desvia do que está no caminho.
 */
public final class Insone extends DeTodos {
	public static final String TIPO = "insone";
	static final Insone ELE = new Insone();
	private static final InsoneRegras N = InsoneRegras.N;

	/** Em que horas ele chega: quando a noite cai, antes de alguém ir para a cama. */
	private static final int ANOITECE = 12000, ATE = 13500, AMANHECE = 23300;
	/** A primeira vez neste mundo: quantos dias depois de alguém conhecer uma vila e ter um time. */
	private static final int PRIMEIRA = 5;
	static final long NUNCA = Long.MIN_VALUE;
	/** Entre as vilas conhecidas mais perto de alguém, quantas entram no sorteio. */
	private static final int VILAS = 3;
	/** Em blocos por segundo, e em quantos ticks ele quer estar na outra vila. */
	static final double DEVAGAR = 1.2, DEPRESSA = 2.8, COM_SONO = 1.8;
	private static final int UM_DIA_DE_ESTRADA = 11000;
	/** A que distância ele repara em alguém, esquece de quem esperou, e ainda vai para o largo dormir. */
	private static final double ESQUECE = 32, PERTO_DO_LARGO = 200;
	/** Em ticks: o bocejo de quem enfim ficou com sono, e o tempo entre um e outro a caminho da cama. */
	private static final int BOCEJO = 50, BOCEJA = 160, PROCURA_CAMA = 4;
	/** Quantos dias ele leva dormindo, a contar daquele em que deitou. */
	private static final int DORME = 2;

	/** Quem lutou com ele: com que galetos, no nível mais alto em que foi, e quanto o cansou, em galetos de Vigor. */
	record Ajuda(String nome, int nivel, List<UUID> lutaram, double tirou) {
		static final Codec<Ajuda> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Ajuda::nome), Codec.INT.fieldOf("nivel").forGetter(Ajuda::nivel),
				UUIDUtil.CODEC.listOf().fieldOf("lutaram").forGetter(Ajuda::lutaram), Codec.DOUBLE.optionalFieldOf("tirou", 0.0).forGetter(Ajuda::tirou)).apply(i, Ajuda::new));
	}

	/** Uma vila por onde ele passa. */
	record Parada(BlockPos praca, String estilo, String tamanho) {
		static final Codec<Parada> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("praca").forGetter(Parada::praca), Codec.STRING.fieldOf("estilo").forGetter(Parada::estilo),
				Codec.STRING.fieldOf("tamanho").forGetter(Parada::tamanho)).apply(i, Parada::new));

		static Parada de(Vila v) {
			return new Parada(v.praca(), v.estilo(), v.tamanho());
		}

		Vila vila(ServerLevel mundo) {
			return new Vila(praca, estilo, tamanho, DadosDaVila.nome(estilo, tamanho, praca, mundo.getSeed()));
		}
	}

	/** A estrada dele: em linha reta, de um lugar ao outro, entre estes dois ticks do jogo. */
	record Viagem(BlockPos de, BlockPos ate, long sai, long chega) {
		static final Codec<Viagem> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("de").forGetter(Viagem::de), BlockPos.CODEC.fieldOf("ate").forGetter(Viagem::ate),
				Codec.LONG.fieldOf("sai").forGetter(Viagem::sai), Codec.LONG.fieldOf("chega").forGetter(Viagem::chega)).apply(i, Viagem::new));

		/** A começar agora, a esta velocidade em blocos por segundo. */
		static Viagem nova(BlockPos de, BlockPos ate, long agora, double pressa) {
			return new Viagem(de, ate, agora, agora + Math.round(longe(de, ate) / pressa * 20));
		}

		/** Quantos blocos por segundo ele anda para vencer esta distância antes de anoitecer. */
		static double pressa(double longe) {
			return Math.clamp(longe / UM_DIA_DE_ESTRADA * 20, DEVAGAR, DEPRESSA);
		}

		Vec3 aqui(long agora) {
			final double quanto = chega <= sai ? 1 : Math.clamp((agora - sai) / (double) (chega - sai), 0, 1);
			return Vec3.atBottomCenterOf(de).lerp(Vec3.atBottomCenterOf(ate), quanto);
		}

		/** Ele está aqui, adiantado ou atrasado: o resto do caminho, sem correr mais do que pode. */
		Viagem daqui(BlockPos onde, long agora) {
			return new Viagem(onde, ate, agora, Math.max(chega, agora + Math.round(longe(onde, ate) / DEPRESSA * 20)));
		}

		static double longe(BlockPos a, BlockPos b) {
			return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
		}
	}

	/**
	 * A vez dele que corre agora.
	 *
	 * @param chegou  o dia da primeira noite
	 * @param paradas as vilas por onde já passou; a última é a de hoje
	 * @param onde    onde ele está, quando não está a caminho
	 * @param lugar   o chão que ele achou na saída da vila de hoje; vazio enquanto não se procurou
	 * @param tirado  o que já cansou, em galetos de Vigor
	 * @param dormiu  o dia em que pegou no sono ({@link #NUNCA} = ainda não)
	 */
	record Vez(long chegou, List<Parada> paradas, BlockPos onde, Optional<BlockPos> lugar, float giro, Optional<Viagem> viagem, double tirado, Map<UUID, Ajuda> ajudaram, long dormiu) {
		static final Codec<Vez> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("chegou").forGetter(Vez::chegou), Parada.CODEC.listOf().fieldOf("paradas").forGetter(Vez::paradas),
				BlockPos.CODEC.fieldOf("onde").forGetter(Vez::onde), BlockPos.CODEC.optionalFieldOf("lugar").forGetter(Vez::lugar), Codec.FLOAT.optionalFieldOf("giro", 0f).forGetter(Vez::giro),
				Viagem.CODEC.optionalFieldOf("viagem").forGetter(Vez::viagem), Codec.DOUBLE.optionalFieldOf("tirado", 0.0).forGetter(Vez::tirado),
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Ajuda.CODEC).optionalFieldOf("ajudaram", Map.of()).forGetter(Vez::ajudaram),
				Codec.LONG.optionalFieldOf("dormiu", NUNCA).forGetter(Vez::dormiu)).apply(i, Vez::new));

		Parada parada() {
			return paradas.getLast();
		}

		boolean comSono() {
			return dormiu != NUNCA;
		}

		boolean dorme() {
			return comSono() && viagem.isEmpty();
		}

		/** Parou aqui. */
		Vez em(BlockPos aqui, float giro) {
			return new Vez(chegou, paradas, aqui, lugar, giro, Optional.empty(), tirado, ajudaram, dormiu);
		}

		Vez indo(Viagem v) {
			return new Vez(chegou, paradas, onde, lugar, giro, Optional.of(v), tirado, ajudaram, dormiu);
		}

		Vez achou(BlockPos chao, float giro) {
			return new Vez(chegou, paradas, onde, Optional.of(chao), giro, viagem, tirado, ajudaram, dormiu);
		}

		/** Mais uma noite: nesta vila, onde ainda não se sabe que chão serve. */
		Vez para(Parada outra) {
			final List<Parada> p = new ArrayList<>(paradas);
			p.add(outra);
			return new Vez(chegou, List.copyOf(p), onde, Optional.empty(), giro, viagem, tirado, ajudaram, dormiu);
		}

		Vez com(UUID quem, Ajuda ajuda) {
			final Map<UUID, Ajuda> a = new HashMap<>(ajudaram);
			a.put(quem, ajuda);
			return new Vez(chegou, paradas, onde, lugar, giro, viagem, tirado, Map.copyOf(a), dormiu);
		}

		Vez cansado(double galetos) {
			return new Vez(chegou, paradas, onde, lugar, giro, viagem, Math.max(0, tirado + galetos), ajudaram, dormiu);
		}

		Vez comSono(long hoje) {
			return new Vez(chegou, paradas, onde, lugar, giro, viagem, tirado, ajudaram, hoje);
		}
	}

	/** @param ultimo o dia em que ele chegou da última vez ({@link #NUNCA} = ainda não veio) */
	record Livro(long ultimo, Optional<Vez> vez) {
		static final Codec<Livro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("ultimo", NUNCA).forGetter(Livro::ultimo),
				Vez.CODEC.optionalFieldOf("vez").forGetter(Livro::vez)).apply(i, Livro::new));
		static final Livro NOVO = new Livro(NUNCA, Optional.empty());
	}

	/** No mundo de cima. */
	private static final AttachmentType<Livro> LIVRO = AttachmentRegistry.create(GaletocraftMod.id("insone"), b -> b.persistent(Livro.CODEC));

	/** O cansaço que falta: é o mesmo para o mundo todo, e o que se tira dele não volta. */
	private final class Cansaco implements Chefe.Poco {
		@Override
		public double resta() {
			return Math.max(0, inteiro() - vez().map(Vez::tirado).orElse(0.0));
		}

		@Override
		public double inteiro() {
			return N.inteiro((int) vez().map(v -> v.ajudaram().values().stream().filter(a -> a.tirou() > 0).count()).orElse(0L).longValue());
		}

		@Override
		public void tirar(double galetos) {
			if (galetos > 0)
				vez().ifPresent(v -> gravar(v.cansado(galetos)));
		}
	}

	private final Cansaco barra = new Cansaco();
	private final Presenca corpo = new Presenca();
	private final Passada passada = new Passada();
	private final VaiEmbora saindo = new VaiEmbora();

	// só com o mundo aberto
	private @Nullable ServerLevel mundo;
	private @Nullable NaSaida procura;
	/** O tick em que ele canta de novo, e até quando fica parado (cantando, ou no meio de um bocejo). */
	private long cantaEm, paradoAte;
	/** Quantas vezes ele ainda procura a cama no largo antes de deitar onde está. */
	private int procuraCama;
	/** Quanto ainda espera por quem chegou perto, em ticks. */
	private int paciencia;
	/** A última vila em que todos já souberam que ele está. */
	private @Nullable BlockPos avisou;

	private Insone() {}

	public static void registrar() {
		ChefesNoMundo.registrar(TIPO, ELE);
		ServerTickEvents.END_SERVER_TICK.register(ELE::tick);
		ServerLifecycleEvents.SERVER_STARTED.register(s -> ELE.mundo = s.overworld());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> ELE.fechou());
		Lugares.fonte((p, saida) -> ELE.vez().ifPresent(v -> saida.accept(new Lugares.Lugar(TIPO, Level.OVERWORLD, ELE.noMapa(v),
				Textos.t(v.comSono() ? "insone.lugar.dorme" : "insone.lugar", DadosGaletocraft.get().especie(N.especie()).nome())))));
	}

	private Livro livro() {
		return mundo == null ? Livro.NOVO : mundo.getAttachedOrElse(LIVRO, Livro.NOVO);
	}

	private Optional<Vez> vez() {
		return livro().vez();
	}

	private void gravar(Livro l) {
		if (mundo != null)
			mundo.setAttached(LIVRO, l);
	}

	private void gravar(Vez v) {
		gravar(new Livro(livro().ultimo(), Optional.of(v)));
	}

	/** A praça da vila em que ele está, ou para onde vai. */
	static Optional<BlockPos> praca(ServerLevel mundo) {
		return mundo.getServer().overworld().getAttachedOrElse(LIVRO, Livro.NOVO).vez().map(v -> v.parada().praca());
	}

	// ---------------------------------------------------------------- quem é ele

	private String quem() {
		return TIPO + ":" + N.especie();
	}

	@Override
	public Component nome(String quem) {
		return Textos.t("insone.nome", DadosGaletocraft.get().especie(N.especie()).nome());
	}

	@Override
	public String trofeu(String quem) {
		return InsoneRegras.TROFEU;
	}

	@Override
	public String premio(String quem) {
		return InsoneRegras.REDE;
	}

	@Override
	public String textos() {
		return TIPO;
	}

	@Override
	protected Desafio.Tipo tipo() {
		return Desafio.Tipo.INSONE;
	}

	@Override
	protected float tamanho() {
		return 1;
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
	protected Component vila(ServerLevel m) {
		return vez().map(v -> v.parada().vila(m).nome()).orElse(Component.empty());
	}

	@Override
	protected int falta(ServerLevel m) {
		return vez().map(v -> (int) Math.max(1, N.noites() - (Dia.hoje(m) - v.chegou()))).orElse(1);
	}

	// ---------------------------------------------------------------- quando ele vem, por onde vai e quando acaba

	private void tick(MinecraftServer s) {
		final ServerLevel m = mundo = s.overworld();
		saindo.tick();
		if (procura != null)
			procurar(m);
		final GaloEntity g = corpo.corpo();
		if (g != null)
			vez().ifPresent(v -> mover(m, v, g));
		acertar(m, corpo.corpo());
		if (s.getTickCount() % 20 != 0)
			return;
		final Livro l = livro();
		final long hoje = Dia.hoje(m);
		if (l.vez().isEmpty()) {
			final long hora = Math.floorMod(m.getDayTime(), 24000L);
			if (s.getTickCount() % 100 == 0 && hora >= ANOITECE && hora < ATE && Calendario.livre(m) && (l.ultimo() == NUNCA || hoje - l.ultimo() >= N.cadaDias()))
				chamar(m, l, hoje);
			return;
		}
		final Vez v = l.vez().get();
		final long passou = hoje - v.chegou();
		if (v.comSono()) {
			if (procuraCama > 0)
				procurarCama(m, v);
			if (hoje - v.dormiu() >= DORME)
				acordou(m, v);
		} else if (naRoda().isEmpty() && passou >= N.noites())
			sozinho(m, v);
		else if (naRoda().isEmpty() && v.viagem().isEmpty() && passou >= v.paradas().size())
			seguir(m, v);
		vez().ifPresent(x -> olhar(m, x));
	}

	/** Um trovão, e ele acorda perto de uma vila que alguém conhece. */
	private void chamar(ServerLevel m, Livro l, long hoje) {
		final Optional<BlockPos> dele = Mutirao.praca(m); // onde há um teimoso deitado já tem quem dê trabalho
		final List<BlockPos> perto = pracasPertoDeAlguem(m, N.longe()).stream().filter(b -> !dele.equals(Optional.of(b))).limit(VILAS).toList();
		if (perto.isEmpty())
			return;
		if (l.ultimo() == NUNCA) { // a primeira vez não vem de supetão
			gravar(new Livro(hoje - N.cadaDias() + PRIMEIRA, Optional.empty()));
			return;
		}
		final Vila v = Vilas.conhecida(m, perto.get(m.getRandom().nextInt(perto.size())));
		if (v != null)
			acordar(m, v, hoje);
	}

	private void acordar(ServerLevel m, Vila vila, long hoje) {
		procura = null;
		paciencia = N.espera() * 20;
		avisou = vila.praca();
		passada.recomecar();
		gravar(new Livro(hoje, Optional.of(new Vez(hoje, List.of(Parada.de(vila)), vila.praca(), Optional.empty(), 0, Optional.empty(), 0, Map.of(), NUNCA))));
		for (ServerPlayer p : m.getServer().getPlayerList().getPlayers()) {
			if (p.level() == m)
				p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.LIGHTNING_BOLT_THUNDER),
						SoundSource.WEATHER, p.getX(), p.getY() + 12, p.getZ(), 1.5f, 0.8f, p.getRandom().nextLong()));
			Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("insone.chegou", DadosGaletocraft.get().especie(N.especie()).nome(), vila.nome()), ChatFormatting.GOLD, false,
					p.level() == m ? vila.praca() : null);
		}
	}

	/** Amanheceu, e ninguém o cansou: ele vai para a vila mais perto em que ainda não esteve; sem nenhuma, fica por ali. */
	private void seguir(ServerLevel m, Vez v) {
		final BlockPos daqui = v.parada().praca();
		if (!Vilas.saberEmVolta(m, daqui))
			return;
		final List<BlockPos> menos = new ArrayList<>(v.paradas().stream().map(Parada::praca).toList());
		Mutirao.praca(m).ifPresent(menos::add);
		Vila outra = Vilas.maisPerto(m, daqui, N.entreVilas(), menos);
		if (outra == null && v.paradas().size() > 1) { // já esteve em todas: volta para uma delas
			menos.removeIf(b -> !b.equals(daqui) && v.paradas().stream().anyMatch(p -> p.praca().equals(b)));
			outra = Vilas.maisPerto(m, daqui, N.entreVilas(), menos);
		}
		if (outra == null) {
			gravar(v.para(v.parada()).achou(v.lugar().orElse(v.onde()), v.giro()));
			return;
		}
		partir(m, v, outra);
	}

	private void partir(ServerLevel m, Vez v, Vila outra) {
		final BlockPos aqui = corpo.corpo() == null ? v.onde() : corpo.corpo().blockPosition();
		procura = null;
		passada.recomecar();
		gravar(v.para(Parada.de(outra)).indo(Viagem.nova(aqui, outra.praca(), m.getGameTime(), Viagem.pressa(Viagem.longe(aqui, outra.praca())))));
	}

	/** Passou a última noite e ele não dormiu: acha um canto quieto e se ajeita sozinho. Nada quebra. */
	private void sozinho(ServerLevel m, Vez v) {
		for (ServerPlayer p : m.getServer().getPlayerList().getPlayers())
			GerenciadorRinhas.dizer(p, Textos.t("insone.sozinho", nome(quem())).withStyle(ChatFormatting.GRAY));
		final GaloEntity g = corpo.corpo();
		if (g != null)
			g.bocejar();
		acabou(false);
	}

	/** Dormiu um dia inteiro: levanta-se, canta na hora certa e vai embora. */
	private void acordou(ServerLevel m, Vez v) {
		for (ServerPlayer p : m.getServer().getPlayerList().getPlayers())
			GerenciadorRinhas.dizer(p, Textos.t("insone.acordou", nome(quem()), v.parada().vila(m).nome()).withStyle(ChatFormatting.GRAY));
		acabou(true);
	}

	/** Ele não está mais no mundo; o corpo, se alguém o vê, ainda vai embora andando. */
	private void acabou(boolean cantando) {
		gravar(new Livro(livro().ultimo(), Optional.empty()));
		procura = null;
		procuraCama = 0;
		final GaloEntity g = corpo.largar();
		if (g != null)
			g.guiar(false);
		saindo.comecar(g, cantando);
	}

	// ---------------------------------------------------------------- o corpo, quando há alguém por perto

	/** Uma vez por segundo: a conta de onde ele está, e o corpo dele, se há quem o veja. */
	private void olhar(ServerLevel m, Vez v) {
		final long agora = m.getGameTime();
		if (corpo.corpo() == null && v.viagem().isPresent() && agora >= v.viagem().get().chega()) {
			chegou(m, v, v.viagem().get().ate());
			olhar(m, vez().orElse(v)); // quem já está ali o vê na mesma hora
			return;
		}
		if (!v.comSono() && v.lugar().isEmpty() && procura == null)
			procura = NaSaida.comecar(m, v.parada().praca(), this, v.viagem().isPresent() ? aqui(v, agora) : null);
		if (v.viagem().isEmpty() && !v.comSono() && v.lugar().isEmpty() && corpo.corpo() == null)
			return; // ainda não se sabe em que chão ele está
		final Vec3 aqui = aqui(v, agora);
		final GaloEntity g = corpo.olhar(m, aqui, () -> nascer(m, v, aqui));
		if (g == null)
			return;
		final boolean dorme = v.dorme() && procuraCama == 0;
		if (dorme != g.isDormindo() && agora >= paradoAte)
			g.setDormindo(dorme);
		v.viagem().ifPresent(e -> gravar(vez().orElse(v).indo(e.daqui(g.blockPosition(), agora))));
	}

	private Vec3 aqui(Vez v, long agora) {
		final GaloEntity g = corpo.corpo();
		return g != null ? g.position() : v.viagem().map(e -> e.aqui(agora)).orElseGet(() -> Vec3.atBottomCenterOf(v.onde()));
	}

	private @Nullable GaloEntity nascer(ServerLevel m, Vez v, Vec3 aqui) {
		final BlockPos chao = v.viagem().isEmpty() ? v.onde() : Passada.perto(m, aqui);
		if (chao == null)
			return null; // é água, ou a copa de uma árvore: mais adiante ele aparece
		final float giro = v.viagem().map(e -> (float) Math.toDegrees(Math.atan2(-(e.ate().getX() - aqui.x), e.ate().getZ() - aqui.z))).orElse(v.giro());
		final GaloEntity g = ChefesNoMundo.nascer(m, quem(), N.especie(), Individuo.novo(DadosGaletocraft.get().especie(N.especie()), RandomSource.create(v.chegou()), 50),
				Vec3.atBottomCenterOf(chao), giro, 1, 1);
		if (g != null)
			passada.recomecar();
		return g;
	}

	/** Em cada tick, com o corpo no mundo: anda, espera por quem chega, canta à noite. */
	private void mover(ServerLevel m, Vez v, GaloEntity g) {
		final long agora = m.getGameTime();
		final Viagem e = v.viagem().orElse(null);
		final boolean parado = e == null || !passada.voando() && (agora < paradoAte || !naRoda().isEmpty() || !v.comSono() && espera(m, g));
		if (parado) {
			if (g.guiado()) { // acaba de parar: o lugar dele, por agora, é aqui
				g.getNavigation().stop();
				g.setHomeTo(g.blockPosition(), 1);
				g.guiar(false);
				passada.recomecar();
			}
		} else {
			g.guiar(true);
			final Vec3 alvo = Vec3.atBottomCenterOf(e.ate());
			final double falta = Passada.noPlano(g.position(), alvo);
			if (falta < 1.6 && !passada.voando()) {
				chegou(m, v, g.blockPosition());
				return;
			}
			final double pressa = v.comSono() ? COM_SONO : Math.clamp(falta * 20 / Math.max(1, e.chega() - agora), DEVAGAR, DEPRESSA);
			if (!passada.andar(m, g, alvo, pressa)) { // nenhum chão firme adiante: ele some, e a conta o leva até onde houver
				Passada.fumaca(m, g);
				final Vec3 adiante = g.position().add(alvo.subtract(g.position()).multiply(1, 0, 1).normalize().scale(Math.min(falta, Passada.PULO)));
				gravar(v.indo(e.daqui(BlockPos.containing(adiante), agora)));
				corpo.tirar();
				return;
			}
		}
		if (v.dorme())
			return;
		if (v.comSono()) {
			if (e != null && agora % BOCEJA == 0)
				g.bocejar();
		} else if (naRoda().isEmpty() && noite(m)) {
			if (agora >= cantaEm) {
				if (cantaEm > 0) {
					g.getNavigation().stop();
					paradoAte = agora + g.cantar();
				}
				cantaEm = agora + 20L * m.getRandom().nextIntBetweenInclusive(N.cantaDe(), N.cantaAte());
			}
		}
	}

	private static boolean noite(ServerLevel m) {
		final long hora = Math.floorMod(m.getDayTime(), 24000L);
		return hora >= ANOITECE && hora < AMANHECE;
	}

	/** Alguém chegou perto dele na estrada: ele para e espera um pouco. Quem fica por ali não o segura para sempre. */
	private boolean espera(ServerLevel m, GaloEntity g) {
		double perto = Double.MAX_VALUE;
		for (ServerPlayer p : m.players())
			if (p.isAlive() && !p.isSpectator())
				perto = Math.min(perto, p.distanceTo(g));
		if (perto > ESQUECE)
			paciencia = N.espera() * 20;
		if (perto > N.para() || paciencia <= 0)
			return false;
		paciencia--;
		return true;
	}

	/** O fim de uma estrada: outra vila, ou a cama. */
	private void chegou(ServerLevel m, Vez v, BlockPos onde) {
		final GaloEntity g = corpo.corpo();
		if (g != null) {
			g.getNavigation().stop();
			g.setHomeTo(g.blockPosition(), 1);
			g.guiar(false);
		}
		gravar(v.em(onde, g == null ? v.giro() : g.getYRot()));
		passada.recomecar();
		if (v.comSono()) {
			if (g != null)
				g.setDormindo(true);
			return;
		}
		if (v.parada().praca().equals(avisou))
			return; // era só o resto do caminho, do largo até o chão em que ele cabe
		avisou = v.parada().praca();
		final Component vila = v.parada().vila(m).nome();
		for (ServerPlayer p : m.getServer().getPlayerList().getPlayers())
			Recados.avisar(p, Recados.Assunto.CHEFE, Textos.t("insone.outra", nome(quem()), vila), ChatFormatting.GOLD, false, p.level() == m ? v.parada().praca() : null);
	}

	// ---------------------------------------------------------------- o chão dele na saída da vila

	private void procurar(ServerLevel m) {
		final Vez v = vez().orElse(null);
		if (v == null || v.lugar().isPresent() || v.comSono()) {
			procura = null;
			return;
		}
		if (!procura.passo(m))
			return;
		final NaSaida.Lugar l = procura.achou();
		procura = null;
		final BlockPos largo = v.parada().praca();
		final BlockPos perto = l != null ? l.onde() : Passada.perto(m, Vec3.atBottomCenterOf(largo));
		final BlockPos chao = perto == null ? largo : perto;
		final Vez x = v.achou(chao, l == null ? 0 : l.giro());
		if (corpo.corpo() != null || v.viagem().isPresent()) // já o viram, ou está a caminho: vai até lá andando
			gravar(x.indo(v.viagem().map(e -> new Viagem(e.de(), chao, e.sai(), e.chega())).orElseGet(() -> Viagem.nova(corpo.corpo().blockPosition(), chao, m.getGameTime(), DEVAGAR))));
		else
			gravar(x.em(chao, x.giro()));
	}

	/** Onde o mapa o mostra: onde ele está, ou o terreno em que ainda se procura um chão para ele. */
	private BlockPos noMapa(Vez v) {
		return corpo.corpo() == null && v.viagem().isEmpty() && !v.comSono() && v.lugar().isEmpty() && procura != null ? procura.olhando()
				: BlockPos.containing(aqui(v, mundo == null ? 0 : mundo.getGameTime()));
	}

	// ---------------------------------------------------------------- a luta

	@Override
	public void lancar(ServerPlayer p, GaloEntity g, String quem) {
		if (vez().map(Vez::comSono).orElse(true)) {
			p.displayClientMessage(Textos.t("insone.dorme", nome(quem)).withStyle(ChatFormatting.GOLD), true);
			return;
		}
		paciencia = N.espera() * 20; // ele espera enquanto se escolhe quem vai
		super.lancar(p, g, quem);
	}

	@Override
	protected Chefe.Poco barra() {
		return barra;
	}

	@Override
	protected boolean guarda() {
		return true;
	}

	@Override
	protected double traz(ServerPlayer p, int nivel) {
		return 0;
	}

	@Override
	protected Impede impede(ServerPlayer p) {
		return vez().map(Vez::comSono).orElse(true) ? Impede.COCHILA : Impede.NADA;
	}

	@Override
	protected void entrou(ServerPlayer p, Dentro d, List<UUID> vao) {
		final Vez v = vez().orElse(null);
		if (v == null)
			return;
		final Ajuda antes = v.ajudaram().get(d.quem);
		final List<UUID> lutaram = new ArrayList<>(antes == null ? List.of() : antes.lutaram());
		vao.stream().filter(id -> !lutaram.contains(id)).forEach(lutaram::add);
		gravar(v.com(d.quem, new Ajuda(d.nome, antes == null ? d.nivel : Math.max(d.nivel, antes.nivel()), List.copyOf(lutaram), antes == null ? 0 : antes.tirou())));
		if (antes != null)
			return;
		final Component vila = v.parada().vila(p.level().getServer().overworld()).nome();
		for (ServerPlayer outro : p.level().getServer().getPlayerList().getPlayers())
			if (outro != p)
				GerenciadorRinhas.dizer(outro, Textos.t("insone.comecou", d.nome, nome(quem()), vila).withStyle(ChatFormatting.GOLD));
	}

	@Override
	protected void tirou(Dentro d, double galetos) {
		vez().filter(v -> galetos > 0 && v.ajudaram().containsKey(d.quem)).ifPresent(v -> {
			final Ajuda a = v.ajudaram().get(d.quem);
			final boolean caiu = barra.resta() <= 0;
			gravar(v.com(d.quem, new Ajuda(a.nome(), a.nivel(), a.lutaram(), a.tirou() + galetos)));
			if (caiu) // mais um ajudante aumenta o cansaço, mas não de quem já caiu: o golpe que o derruba vale para todos
				barra.tirar(barra.resta());
		});
	}

	@Override
	protected void desistiu(Dentro d) {} // o que ele já cansou, cansou

	@Override
	protected void perdeu(ServerPlayer p, EventosRinha.Resultado r, boolean ultima) {
		final Vez v = vez().orElse(null);
		if (v == null || v.comSono()) { // caiu junto com ele: a vitória é de todos, e a XP também
			Prendas.receber(p);
			if (r.fim() == EventosRinha.Fim.DERROTA)
				XpBando.ajudou(p, DadosGaletocraft.get().especie(N.especie()), r.nivelAdv(), r.lutaram().stream().map(EquipeTreinador.Guardado::id).toList());
			return;
		}
		if (r.fim() != EventosRinha.Fim.INTERROMPIDA)
			GerenciadorRinhas.dizer(p, Textos.conta("insone.sobrou", Math.max(1, (int) Math.ceil(barra.resta()))).withStyle(ChatFormatting.GOLD));
	}

	@Override
	protected void caiu(ServerPlayer p, EventosRinha.Resultado r) {
		final Vez v = vez().orElse(null);
		if (v == null || v.comSono()) { // outro já o cansou por todos
			Prendas.receber(p);
			return;
		}
		final ServerLevel m = p.level().getServer().overworld();
		final GaloEntity g = corpo.corpo();
		final BlockPos aqui = BlockPos.containing(aqui(v, m.getGameTime()));
		// a vila que agradece: a mais perto, entre a que ele deixou e aquela para onde ia
		final Vila vila = v.paradas().stream().min(Comparator.comparingDouble(x -> Viagem.longe(x.praca(), aqui))).orElseThrow().vila(m);
		final Vez sono = v.em(aqui, g == null ? v.giro() : g.getYRot()).comSono(Dia.hoje(m));
		procura = null;
		passada.recomecar();
		gravar(sono);
		procuraCama = PROCURA_CAMA;
		paradoAte = m.getGameTime() + BOCEJO;
		procurarCama(m, sono);
		if (g != null)
			g.bocejar();
		final String nomes = String.join(", ", v.ajudaram().values().stream().filter(a -> a.tirou() > 0).map(Ajuda::nome).sorted().toList());
		v.ajudaram().forEach((quem, a) -> {
			if (a.tirou() <= 0)
				return;
			// quem ainda está na roda ganha a XP na Rinha dele, que acaba agora
			final boolean pelaRinha = quem.equals(p.getUUID()) || naRoda(quem);
			Prendas.dar(m, quem, new Prendas.Prenda("insone.premio", vila.nome(), InsoneRegras.TROFEU, List.of(InsoneRegras.REDE, "milho_dourado"),
					pelaRinha ? Optional.empty() : Optional.of(new Prendas.Luta(N.especie(), a.nivel(), a.lutaram()))));
			Vilas.agradecer(m, vila, a.nome());
		});
		for (ServerPlayer outro : m.getServer().getPlayerList().getPlayers())
			GerenciadorRinhas.dizer(outro, Textos.t("insone.dormiu", nome(quem()), vila.nome(), nomes).withStyle(ChatFormatting.GOLD));
	}

	/** Enquanto ele boceja: escolhe a cama e vai. O chão do largo pode levar um instante para carregar, e aí ele procura de novo. */
	private void procurarCama(ServerLevel m, Vez v) {
		final BlockPos aqui = BlockPos.containing(aqui(v, m.getGameTime()));
		final BlockPos largo = v.paradas().stream().map(Parada::praca).min(Comparator.comparingDouble(x -> Viagem.longe(x, aqui))).orElseThrow();
		final BlockPos cama = cama(m, largo, aqui);
		procuraCama = cama.equals(aqui) ? procuraCama - 1 : 0;
		if (!cama.equals(aqui))
			gravar(v.indo(Viagem.nova(aqui, cama, Math.max(paradoAte, m.getGameTime()), COM_SONO)));
	}

	/** Um canto do largo, fora da roda em que se luta e longe de quem está ali; se a vila está longe, aqui mesmo. */
	private static BlockPos cama(ServerLevel m, BlockPos praca, BlockPos aqui) {
		if (Viagem.longe(praca, aqui) > PERTO_DO_LARGO)
			return aqui;
		// quem joga com pouca distância de visão pode não ter o largo carregado: são poucos pedaços, uma vez só
		for (int x = praca.getX() - 14 >> 4; x <= praca.getX() + 14 >> 4; x++) // o mais longe que se olha: 12, e um para cada lado
			for (int z = praca.getZ() - 14 >> 4; z <= praca.getZ() + 14 >> 4; z++)
				m.getChunk(x, z);
		BlockPos melhor = aqui;
		double menor = Double.MAX_VALUE;
		for (int longe : new int[] { 11, 12, 10 })
			for (int volta = 0; volta < 24; volta++) {
				final double a = volta * Math.PI / 12;
				final BlockPos b = Estrada.chao(m, praca.getX() + (int) Math.round(Math.sin(a) * longe), praca.getZ() + (int) Math.round(Math.cos(a) * longe));
				final double anda = Viagem.longe(b, aqui);
				if (anda < menor && b.getY() == praca.getY() && deita(m, b)) {
					menor = anda;
					melhor = b;
				}
			}
		if (melhor.equals(aqui)) {
			final BlockPos b = Estrada.chao(m, praca.getX() + 11, praca.getZ());
			GaletocraftMod.LOGGER.info("O galo sem sono não achou onde deitar no largo de {}: o chão ali é {}, firme {}", praca, b.getY(), Estrada.chaoFirme(m, b));
		}
		return melhor;
	}

	/** Dá para deitar aqui sem ficar em cima de nada, nem de ninguém? */
	private static boolean deita(ServerLevel m, BlockPos b) {
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++)
				if (!Estrada.chaoFirme(m, b.offset(x, 0, z)))
					return false;
		final AABB corpo = new AABB(b).inflate(1, 0, 1).expandTowards(0, 1.5, 0);
		return m.noCollision(corpo) && m.getEntitiesOfClass(LivingEntity.class, corpo.inflate(0.5)).isEmpty();
	}

	@Override
	protected void fechou() {
		super.fechou();
		corpo.tirar();
		saindo.esquecer();
		passada.recomecar();
		procura = null;
		mundo = null;
		cantaEm = paradoAte = 0;
		procuraCama = 0;
		avisou = null;
		paciencia = N.espera() * 20;
	}

	// ---------------------------------------------------------------- para as provas

	/** Ele acorda agora nesta vila (e o de antes, se havia, some). */
	public static void testeAcordar(ServerLevel mundo, Vila vila) {
		ELE.fechou();
		ELE.mundo = mundo.getServer().overworld();
		ELE.acordar(ELE.mundo, vila, Dia.hoje(mundo));
	}

	/** Como se ele nunca tivesse vindo a este mundo. */
	public static void testeEsquecer(ServerLevel mundo) {
		ELE.fechou();
		ELE.mundo = mundo.getServer().overworld();
		ELE.mundo.removeAttached(LIVRO);
	}

	/** Parte agora para esta vila, a pé, a tantos blocos por segundo. */
	public static void testePartir(ServerLevel mundo, Vila outra, double pressa) {
		ELE.vez().ifPresent(v -> ELE.partir(mundo, v, outra));
		testePressa(pressa);
	}

	/** O resto da estrada, a tantos blocos por segundo. */
	public static void testePressa(double blocosPorSegundo) {
		ELE.vez().ifPresent(v -> v.viagem().ifPresent(e -> {
			final long agora = ELE.mundo.getGameTime();
			ELE.gravar(v.indo(Viagem.nova(BlockPos.containing(ELE.aqui(v, agora)), e.ate(), agora, blocosPorSegundo)));
		}));
	}

	/** Onde ele está agora; null se não está no mundo. */
	public static @Nullable BlockPos testeAqui(ServerLevel mundo) {
		return ELE.vez().map(v -> BlockPos.containing(ELE.aqui(v, mundo.getGameTime()))).orElse(null);
	}

	/** Onde o mapa o mostra. */
	public static @Nullable BlockPos testeNoMapa() {
		return ELE.vez().map(ELE::noMapa).orElse(null);
	}

	/** O chão que ele achou na saída da vila de hoje; null se ainda não se procurou. */
	public static @Nullable BlockPos testeLugar() {
		return ELE.vez().flatMap(Vez::lugar).orElse(null);
	}

	/** As praças por onde ele passou, a de hoje por último. */
	public static List<BlockPos> testeParadas() {
		return ELE.vez().map(v -> v.paradas().stream().map(Parada::praca).toList()).orElse(List.of());
	}

	/** "" = não está no mundo; "anda", "fica", "vai_dormir" ou "dorme". */
	public static String testeFaz() {
		return ELE.vez().map(v -> v.dorme() && ELE.procuraCama == 0 ? "dorme" : v.comSono() ? "vai_dormir" : v.viagem().isPresent() ? "anda" : "fica").orElse("");
	}

	public static @Nullable GaloEntity testeCorpo() {
		return ELE.corpo.corpo();
	}

	public static Insone testeEle() {
		return ELE;
	}
}
