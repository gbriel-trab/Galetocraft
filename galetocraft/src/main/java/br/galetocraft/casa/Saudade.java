package br.galetocraft.casa;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.spawn.FilaDeCantos;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A saudade do dono: quanto mais tempo ele passou longe do poleiro, maior a festa na volta. Um dia: um morador corre até ele e
 * canta. Três: três pulam em volta. Uma semana: o poleiro inteiro abre as asas e canta junto. Dura uns segundos, é só alegria:
 * não há prêmio, e ninguém fica triste por ele ter sumido ({@link UltimaVez} conta o tempo).
 */
public final class Saudade implements Folia {
	/** A partir de tantos dias longe, vêm tantos. */
	record Festa(int dias, int vem) {}

	/** Os números de galetocraft_dados/saudade.json. */
	record Numeros(List<Festa> festas, int perto, int horasDeVerdade, int horasDoJogo) {}

	static final Numeros N = ler();

	static final AttachmentType<UltimaVez> TIPO = AttachmentRegistry.create(GaletocraftMod.id("saudade"), b -> b.persistent(UltimaVez.CODEC).copyOnDeath());

	/** Quem acabou de entrar no jogo ainda está abrindo os olhos: a festa espera ele ver o terreiro. */
	private static final int ABRE_OS_OLHOS = 60;
	/** Quanto se espera por quem vem correndo, e quanto dura a festa depois disso, em ticks. */
	private static final int CORRIDA = 110, UM = 100, RODA = 116, TODOS = 140;
	/** Espaço entre o dono e o galeto, e quanto cada um guarda do outro (vezes a soma das larguras). */
	private static final double UM_PASSO = 1.0, ENTRE_DOIS = 0.72;
	/** O dono andou mais que isto: eles vão atrás. Passou desta velocidade (blocos em meio segundo), está só de passagem. */
	private static final double ANDOU = 2.5, DE_PASSAGEM = 4;
	/** Um pulo de quem dança em volta: ticks no ar, de quanto em quanto tempo, quanto anda na roda e até onde alcança. */
	private static final int NO_AR = 11, ENTRE_PULOS = 18;
	/** Daqui para cima do chão da festa ele está no poleiro, e desce a esta distância do meio dele. */
	private static final double NO_ALTO = 0.7, EM_VOLTA = 2, PERTO_DO_LUGAR = 0.3;
	private static final double GIRO_DO_PULO = Math.toRadians(42), PULO_MAX = 3;

	private final PoleiroMemoria casa;
	private final List<Convidado> festa = new ArrayList<>();
	private int vieram;
	private boolean chegaram;
	private long desde;
	/** Onde estava o dono quando os lugares foram escolhidos, e na última olhada. */
	private Vec3 onde = Vec3.ZERO, antes = Vec3.ZERO;
	private int sentido = 1;
	/** O dono chegou e a festa só não começa porque os moradores estão ocupados com outra coisa. */
	private boolean espera;

	private static final class Convidado {
		final GaloEntity corpo;
		Vec3 lugar;
		/** No meio de um pulo: de onde saiu, onde cai e quando saiu (−1 = no chão). */
		Vec3 saida = Vec3.ZERO, cai = Vec3.ZERO;
		long pulou = -1;

		Convidado(GaloEntity corpo) {
			this.corpo = corpo;
			this.lugar = corpo.position();
		}
	}

	Saudade(PoleiroMemoria casa) {
		this.casa = casa;
	}

	/** Só carregar a classe já registra o {@link #TIPO}: sem isto antes de o mundo abrir, o que estava salvo se perde. */
	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Saudade do dono: {}", TIPO);
	}

	private static Numeros ler() {
		try (InputStream in = Saudade.class.getResourceAsStream("/galetocraft_dados/saudade.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final List<Festa> festas = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("festas")) {
				final var vem = e.getAsJsonObject().getAsJsonPrimitive("vem");
				festas.add(new Festa(e.getAsJsonObject().get("dias").getAsInt(), vem.isNumber() ? vem.getAsInt() : Integer.MAX_VALUE));
			}
			festas.sort(Comparator.comparingInt(Festa::dias));
			return new Numeros(List.copyOf(festas), o.get("perto").getAsInt(), o.get("horas_de_verdade").getAsInt(), o.get("horas_do_jogo").getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo saudade.json", e);
		}
	}

	/** Quantos vêm receber quem passou tantos dias longe (0 = ninguém; o máximo do número = todos). */
	static int quantos(int dias) {
		return N.festas().stream().filter(f -> dias >= f.dias()).mapToInt(Festa::vem).reduce(0, (a, b) -> b);
	}

	// ---------------------------------------------------------------- quanto tempo faz

	/** O dono, se está vivo e a esta distância do poleiro. */
	private @Nullable ServerPlayer dono(ServerLevel mundo, double ate) {
		final UUID id = casa.dono();
		return id != null && mundo.getPlayerByUUID(id) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator()
				&& p.position().closerThan(casa.vida.centro(), ate) ? p : null;
	}

	/** O poleiro chama duas vezes por segundo, com ou sem moradores: se o dono está por perto, anota. */
	void anotar(ServerLevel mundo) {
		final ServerPlayer dono = dono(mundo, PoleiroRegras.N.aparecem());
		if (dono == null)
			return;
		final long hora = mundo.getDayTime(), vividos = mundo.getGameTime(), deVerdade = System.currentTimeMillis();
		final UltimaVez era = dono.getAttached(TIPO);
		UltimaVez eh = era == null ? new UltimaVez(hora, vividos, deVerdade, 0) : era.agora(hora, vividos, deVerdade, ZoneId.systemDefault());
		// sem morador nenhum, ninguém sentiu falta: quem vier morar depois não faz festa por isso
		if (Moradores.de(dono).isEmpty())
			eh = eh.comDevidos(0);
		dono.setAttached(TIPO, eh);
	}

	// ---------------------------------------------------------------- a festa

	@Override
	public void tick(ServerLevel mundo, PoleiroVida terreiro, long agora) {
		if (!festa.isEmpty())
			continuar(mundo, terreiro, agora);
		else if (agora % 10 == 0) {
			espera = false;
			comecar(mundo, terreiro, agora);
		}
	}

	@Override
	public void interromper() {
		festa.clear();
		espera = false;
	}

	/** Há festa à espera de quem está dançando? O disco toca muito tempo, e o dono já está ali: a dança dá a vez. */
	boolean espera() {
		return espera;
	}

	/** A maior distância entre um convidado parado e o lugar dele, em blocos. */
	double foraDoLugar() {
		return festa.stream().filter(c -> c.pulou < 0).mapToDouble(c -> c.lugar.subtract(c.corpo.position()).horizontalDistance()).max().orElse(0);
	}

	List<String> atrasados() {
		return festa.stream().filter(c -> c.pulou < 0 && c.lugar.subtract(c.corpo.position()).horizontalDistance() > 0.1)
				.map(c -> "%s em %s, para %s, %s".formatted(c.corpo.especie(), c.corpo.position(), c.lugar, c.corpo.getNavigation().isDone() ? "sem caminho" : "no caminho")).toList();
	}

	/** Há uma festa acontecendo neste poleiro? */
	boolean acontece() {
		return !festa.isEmpty();
	}

	private void comecar(ServerLevel mundo, PoleiroVida terreiro, long agora) {
		final ServerPlayer dono = dono(mundo, N.perto());
		if (dono == null)
			return;
		final double correu = dono.position().distanceTo(antes);
		antes = dono.position();
		final UltimaVez vez = dono.getAttached(TIPO);
		final int querem = vez == null ? 0 : quantos(vez.devidos());
		if (querem == 0 || dono.tickCount < ABRE_OS_OLHOS || correu > DE_PASSAGEM || dono.isSleeping() || GerenciadorRinhas.emRinha(dono) || GerenciadorRinhas.emCena(dono)
				|| FilaDeCantos.temFila(dono) || !doTerreiro(mundo, terreiro, dono))
			return;
		// dois poleiros lado a lado: uma festa por volta, a do primeiro
		if (terreiro.vizinhos(mundo).stream().anyMatch(v -> v != terreiro && casa.dono().equals(v.dono()) && v.saudade().acontece()))
			return;
		final List<GaloEntity> aToa = new ArrayList<>(terreiro.aToa());
		// alguém está ocupado (uma dança, o do alto ainda na vara): a festa espera por ele
		if (aToa.isEmpty() || aToa.size() < Math.min(querem, terreiro.corpos().size())) {
			espera = true;
			return;
		}
		aToa.sort(Comparator.comparingDouble(g -> g.distanceToSqr(dono)));
		for (GaloEntity g : aToa.subList(0, Math.min(querem, aToa.size())))
			if (terreiro.emprestar(g))
				festa.add(new Convidado(g));
		vieram = querem;
		chegaram = false;
		desde = agora;
		lugares(mundo, terreiro, dono);
	}

	private boolean roda() {
		return vieram > 1 && vieram != Integer.MAX_VALUE;
	}

	private void continuar(ServerLevel mundo, PoleiroVida terreiro, long agora) {
		festa.removeIf(c -> !terreiro.emprestado(c.corpo));
		final ServerPlayer dono = dono(mundo, PoleiroRegras.N.raio() + 6);
		if (dono == null || festa.isEmpty() || GerenciadorRinhas.emRinha(dono)) {
			acabar(terreiro);
			return;
		}
		final boolean noAr = festa.stream().anyMatch(c -> c.pulou >= 0);
		if (!noAr && pes(dono).subtract(onde).horizontalDistance() > ANDOU && agora % 5 == 0)
			lugares(mundo, terreiro, dono);
		boolean todos = true;
		for (Convidado c : festa)
			todos &= mover(mundo, c, terreiro, dono, agora);
		if (!chegaram) {
			if (!todos && agora - desde < CORRIDA)
				return;
			for (Convidado c : festa)
				if (c.pulou < 0 && c.lugar.subtract(c.corpo.position()).horizontalDistance() >= PERTO_DO_LUGAR)
					PoleiroVida.comPenas(mundo, c.corpo, c.lugar); // não achou caminho a tempo: vem de uma vez, para não perder a festa
			chegaram = true;
			desde = agora;
			// só agora a festa aconteceu: interrompida na corrida, ela continua devida
			dono.setAttached(TIPO, dono.getAttached(TIPO).comDevidos(0));
			if (vieram == Integer.MAX_VALUE)
				dono.displayClientMessage(Textos.t("saudade.festa"), true);
		}
		final int t = (int) (agora - desde);
		if (roda())
			pularEmVolta(mundo, terreiro, dono, t, agora);
		else if (vieram == 1)
			receber(mundo, t, agora);
		else
			todosJuntos(mundo, t);
		if (t >= (roda() ? RODA : vieram == 1 ? UM : TODOS) && festa.stream().allMatch(c -> c.pulou < 0))
			acabar(terreiro);
	}

	private void acabar(PoleiroVida terreiro) {
		festa.forEach(c -> terreiro.devolver(c.corpo));
		festa.clear();
	}

	/** Um só: um pulinho, o canto, e se sacode de contente. */
	private void receber(ServerLevel mundo, int t, long agora) {
		final Convidado c = festa.getFirst();
		if (t == 1 || t == 54)
			pular(mundo, c, c.corpo.position(), agora);
		if (t == 14)
			cantar(mundo, c.corpo);
		if (t == 68)
			c.corpo.tocar("sacudir");
	}

	/** Três: pulam em volta do dono, todos para o mesmo lado, e cada um canta uma vez. */
	private void pularEmVolta(ServerLevel mundo, PoleiroVida terreiro, ServerPlayer dono, int t, long agora) {
		if (t % ENTRE_PULOS == 4 && t < RODA - 26) {
			onde = pes(dono);
			List<Vec3> vao = girar(mundo, terreiro, dono, sentido);
			if (vao == null) {
				sentido = -sentido; // cerca, parede, fim do terreiro: volta pelo outro lado
				vao = girar(mundo, terreiro, dono, sentido);
			}
			for (int i = 0; i < festa.size(); i++)
				pular(mundo, festa.get(i), vao == null ? festa.get(i).corpo.position() : vao.get(i), agora);
		}
		for (int i = 0; i < festa.size(); i++) {
			if (t == 8 + 30 * i)
				cantar(mundo, festa.get(i).corpo);
			if (t == RODA - 24 + 2 * i)
				festa.get(i).corpo.tocar("sacudir");
		}
	}

	/** O lugar seguinte de cada um na roda. Null se alguém não tem para onde ir: aí ninguém anda, para não se encontrarem. */
	private @Nullable List<Vec3> girar(ServerLevel mundo, PoleiroVida terreiro, ServerPlayer dono, int lado) {
		final double raio = raioDaRoda(dono);
		final List<Vec3> vao = new ArrayList<>();
		for (Convidado c : festa) {
			final Vec3 d = c.corpo.position().subtract(pes(dono));
			final double g = Math.atan2(d.z, d.x) + lado * GIRO_DO_PULO;
			final Vec3 p = serve(mundo, terreiro, dono, pes(dono).add(Math.cos(g) * raio, 0, Math.sin(g) * raio), c.corpo);
			if (p == null || p.distanceTo(c.corpo.position()) > PULO_MAX || vao.stream().anyMatch(v -> perto(v, p, festa.get(vao.indexOf(v)).corpo, c.corpo)))
				return null;
			vao.add(p);
		}
		return vao;
	}

	/** O poleiro inteiro: uma onda de asas abertas, o canto junto, e as asas de novo. Poucos ticks entre um e outro, para dez vozes não estourarem. */
	private void todosJuntos(ServerLevel mundo, int t) {
		for (int i = 0; i < festa.size(); i++) {
			final GaloEntity c = festa.get(i).corpo;
			if (t == 2 + 2 * i || t == 88) {
				c.tocar(GaloEntity.EXIBIR);
				PoleiroVida.penas(mundo, c, 2);
			}
			if (t == 40 + 3 * i)
				cantar(mundo, c);
			if (t == 116 + i)
				c.tocar("sacudir");
		}
	}

	/** O canto de sempre, mais baixo quanto mais gente canta. */
	private void cantar(ServerLevel mundo, GaloEntity c) {
		c.tocar(c.clipes().tem(GaloEntity.CANTO) ? GaloEntity.CANTO : GaloEntity.CANTAR);
		Vozes.tocar(Vozes.Som.ALEGRIA, mundo, c, c.especie(), (float) Math.max(0.45, 1 / Math.sqrt(festa.size())));
	}

	// ---------------------------------------------------------------- quem se mexe

	/** Um passo deste convidado. Devolve se ele já está no lugar dele. */
	private boolean mover(ServerLevel mundo, Convidado c, PoleiroVida terreiro, ServerPlayer dono, long agora) {
		final GaloEntity g = c.corpo;
		g.getLookControl().setLookAt(dono, 30, 40);
		if (c.pulou >= 0) {
			final double f = Math.min(1, (agora - c.pulou) / (double) NO_AR);
			final Vec3 p = c.saida.lerp(c.cai, f);
			g.setPos(p.x, p.y + Math.sin(Math.PI * f) * 0.55, p.z);
			g.setDeltaMovement(Vec3.ZERO);
			g.resetFallDistance();
			g.needsSync = true;
			PoleiroVida.virar(g, PoleiroVida.giroPara(g.position(), dono.position()));
			if (f >= 1) {
				c.pulou = -1;
				g.playSound(SoundEvents.CHICKEN_STEP, 0.4f, 0.8f);
			}
			return c.cai == c.lugar; // quem só desceu do poleiro ainda tem de vir
		}
		final double falta = c.lugar.subtract(g.position()).horizontalDistance();
		if (falta < PERTO_DO_LUGAR) {
			g.getNavigation().stop();
			// o último meio passo: quem para um pouco antes do lugar acaba encostado no vizinho
			if (falta > 0.02)
				g.move(MoverType.SELF, c.lugar.subtract(g.position()).multiply(1, 0, 1).scale(Math.min(1, 0.07 / falta)));
			PoleiroVida.virar(g, PoleiroVida.giroPara(g.position(), dono.position()));
			return true;
		}
		if (g.getY() - c.lugar.y > NO_ALTO && descer(mundo, c, terreiro, dono, agora))
			return false;
		if (falta < 2) { // o caminho do jogo acaba um pouco antes: o fim ele anda reto
			g.getNavigation().stop();
			g.getMoveControl().setWantedPosition(c.lugar.x, c.lugar.y, c.lugar.z, g.modPasseio());
		} else if (g.getNavigation().isDone() && (agora - desde) % 5 == 0)
			g.getNavigation().moveTo(g.getNavigation().createPath(c.lugar.x, c.lugar.y, c.lugar.z, 0), GaloEntity.MOD_PERSEGUIR);
		return false;
	}

	/** Do alto do poleiro não há caminho a pé: ele desce de um pulo, para o lado de onde vai, se há chão livre ali. */
	private boolean descer(ServerLevel mundo, Convidado c, PoleiroVida terreiro, ServerPlayer dono, long agora) {
		final Vec3 meio = terreiro.centro(), rumo = c.lugar.subtract(meio);
		if (c.corpo.position().subtract(meio).horizontalDistance() > EM_VOLTA)
			return false;
		for (int i = 0; i < 8; i++) {
			final double giro = Math.atan2(rumo.z, rumo.x) + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 4;
			final Vec3 cai = serve(mundo, terreiro, dono, new Vec3(meio.x + Math.cos(giro) * EM_VOLTA, c.lugar.y, meio.z + Math.sin(giro) * EM_VOLTA), c.corpo);
			if (cai != null && festa.stream().allMatch(o -> o == c || !perto(cai, o.pulou >= 0 ? o.cai : o.corpo.position(), c.corpo, o.corpo))) {
				saltar(mundo, c, cai, agora);
				return true;
			}
		}
		return false;
	}

	private static void pular(ServerLevel mundo, Convidado c, Vec3 para, long agora) {
		c.lugar = para;
		saltar(mundo, c, para, agora);
	}

	private static void saltar(ServerLevel mundo, Convidado c, Vec3 para, long agora) {
		c.saida = c.corpo.position();
		c.cai = para;
		c.pulou = agora;
		c.corpo.getNavigation().stop();
		mundo.playSound(null, c.saida.x, c.saida.y, c.saida.z, SoundEvents.PARROT_FLY, SoundSource.NEUTRAL, 0.25f, Vozes.tom(c.corpo.especie()));
	}

	// ---------------------------------------------------------------- o lugar de cada um

	/** Onde ele pisa: montado, são os pés de quem o leva. */
	private static Vec3 pes(ServerPlayer dono) {
		return dono.getRootVehicle().position();
	}

	/** Metade da largura do dono, ou do que ele monta. */
	private static double largo(ServerPlayer dono) {
		return Math.max(dono.getBbWidth(), dono.getVehicle() == null ? 0 : dono.getVehicle().getBbWidth()) / 2;
	}

	private double raioDaRoda(ServerPlayer dono) {
		return largo(dono) + festa.stream().mapToDouble(c -> passo(c.corpo)).max().orElse(UM_PASSO);
	}

	/** Do dono ao meio do galeto: um passo e metade dele. O alto fica um pouco mais para trás, senão o dono só lhe vê a barriga. */
	private static double passo(GaloEntity g) {
		return UM_PASSO + g.getBbWidth() / 2 + Mth.clamp((g.getBbHeight() - 1.4) * 0.7, 0, 1.3);
	}

	/** Dá a cada um um lugar a um passo do dono: a roda dos três ou, para os outros, o mais perto possível, começando por onde ele olha. */
	private void lugares(ServerLevel mundo, PoleiroVida terreiro, ServerPlayer dono) {
		onde = pes(dono);
		final double frente = Math.toRadians(dono.getYRot() + 90);
		final List<Convidado> prontos = new ArrayList<>();
		// os pequenos na frente, os grandes atrás deles
		final List<Convidado> fila = festa.stream().sorted(Comparator.comparingDouble(c -> c.corpo.getBbWidth())).toList();
		for (int i = 0; i < fila.size(); i++) {
			final Convidado c = fila.get(i);
			Vec3 vai = null;
			if (roda()) {
				final double r = raioDaRoda(dono), g = frente + i * Math.PI * 2 / fila.size();
				vai = serve(mundo, terreiro, dono, onde.add(Math.cos(g) * r, 0, Math.sin(g) * r), c.corpo);
			}
			if (vai == null)
				vai = procurar(mundo, terreiro, dono, frente, c.corpo, prontos);
			c.lugar = vai == null ? c.corpo.position() : vai; // sem lugar: faz festa dali mesmo
			prontos.add(c);
		}
	}

	private @Nullable Vec3 procurar(ServerLevel mundo, PoleiroVida terreiro, ServerPlayer dono, double frente, GaloEntity g, List<Convidado> prontos) {
		record Tentativa(double raio, double giro) {
			double custo() {
				return raio + Math.abs(giro) * 1.1; // atrás das costas só quando na frente está cheio
			}
		}
		final List<Tentativa> l = new ArrayList<>();
		final double de = largo(dono) + passo(g);
		for (double r = de; r < de + 6; r += 0.5)
			for (int graus = -180; graus < 180; graus += 15)
				l.add(new Tentativa(r, Math.toRadians(graus)));
		l.sort(Comparator.comparingDouble(Tentativa::custo));
		for (Tentativa t : l) {
			final Vec3 p = serve(mundo, terreiro, dono, onde.add(Math.cos(frente + t.giro) * t.raio, 0, Math.sin(frente + t.giro) * t.raio), g);
			if (p != null && prontos.stream().noneMatch(o -> perto(o.lugar, p, o.corpo, g)))
				return p;
		}
		return null;
	}

	private static boolean perto(Vec3 a, Vec3 b, GaloEntity um, GaloEntity outro) {
		return a.subtract(b).horizontalDistance() < (um.getBbWidth() + outro.getBbWidth()) * ENTRE_DOIS;
	}

	/** O chão neste ponto, se ele cabe ali, sem sair do terreiro e do mesmo lado da cerca que o dono. */
	private static @Nullable Vec3 serve(ServerLevel mundo, PoleiroVida terreiro, ServerPlayer dono, Vec3 p, GaloEntity g) {
		if (p.subtract(terreiro.centro()).horizontalDistance() > PoleiroRegras.N.raio())
			return null;
		final Vec3 chao = PoleiroVida.chao(mundo, new Vec3(p.x, Mth.floor(p.y + 0.01), p.z), g.getBbWidth(), g.getBbHeight());
		return chao != null && mesmoLado(mundo, dono.getEyePosition(), chao.add(0, 0.6, 0)) ? chao : null;
	}

	/** Do lado de cá de paredes e muros: dos olhos dele se vê o poleiro. */
	private static boolean doTerreiro(ServerLevel mundo, PoleiroVida terreiro, ServerPlayer dono) {
		final BlockHitResult visto = olhar(mundo, dono.getEyePosition(), terreiro.centro().add(0, 0.9, 0));
		return visto.getType() == HitResult.Type.MISS || mundo.getBlockState(visto.getBlockPos()).getBlock() instanceof PoleiroBlock;
	}

	private static boolean mesmoLado(ServerLevel mundo, Vec3 a, Vec3 b) {
		return olhar(mundo, a, b).getType() == HitResult.Type.MISS;
	}

	private static BlockHitResult olhar(ServerLevel mundo, Vec3 a, Vec3 b) {
		return mundo.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
	}
}
