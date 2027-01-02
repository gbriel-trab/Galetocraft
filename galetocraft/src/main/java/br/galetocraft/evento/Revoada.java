package br.galetocraft.evento;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.QuireraGoal;
import br.galetocraft.chefe.Passada;
import br.galetocraft.chefe.Presenca;
import br.galetocraft.chefe.VooCurto;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evento.RevoadaRegras.Rastro;
import br.galetocraft.evento.RevoadaRegras.Rota;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.mundo.Dia;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.mundo.Rumo;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.registro.ModRegras;
import br.galetocraft.spawn.NiveisDoMato;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Estrada;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A revoada: a cada {@value Calendario#CICLO} dias, doze galetos de uma espécie Caipira cruzam o mundo do nascer ao pôr do sol. Eles andam em
 * fila torta, param para ciscar e beber, esperam o último, fazem roda para ver uma Rinha e cantam juntos ao meio-dia. Cada pessoa pode
 * capturar {@link RevoadaRegras.Numeros#porPessoa} deles; os outros seguem viagem.
 * <p>
 * O servidor guarda só a estrada do dia e quem ainda está nela ({@link Viagem}): a conta de onde eles estão anda sozinha. Quando alguém chega
 * perto, os corpos aparecem ali; quando todos se afastam, somem, e nada se perde.
 */
public final class Revoada {
	/** Os galetos dela, mesmo depois de vencidos numa Rinha: o lugar deles na viagem é outro, mas a conta de cada pessoa é a mesma. */
	private static final String MARCA = "galetocraft_revoada";
	/** Em blocos: a quanto do rastro alguém está perdido; até onde vai o próximo passo; e o raio da roda de quem assiste a uma Rinha. */
	private static final double PERDIDO = 3, PASSO = 1.4, RODA = 9.5;
	/** Em blocos: com a fila parada, quem está mais longe do seu lugar do que o primeiro ainda anda, até chegar a menos do que o segundo. */
	private static final double ATRASADO = 2, NO_LUGAR = 0.6;
	/** Em ticks: sem andar por tanto tempo, vai em fumaça; e quanto dura o canto do meio-dia, do primeiro ao último. */
	private static final int EMPACOU = 70, UM_DEPOIS_DO_OUTRO = 5, ANTES_DE_CANTAR = 60;
	/** Em ticks: parado na beira da água por tanto tempo, ele já não vai achar passagem; quanto bebem; e quanto falta para poderem beber de novo. */
	private static final int NA_BEIRA = 30, BEBEM = 220, SEM_SEDE = 500;
	/** Sobem um degrau sem pular: numa ladeira a fila não se desfaz. */
	private static final double SOBE = 1.1;
	/** Até que hora depois do meio-dia eles ainda cantam, se só então alguém chegou perto. */
	private static final int CANTA_ATE = 800;

	/** Um dos doze: o lugar dele na fila e quem ele é. */
	public record Membro(int vaga, Individuo quem) {
		static final Codec<Membro> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("vaga").forGetter(Membro::vaga),
				Individuo.CODEC.fieldOf("quem").forGetter(Membro::quem)).apply(i, Membro::new));
	}

	/**
	 * A viagem de um dia.
	 *
	 * @param dia    {@link Dia#hoje}
	 * @param restam quem ainda está nela, na ordem da fila
	 * @param pegou  quantos cada pessoa capturou; quem já soube da viagem de hoje está aqui, nem que seja com zero
	 * @param acabou já é de noite, ou não sobrou ninguém
	 */
	public record Viagem(long dia, String especie, Rota rota, List<Membro> restam, Map<UUID, Integer> pegou, boolean cantou, boolean acabou) {
		static final Codec<Viagem> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("dia").forGetter(Viagem::dia), Codec.STRING.fieldOf("especie").forGetter(Viagem::especie),
				Rota.CODEC.fieldOf("rota").forGetter(Viagem::rota), Membro.CODEC.listOf().fieldOf("restam").forGetter(Viagem::restam),
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("pegou", Map.of()).forGetter(Viagem::pegou),
				Codec.BOOL.optionalFieldOf("cantou", false).forGetter(Viagem::cantou), Codec.BOOL.optionalFieldOf("acabou", false).forGetter(Viagem::acabou)).apply(i, Viagem::new));

		Viagem em(Rota outra) {
			return new Viagem(dia, especie, outra, restam, pegou, cantou, acabou);
		}

		Viagem sem(int vaga) {
			return new Viagem(dia, especie, rota, restam.stream().filter(m -> m.vaga() != vaga).toList(), pegou, cantou, acabou);
		}

		Viagem com(UUID pessoa, int quantos) {
			final Map<UUID, Integer> p = new HashMap<>(pegou);
			p.put(pessoa, quantos);
			return new Viagem(dia, especie, rota, restam, Map.copyOf(p), cantou, acabou);
		}

		Viagem cantaram() {
			return new Viagem(dia, especie, rota, restam, pegou, true, acabou);
		}

		Viagem noFim() {
			return new Viagem(dia, especie, rota, restam, pegou, cantou, true);
		}
	}

	/** A última viagem, no mundo de cima: a de hoje, ou a que já acabou. */
	private static final AttachmentType<Viagem> VIAGEM = AttachmentRegistry.create(GaletocraftMod.id("revoada"), b -> b.persistent(Viagem.CODEC));

	/** Um dos doze com corpo no mundo. */
	private static final class Corpo {
		final int vaga;
		final GaloEntity g;
		/** Para que lado da fila ele puxa, de -1 a 1. */
		final double lado;
		/** Onde ele está no rastro; e quando foi que ele avançou de verdade pela última vez. */
		double andado, avancou;
		long avancouEm;
		/** Parado: aonde foi ciscar, e para onde olha de lá (a água, a Rinha). */
		@Nullable Vec3 canto, olha;
		long gestoEm;
		/** Está noutra coisa: na Rinha, preso por uma Pena, comendo quirera, fugindo de um susto. */
		boolean ocupado;
		/** A fila parou, e ele ainda anda até o lugar dele. */
		boolean chegando;
		/** Está no ar, por cima do que atrapalhava (quem puxa voa com a {@link Passada}). */
		@Nullable VooCurto voo;

		Corpo(int vaga, GaloEntity g, double lado, double andado, long agora) {
			this.vaga = vaga;
			this.g = g;
			this.lado = lado;
			this.andado = this.avancou = andado;
			this.avancouEm = agora;
		}
	}

	// só com o mundo aberto; na ordem da fila, o primeiro puxa
	private static final List<Corpo> CORPOS = new ArrayList<>();
	private static final Rastro RASTRO = new Rastro();
	private static final Passada PASSADA = new Passada();
	/** Já é de noite: cada um vai embora quando puder (o que está numa Rinha, depois dela). */
	private static final List<GaloEntity> SAINDO = new ArrayList<>();
	private static boolean parados, esperando;
	/** Até quando dura o canto do meio-dia, e desde quando. */
	private static long cantamAte, cantamDesde;
	/** Até quando bebem na beira de um rio que corta a estrada; e se já é hora de atravessá-lo. */
	private static long bebemAte;
	private static boolean atravessam;

	private Revoada() {}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(Revoada::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			esquecer();
			SAINDO.clear();
		});
		Lugares.fonte((p, saida) -> {
			final Viagem v = hoje(p.level().getServer().overworld());
			if (v != null)
				saida.accept(new Lugares.Lugar(tipoNoMapa(v.especie()), Level.OVERWORLD, BlockPos.containing(aqui(p.level().getServer().overworld(), v)), Textos.t("revoada.lugar", nome(v))));
		});
	}

	/** O desenho da fileira dela no mapa (mapa/lugar_revoada_&lt;espécie&gt;). */
	public static String tipoNoMapa(String especie) {
		return "revoada_" + especie;
	}

	private static void esquecer() {
		CORPOS.clear();
		RASTRO.esquecer();
		PASSADA.recomecar();
		parados = esperando = atravessam = false;
		cantamAte = cantamDesde = bebemAte = 0;
	}

	/** A viagem de agora; null = não há nenhuma na estrada. */
	private static @Nullable Viagem hoje(ServerLevel mundo) {
		final Viagem v = mundo.getAttached(VIAGEM);
		return v == null || v.acabou() ? null : v;
	}

	private static Viagem gravar(ServerLevel mundo, Viagem v) {
		mundo.setAttached(VIAGEM, v);
		return v;
	}

	/** Onde eles estão: quem puxa a fila, se há corpos; se não, a conta. */
	private static Vec3 aqui(ServerLevel mundo, Viagem v) {
		return CORPOS.isEmpty() ? v.rota().aqui(mundo.getGameTime()) : CORPOS.getFirst().g.position();
	}

	private static String nome(Viagem v) {
		return DadosGaletocraft.get().especie(v.especie()).nome();
	}

	// ---------------------------------------------------------------- o dia

	private static void tick(MinecraftServer s) {
		final ServerLevel mundo = s.overworld();
		final boolean segundo = s.getTickCount() % 20 == 0;
		if (segundo)
			SAINDO.removeIf(Revoada::saiu);
		Viagem v = hoje(mundo);
		if (v == null) {
			if (segundo)
				comecar(mundo);
			return;
		}
		if (segundo) {
			if (acabou(mundo, v = conferir(mundo, v))) {
				partir();
				gravar(mundo, v.noFim());
				return;
			}
			avisar(mundo, v);
			aparecer(mundo, v = hoje(mundo));
		}
		if (!CORPOS.isEmpty())
			andar(mundo, v, segundo);
	}

	private static long hora(ServerLevel mundo) {
		return Math.floorMod(mundo.getDayTime(), 24000L);
	}

	/** Hoje é dia dela, amanheceu e há alguém no mundo de cima para vê-la passar. */
	private static void comecar(ServerLevel mundo) {
		final Viagem antes = mundo.getAttached(VIAGEM);
		if (Calendario.hoje(mundo) != Calendario.Evento.REVOADA || hora(mundo) >= RevoadaRegras.ATE || antes != null && antes.dia() == Dia.hoje(mundo)
				|| !mundo.getGameRules().get(GameRules.SPAWN_MOBS) || mundo.getGameRules().get(ModRegras.VISITAS_POR_JOGADOR) == 0)
			return;
		final List<ServerPlayer> pessoas = mundo.players().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
		if (!pessoas.isEmpty())
			comecar(mundo, daVez(mundo, 0), pessoas.get(mundo.getRandom().nextInt(pessoas.size())).position());
	}

	private static void comecar(ServerLevel mundo, Especie especie, Vec3 pessoa) {
		final RandomSource rnd = mundo.getRandom();
		final long agora = mundo.getGameTime(), dura = RevoadaRegras.ANOITECE - hora(mundo);
		final double comprimento = pressa(especie.id()) * RevoadaRegras.N.andando() * dura / 20;
		comecar(mundo, especie, RevoadaRegras.estrada(pessoa, comprimento, agora, agora + dura, rnd, agua(mundo)), BlockPos.containing(pessoa));
	}

	/** @param perto onde está quem vai vê-la passar: o nível deles é em volta do Bando dessa pessoa */
	private static void comecar(ServerLevel mundo, Especie especie, Rota rota, BlockPos perto) {
		final RandomSource rnd = mundo.getRandom();
		final List<Membro> todos = new ArrayList<>();
		for (int i = 0; i < RevoadaRegras.N.quantos(); i++) {
			final Individuo quem = Individuo.novo(especie, rnd, NiveisDoMato.sortear(especie, rnd, mundo, perto));
			quem.sortearPenaDourada(rnd, PenaDourada.N.revoada());
			todos.add(new Membro(i, quem));
		}
		esquecer();
		gravar(mundo, new Viagem(Dia.hoje(mundo), especie.id(), rota, List.copyOf(todos), Map.of(), false, false));
	}

	/** Blocos por segundo de quem puxa a fila. */
	private static double pressa(String especie) {
		return RevoadaRegras.N.pressa(GaloEntity.pernas(especie));
	}

	/** As espécies que viajam: as Caipiras, pela ordem do Galetário. */
	static List<Especie> viajantes() {
		final List<Especie> l = new ArrayList<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (Regras.caipira(e.raridade()))
				l.add(e);
		return l;
	}

	/** Quem passa no dia que está a tantos dias de hoje, se for dia de revoada: a véspera já sabe. */
	public static Especie daVez(ServerLevel mundo, int daqui) {
		final List<Especie> l = viajantes();
		return l.get(Calendario.rodizio(Calendario.vez(mundo, daqui), mundo.getSeed(), "revoada", l.size()));
	}

	/** Mar e rio, pelo bioma: não precisa que o terreno exista. */
	private static RevoadaRegras.Agua agua(ServerLevel mundo) {
		final BiomeSource biomas = mundo.getChunkSource().getGenerator().getBiomeSource();
		final Climate.Sampler clima = mundo.getChunkSource().randomState().sampler();
		final int y = QuartPos.fromBlock(mundo.getMaxY());
		return (x, z) -> {
			final var b = biomas.getNoiseBiome(QuartPos.fromBlock(x), y, QuartPos.fromBlock(z), clima);
			return b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER);
		};
	}

	/** Uma linha, uma vez por pessoa e por viagem: por onde eles passam, contado de onde ela está. */
	private static void avisar(ServerLevel mundo, Viagem v) {
		for (ServerPlayer p : mundo.players()) {
			if (v.pegou().containsKey(p.getUUID()))
				continue;
			v = gravar(mundo, v.com(p.getUUID(), 0));
			final BlockPos perto = v.rota().maisPerto(p.position());
			Recados.avisar(p, Recados.Assunto.AVISO, Textos.t("revoada.hoje", nome(v), Rumo.nome(p.position(), perto), Rumo.longe(p.position(), perto)), ChatFormatting.GOLD, false, perto);
		}
	}

	private static boolean acabou(ServerLevel mundo, Viagem v) {
		return v.restam().isEmpty() || !Calendario.ligado(mundo) || mundo.getGameTime() >= v.rota().chega() || hora(mundo) >= RevoadaRegras.ANOITECE || Dia.hoje(mundo) != v.dia();
	}

	/** O sol se pôs: cada um para o seu mato. */
	private static void partir() {
		PASSADA.recomecar();
		for (Corpo c : CORPOS) {
			pousar(c);
			c.g.guiar(false);
			c.g.correr(false);
			SAINDO.add(c.g);
		}
		CORPOS.clear();
		RASTRO.esquecer();
	}

	private static boolean saiu(GaloEntity g) {
		if (g.isRemoved() || g.papel() != Papel.VIAJANTE)
			return true;
		if (g.emRinha() || g.preso())
			return false;
		g.irEmbora();
		g.setShiftKeyDown(true); // sem pressa: ninguém os espantou
		return true;
	}

	// ---------------------------------------------------------------- a conta de cada pessoa

	public static boolean daRevoada(GaloEntity g) {
		return g.getTags().contains(MARCA);
	}

	/** Este é da revoada, e a pessoa já capturou todos os que podia nesta viagem. */
	public static boolean jaTemOsDela(ServerPlayer p, GaloEntity g) {
		return daRevoada(g) && quantos(p) >= RevoadaRegras.N.porPessoa();
	}

	/** Quantos esta pessoa capturou na última viagem. */
	static int quantos(ServerPlayer p) {
		final Viagem v = p.level().getServer().overworld().getAttached(VIAGEM);
		return v == null ? 0 : v.pegou().getOrDefault(p.getUUID(), 0);
	}

	/** Este galeto acaba de ser capturado: se é da revoada, conta. */
	public static void capturou(ServerPlayer p, GaloEntity g) {
		final ServerLevel mundo = p.level().getServer().overworld();
		final Viagem v = mundo.getAttached(VIAGEM);
		if (v != null && daRevoada(g))
			gravar(mundo, v.com(p.getUUID(), quantos(p) + 1));
	}

	// ---------------------------------------------------------------- os corpos, quando há alguém por perto

	/** Quem foi capturado, vencido ou morto saiu da viagem; quem só ficou num pedaço do mundo que fechou perdeu o corpo, e volta. */
	private static Viagem conferir(ServerLevel mundo, Viagem v) {
		for (Corpo c : List.copyOf(CORPOS)) {
			final Entity.RemovalReason fim = c.g.getRemovalReason();
			if (fim == null && c.g.papel() == Papel.VIAJANTE)
				continue;
			if (c == CORPOS.getFirst() && CORPOS.size() > 1) { // quem vinha atrás dele puxa a fila
				RASTRO.cortar(CORPOS.get(1).andado);
				PASSADA.recomecar();
			}
			CORPOS.remove(c);
			c.g.guiar(false);
			c.g.correr(false);
			if (fim == null || fim.shouldDestroy())
				v = gravar(mundo, v.sem(c.vaga));
		}
		return v;
	}

	private static void aparecer(ServerLevel mundo, Viagem v) {
		final double longe = Presenca.maisPerto(mundo, aqui(mundo, v));
		if (CORPOS.isEmpty()) {
			if (longe <= Presenca.PERTO)
				nascer(mundo, v);
		} else if (longe > Presenca.LONGE && CORPOS.stream().noneMatch(c -> c.g.emRinha() || c.g.preso()))
			tirar(mundo, v);
	}

	/** Todos de uma vez, já em fila na estrada, com o primeiro onde a conta diz. Se ali é água, a viagem segue e eles aparecem mais adiante. */
	private static void nascer(ServerLevel mundo, Viagem v) {
		final long agora = mundo.getGameTime();
		final Vec3 ponto = v.rota().aqui(agora), rumo = v.rota().rumo();
		if (!mundo.isPositionEntityTicking(BlockPos.containing(ponto)) || Passada.perto(mundo, ponto) == null)
			return;
		RASTRO.esquecer();
		PASSADA.recomecar();
		for (double atras = v.restam().size() * RevoadaRegras.N.fila() + 1; atras >= 0; atras--) {
			final Vec3 p = ponto.subtract(rumo.scale(atras));
			final BlockPos b = Passada.perto(mundo, p);
			if (b != null)
				RASTRO.anotar(Vec3.atBottomCenterOf(b));
		}
		final float giro = Estrada.giro(Vec3.ZERO, rumo);
		for (Membro m : v.restam()) {
			final double andado = Math.max(0, RASTRO.andado() - CORPOS.size() * RevoadaRegras.N.fila());
			final double lado = (CORPOS.size() % 2 == 0 ? 1 : -1) * (0.35 + 0.65 * mundo.getRandom().nextDouble());
			final GaloEntity g = GaloEntity.porCopia(mundo, v.especie(), m.quem(), Papel.VIAJANTE, RASTRO.em(andado), giro);
			if (g == null)
				continue;
			g.addTag(MARCA);
			g.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(SOBE);
			g.guiar(true);
			CORPOS.add(new Corpo(m.vaga(), g, CORPOS.isEmpty() ? 0 : lado, andado, agora));
		}
		parados = esperando = false;
	}

	/** Todos se afastaram: os corpos somem, e a conta segue de onde eles estavam. */
	private static void tirar(ServerLevel mundo, Viagem v) {
		gravar(mundo, v.em(v.rota().daqui(CORPOS.getFirst().g.blockPosition(), mundo.getGameTime())));
		CORPOS.forEach(c -> c.g.discard());
		CORPOS.clear();
		RASTRO.esquecer();
	}

	/** Em cada tick, com os corpos no mundo. */
	private static void andar(ServerLevel mundo, Viagem v, boolean segundo) {
		final long agora = mundo.getGameTime();
		for (Corpo c : CORPOS) {
			atender(c, agora);
			if (c.voo != null && !c.voo.voar(mundo)) {
				c.voo = null;
				c.avancouEm = agora;
			}
		}
		final Corpo primeiro = CORPOS.getFirst();
		final boolean ocupados = CORPOS.stream().anyMatch(c -> c.ocupado);
		final double atraso = CORPOS.stream().filter(c -> !c.ocupado).mapToDouble(c -> vezDe(c) - c.andado).max().orElse(0);
		esperando = ocupados || atraso > RevoadaRegras.N.espera()[esperando ? 1 : 0];
		if (!v.cantou() && hora(mundo) >= RevoadaRegras.N.canta() && hora(mundo) < RevoadaRegras.N.canta() + CANTA_ATE && !ocupados && !PASSADA.voando() && CORPOS.stream().allMatch(c -> c.voo == null))
			v = cantarJuntos(mundo, v, agora);
		if (segundo && (esperando || agora < cantamAte))
			v = gravar(mundo, v.em(v.rota().espera(20)));
		final double vantagem = primeiro.g.position().subtract(v.rota().aqui(agora)).multiply(1, 0, 1).dot(v.rota().rumo());
		if (agora % 10 == 0 && !parados && !primeiro.ocupado && !PASSADA.voando() && agora > bebemAte + SEM_SEDE && PASSADA.parado(agora) > NA_BEIRA && !margem(mundo, primeiro.g.blockPosition()).isEmpty()) {
			bebemAte = agora + BEBEM; // um rio no caminho: bebem, e depois atravessam
			atravessam = true;
		}
		final boolean para = !PASSADA.voando() && (esperando || agora < cantamAte || agora < bebemAte || (parados ? vantagem > 0 : vantagem >= RevoadaRegras.N.ciscaACada()));
		if (para != parados) {
			parados = para;
			PASSADA.recomecar();
			for (Corpo c : CORPOS) {
				c.canto = c.olha = null;
				c.chegando = false;
			}
			if (parados)
				espalhar(mundo);
		}
		if (parados) {
			final boolean ficam = agora < cantamAte || CORPOS.stream().anyMatch(c -> c.g.emRinha());
			for (int i = 0; i < CORPOS.size(); i++)
				if (ficam || i == 0 || !chegar(mundo, v, CORPOS.get(i), agora))
					descansar(mundo, CORPOS.get(i), i, agora);
			return;
		}
		if (!primeiro.ocupado && !puxar(mundo, v, primeiro))
			return;
		for (int i = 1; i < CORPOS.size(); i++)
			if (!CORPOS.get(i).ocupado)
				seguir(mundo, v, CORPOS.get(i), agora);
		RASTRO.apagar(CORPOS.stream().mapToDouble(c -> c.andado).min().orElse(0) - 2);
	}

	/** Quem está numa Rinha, preso, comendo ou com medo é dono de si; quando acaba, volta para a fila. */
	private static void atender(Corpo c, long agora) {
		final boolean ocupado = c.g.emRinha() || c.g.preso() || c.g.isAssustado() || QuireraGoal.comendo(c.g);
		if (ocupado == c.ocupado)
			return;
		c.ocupado = ocupado;
		pousar(c);
		if (c == CORPOS.getFirst())
			PASSADA.recomecar();
		c.g.guiar(!ocupado);
		c.g.correr(false);
		c.avancouEm = agora;
	}

	/** Não voa mais: se ainda está no ar, cai. */
	private static void pousar(Corpo c) {
		if (c.voo != null)
			c.voo.largar();
		c.voo = null;
	}

	/** Onde, no rastro, este já devia estar: cada um a um passo do da frente. */
	private static double vezDe(Corpo c) {
		return Math.max(0, RASTRO.andado() - CORPOS.indexOf(c) * RevoadaRegras.N.fila());
	}

	/** Quem vai na frente segue a estrada. Devolve false se não há chão firme adiante: somem todos, e a conta os leva até onde houver. */
	private static boolean puxar(ServerLevel mundo, Viagem v, Corpo c) {
		if (c.voo != null) // ainda não era ele quem puxava quando saiu do chão
			return true;
		c.g.correr(true);
		final Vec3 alvo = Vec3.atBottomCenterOf(v.rota().ate());
		if (RevoadaRegras.noPlano(c.g.position(), alvo) < 2 && !PASSADA.voando())
			return true;
		final boolean salta = atravessam;
		atravessam = false;
		if (!(salta ? PASSADA.saltar(mundo, c.g, alvo) : PASSADA.andar(mundo, c.g, alvo, pressa(v.especie())))) {
			final Vec3 adiante = c.g.position().add(v.rota().rumo().scale(Math.min(RevoadaRegras.noPlano(c.g.position(), alvo), Passada.PULO)));
			CORPOS.forEach(x -> Passada.fumaca(mundo, x.g));
			tirar(mundo, v);
			gravar(mundo, hoje(mundo).em(v.rota().daqui(BlockPos.containing(adiante), mundo.getGameTime())));
			return false;
		}
		if (c.g.onGround() && !PASSADA.voando())
			RASTRO.anotar(c.g.position());
		c.andado = RASTRO.andado();
		return true;
	}

	/** Os outros vão pelo rastro dele, um pouco para cada lado; quem fica para trás aperta o passo. */
	private static void seguir(ServerLevel mundo, Viagem v, Corpo c, long agora) {
		final GaloEntity g = c.g;
		if (c.voo != null)
			return;
		while (c.andado < RASTRO.andado() && RevoadaRegras.noPlano(g.position(), RASTRO.em(c.andado + 0.25)) < RevoadaRegras.noPlano(g.position(), RASTRO.em(c.andado)))
			c.andado += 0.25;
		final double falta = vezDe(c) - c.andado;
		if (c.andado > c.avancou + 0.4 || falta < 0.6) {
			c.avancou = c.andado;
			c.avancouEm = agora;
		}
		final Vec3 pulo = RASTRO.pulo(c.andado, c.andado + PASSO);
		if (pulo != null && falta > 0.6 && RevoadaRegras.noPlano(g.position(), pulo) > PERDIDO)
			passar(mundo, c, pulo, c.andado + 0.25, agora);
		else if (agora - c.avancouEm > EMPACOU || RevoadaRegras.noPlano(g.position(), RASTRO.em(c.andado)) > PERDIDO * 3)
			passar(mundo, c, RASTRO.em(c.andado + Math.min(falta, 2)), c.andado + Math.min(falta, 2), agora);
		if (c.voo != null)
			return;
		if (falta < 0.3) {
			g.getNavigation().stop();
			return;
		}
		g.correr(true);
		final double la = Math.min(c.andado + PASSO, vezDe(c) + 0.6);
		final Vec3 rumo = RASTRO.rumo(la), lado = new Vec3(-rumo.z, 0, rumo.x).scale(g.horizontalCollision ? 0 : c.lado * RevoadaRegras.N.torta()[0]);
		final Vec3 alvo = RASTRO.em(la).add(lado);
		g.getMoveControl().setWantedPosition(alvo.x, alvo.y, alvo.z, g.modPara(pressa(v.especie()) * Math.clamp(0.8 + falta * 0.3, 0.8, 1.7)));
	}

	/** A fila parou, ou perdeu alguém no meio: quem está longe do seu lugar ainda vem. Devolve false se este já está nele. */
	private static boolean chegar(ServerLevel mundo, Viagem v, Corpo c, long agora) {
		if (c.voo != null)
			return true;
		if (c.ocupado || c.olha != null)
			return false;
		if (vezDe(c) - c.andado > (c.chegando ? NO_LUGAR : ATRASADO)) {
			if (!c.chegando) {
				c.chegando = true;
				c.canto = null;
				c.avancou = c.andado;
				c.avancouEm = agora;
				c.g.getNavigation().stop();
			}
			seguir(mundo, v, c, agora);
			return true;
		}
		if (c.chegando) {
			c.chegando = false;
			c.g.correr(false);
			c.canto = aoLado(mundo, c.g.position());
		}
		return false;
	}

	/** Até este ponto do rastro pelo ar, batendo asa; se há um galho ou um paredão no caminho, em fumaça. */
	private static void passar(ServerLevel mundo, Corpo c, Vec3 onde, double andado, long agora) {
		c.voo = VooCurto.levantar(mundo, c.g, onde);
		if (c.voo == null) {
			Passada.fumaca(mundo, c.g);
			c.g.getNavigation().stop();
			c.g.teleportTo(onde.x, onde.y, onde.z);
			Passada.fumaca(mundo, c.g);
		}
		c.andado = c.avancou = Math.max(andado, c.andado);
		c.avancouEm = agora;
	}

	// ---------------------------------------------------------------- parados

	/** Acabam de parar: se há uma Rinha com um deles, os outros fazem roda; se há água ao lado, alguns bebem; o resto se espalha e cisca. */
	private static void espalhar(ServerLevel mundo) {
		final Corpo luta = CORPOS.stream().filter(c -> c.g.emRinha()).findFirst().orElse(null);
		final RandomSource rnd = mundo.getRandom();
		final List<BlockPos> margem = luta == null ? margem(mundo, CORPOS.getFirst().g.blockPosition()) : List.of();
		if (luta == null)
			Rasgado.daRevoada(mundo, CORPOS.stream().map(c -> c.g.position()).toList());
		int bebem = 0;
		for (int i = 0; i < CORPOS.size(); i++) {
			final Corpo c = CORPOS.get(i);
			if (c.ocupado || c.voo != null)
				continue;
			c.g.correr(false);
			c.g.getNavigation().stop(); // senão quem puxa ainda iria até o fim do trecho que já traçou
			c.gestoEm = mundo.getGameTime() + 10 + rnd.nextInt(60);
			if (luta != null) {
				final Vec3 meio = luta.g.position(), de = c.g.position().subtract(meio).multiply(1, 0, 1);
				final double volta = (de.lengthSqr() < 1 ? 0 : Math.atan2(de.z, de.x)) + (rnd.nextDouble() - 0.5) * 0.5;
				final BlockPos chao = Passada.perto(mundo, meio.add(Math.cos(volta) * RODA, 0, Math.sin(volta) * RODA));
				c.olha = meio;
				c.canto = chao == null ? c.g.position() : Vec3.atBottomCenterOf(chao);
			} else if (bebem < Math.min(margem.size(), RevoadaRegras.N.bebem())) {
				final BlockPos b = margem.get(bebem++);
				c.canto = Vec3.atBottomCenterOf(b);
				c.olha = agua(mundo, b);
			} else
				c.canto = aoLado(mundo, c.g.position());
			if (c.canto.distanceTo(c.g.position()) > 2)
				c.g.getNavigation().moveTo(c.canto.x, c.canto.y, c.canto.z, c.g.modPara(luta != null ? 2 : 1));
		}
	}

	/** Um ponto ali do lado, para ninguém ciscar em fila. */
	private static Vec3 aoLado(ServerLevel mundo, Vec3 daqui) {
		final double t = RevoadaRegras.N.torta()[1];
		return daqui.add((mundo.getRandom().nextDouble() * 2 - 1) * t, 0, (mundo.getRandom().nextDouble() * 2 - 1) * t);
	}

	/** Chão firme colado na água, a poucos blocos dali, um ponto longe do outro. */
	private static List<BlockPos> margem(ServerLevel mundo, BlockPos meio) {
		final List<BlockPos> l = new ArrayList<>();
		final int r = RevoadaRegras.N.bebeA();
		for (BlockPos p : BlockPos.betweenClosed(meio.offset(-r, 0, -r), meio.offset(r, 0, r))) {
			final BlockPos b = Estrada.chao(mundo, p.getX(), p.getZ());
			if (Math.abs(b.getY() - meio.getY()) <= 2 && Passada.firme(mundo, b) && agua(mundo, b) != null && l.stream().allMatch(o -> o.distSqr(b) >= 2.5))
				l.add(b);
		}
		l.sort(Comparator.comparingDouble(b -> b.distSqr(meio)));
		return l;
	}

	/** A água ao lado deste chão; null = não há. */
	private static @Nullable Vec3 agua(ServerLevel mundo, BlockPos b) {
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (mundo.getFluidState(b.below().relative(d)).is(FluidTags.WATER))
				return Vec3.atCenterOf(b.below().relative(d));
		return null;
	}

	private static void descansar(ServerLevel mundo, Corpo c, int i, long agora) {
		final GaloEntity g = c.g;
		if (c.ocupado || c.voo != null)
			return;
		if (agora < cantamAte) {
			g.getNavigation().stop();
			if (agora == cantamDesde + (long) i * UM_DEPOIS_DO_OUTRO)
				g.cantar();
			return;
		}
		if (c.canto != null && g.getNavigation().isDone()) {
			final double falta = RevoadaRegras.noPlano(g.position(), c.canto);
			if (falta > 0.5 && falta <= 2 && agora - c.avancouEm < 3L * EMPACOU) {
				g.getMoveControl().setWantedPosition(c.canto.x, c.canto.y, c.canto.z, g.modPara(0.7));
				return;
			}
			c.canto = null;
			g.getNavigation().stop();
		}
		if (c.canto != null)
			return;
		c.avancouEm = agora;
		if (c.olha != null)
			g.getLookControl().setLookAt(c.olha);
		if (agora >= c.gestoEm) {
			final RandomSource rnd = mundo.getRandom();
			final int sorte = rnd.nextInt(10);
			final String gesto = c.olha != null && !esperando ? "ciscar" : sorte < 6 ? "ciscar" : sorte < 9 ? "olhar" : "sacudir";
			g.tocar(gesto);
			c.gestoEm = agora + g.clipes().ticks(gesto) + 20 + rnd.nextInt(80);
		}
	}

	/** Meio-dia: todos param e cantam, um depois do outro. */
	private static Viagem cantarJuntos(ServerLevel mundo, Viagem v, long agora) {
		cantamDesde = agora + ANTES_DE_CANTAR;
		cantamAte = cantamDesde + (long) CORPOS.size() * UM_DEPOIS_DO_OUTRO + 60;
		return gravar(mundo, v.cantaram());
	}

	// ---------------------------------------------------------------- para o teste automático

	/** Começa agora uma viagem desta espécie, entre estes dois pontos, que dura tantos ticks. */
	public static void testeComecar(ServerLevel mundo, String especie, BlockPos de, BlockPos ate, int dura) {
		testeEsquecer(mundo);
		final long agora = mundo.getGameTime();
		comecar(mundo, DadosGaletocraft.get().especie(especie), new Rota(de, ate, agora, agora + dura), de);
	}

	/** A viagem que passa perto desta pessoa, como a de manhã, já chegando ao ponto da estrada mais perto dela. */
	public static void testeComecarPerto(ServerPlayer p, String especie) {
		final ServerLevel mundo = p.level();
		testeEsquecer(mundo);
		comecar(mundo, DadosGaletocraft.get().especie(especie), p.position());
		final Viagem v = mundo.getAttached(VIAGEM);
		final double parte = RevoadaRegras.noPlano(Vec3.atBottomCenterOf(v.rota().de()), Vec3.atBottomCenterOf(v.rota().maisPerto(p.position()))) / v.rota().comprimento();
		gravar(mundo, v.em(v.rota().espera(-(long) (parte * (v.rota().chega() - v.rota().sai())))));
	}

	/** Os corpos no mundo, na ordem da fila. */
	public static List<GaloEntity> testeCorpos() {
		return CORPOS.stream().map(c -> c.g).toList();
	}

	/** Onde este da fila está e onde devia estar, para entender um salto. */
	public static String testeDiz(int i) {
		final Corpo c = CORPOS.get(i);
		return String.format(java.util.Locale.ROOT, "%d em %.1f %.1f %.1f, andou %.1f de %.1f, no rastro %.1f blocos, parado há %d%s%s", i, c.g.getX(), c.g.getY(), c.g.getZ(), c.andado, vezDe(c),
				RevoadaRegras.noPlano(c.g.position(), RASTRO.em(c.andado)), c.g.level().getGameTime() - c.avancouEm, (c.ocupado ? ", ocupado" : "") + (c.g.isVoando() ? ", no ar" : ""), parados ? ", todos parados" : "");
	}

	public static @Nullable Viagem testeViagem(ServerLevel mundo) {
		return mundo.getAttached(VIAGEM);
	}

	public static Vec3 testeOnde(ServerLevel mundo) {
		return aqui(mundo, mundo.getAttached(VIAGEM));
	}

	public static boolean testeParados() {
		return parados;
	}

	public static boolean testeEsperando() {
		return esperando;
	}

	public static int testeQuantos(ServerPlayer p) {
		return quantos(p);
	}

	public static void testeEsquecer(ServerLevel mundo) {
		CORPOS.forEach(c -> c.g.discard());
		esquecer();
		mundo.removeAttached(VIAGEM);
	}
}
