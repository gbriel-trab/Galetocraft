package br.galetocraft.mato.vida;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mato.Famosos;
import br.galetocraft.rinha.GolpeSolto;
import br.galetocraft.rinha.ParticulasRinha;
import br.galetocraft.spawn.Lugares;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Briga por território: um galeto canta, o vizinho responde, os dois se encaram e trocam golpes de verdade, com os gestos e os efeitos da
 * Rinha. Quem perde larga umas penas e foge; quem ganha canta, vira o dono do pedaço ({@link Famosos}) e fica cansado por um tempo: é a
 * melhor hora de desafiá-lo.
 *
 * <p>Uma briga por vez em cada lugar, só onde há alguém para ver, e com um bom descanso até a próxima.
 */
public final class BrigaGoal extends Goal {
	/** A que distância um vizinho incomoda. */
	static final double VIZINHO = 26;
	private static final int CHANCE = 700, CHAMA = 52, VEM_MAX = 260, MEDE = 34, GOLPES_MAX = 9, RESPIRA = 24;
	/** Em volta de uma briga, ninguém começa outra; e quando ela acaba, o lugar fica em paz por este tempo (ticks). */
	private static final double LONGE = 72;
	private static final int PAZ = 1200, PAZ_MAIS = 1200;
	/** Quanto tempo quem brigou não aceita outra, e por quanto tempo o vencedor fica cansado. */
	private static final int TREGUA = 3600, CANSADO = 1200;
	/** O Vigor com que entra na Rinha quem acabou de vencer, em %. */
	private static final int VIGOR_DE_QUEM_VENCEU = 50;
	/** O bote de quem vai até o outro: quantos ticks antes da batida ele sai, e quantos leva para voltar. */
	private static final int BOTE = 7, FICA = 4;

	/** Quanto dura uma briga inteira, mais ou menos, em ticks. */
	public static final int DURA = 400;

	private record Paz(Vec3 onde, long ate) {}

	private static final Map<ServerLevel, List<Briga>> ACONTECE = new WeakHashMap<>();
	private static final Map<ServerLevel, List<Paz>> EM_PAZ = new WeakHashMap<>();

	private enum Fase { CHAMA, VEM, MEDE, LUTA, FIM }

	/** Dois galetos numa briga. */
	public static final class Briga {
		final GaloEntity um, dois;
		/** Nenhum dos dois cede: é assim que um chefe segura quem invade a terra dele, até alguém ajudar. */
		final boolean semFim;
		final Vec3 meio;
		private Fase fase = Fase.CHAMA;
		private boolean enfrentaram;
		private int desde;
		private double vigorUm = 100, vigorDois = 100;
		private int golpes;
		private @Nullable Vec3 lugarUm, lugarDois;
		private @Nullable GaloEntity bate, ultimo;
		private GolpeSolto.@Nullable Pronto golpe;
		private int bateEm, proximo;
		private boolean bateu;
		@Nullable GaloEntity perdeu;

		private Briga(GaloEntity um, GaloEntity dois, boolean semFim) {
			this.um = um;
			this.dois = dois;
			this.semFim = semFim;
			this.meio = um.position().lerp(dois.position(), 0.5);
			this.desde = um.tickCount;
		}

		GaloEntity outro(GaloEntity g) {
			return g == this.um ? this.dois : this.um;
		}

		private void passar(Fase f) {
			this.fase = f;
			this.desde = this.um.tickCount;
		}

		private int ha() {
			return this.um.tickCount - this.desde;
		}

		/** Chegaram a ficar cara a cara? Não: um dos dois não achou o caminho até o outro. */
		public boolean seEnfrentaram() {
			return this.enfrentaram;
		}

		public boolean acabou() {
			return this.fase == Fase.FIM || !pode(this.um) || !pode(this.dois) || this.fase == Fase.VEM && ha() > VEM_MAX;
		}
	}

	private final GaloEntity galo;

	BrigaGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
	}

	private @Nullable Briga briga() {
		return this.galo.brincadeira instanceof Briga b ? b : null;
	}

	private static boolean pode(GaloEntity g) {
		return g.isAlive() && !g.isAssustado() && !g.emRinha() && !g.preso() && !g.isDormindo() && !g.isInWater() && !g.isPassenger();
	}

	/** Filhote e quem anda atrás da mãe não entram em briga. */
	private static boolean deBriga(GaloEntity g) {
		return g.dadosEspecie() != null && !g.dadosEspecie().primeiraForma() && (g.turma() == null || g.turma().equals(g.getUUID())) && g.tickCount >= g.briguentoEm && Turma.livre(g);
	}

	private static boolean mesmaTurma(GaloEntity a, GaloEntity b) {
		return a.turma() != null && a.turma().equals(b.turma());
	}

	/** Há paz neste lugar: outra briga perto, ou uma que acabou de acabar, segura a próxima. */
	static boolean emPaz(ServerLevel mundo, Vec3 onde) {
		final List<Briga> acontece = ACONTECE.getOrDefault(mundo, List.of());
		final List<Paz> paz = EM_PAZ.getOrDefault(mundo, List.of());
		final long agora = mundo.getGameTime();
		return acontece.stream().anyMatch(b -> !b.acabou() && b.meio.distanceTo(onde) < LONGE) || paz.stream().anyMatch(p -> p.ate() > agora && p.onde().distanceTo(onde) < LONGE);
	}

	@Override
	public boolean canUse() {
		if (briga() != null) {
			if (!briga().acabou())
				return true;
			this.galo.brincadeira = null; // acabou antes de ele entrar: fica livre para a próxima
			return false;
		}
		if (this.galo.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0 || !(this.galo.level() instanceof ServerLevel mundo) || !deBriga(this.galo) || !Turma.temPlateia(this.galo)
				|| emPaz(mundo, this.galo.position()))
			return false;
		final List<GaloEntity> outros = this.galo.level().getEntitiesOfClass(GaloEntity.class, this.galo.getBoundingBox().inflate(VIZINHO, 5, VIZINHO),
				o -> o != this.galo && o.brincadeira == null && deBriga(o) && !mesmaTurma(o, this.galo) && parelhos(o, this.galo));
		if (outros.isEmpty())
			return false;
		return comecar(this.galo, outros.get(this.galo.getRandom().nextInt(outros.size())), false);
	}

	/** Do mesmo porte e sem um deles ser muito mais forte: uma briga, e não uma surra. */
	private static boolean parelhos(GaloEntity a, GaloEntity b) {
		return a.getBbWidth() < 2.2 * b.getBbWidth() && b.getBbWidth() < 2.2 * a.getBbWidth() && Math.abs(a.individuo().nivel() - b.individuo().nivel()) <= 12;
	}

	/** Estes dois começam a brigar. Devolve se dá: num lugar com Rinha perto, não. */
	public static boolean comecar(GaloEntity um, GaloEntity dois, boolean semFim) {
		return travar(um, dois, semFim) != null;
	}

	/** O mesmo que {@link #comecar}, para quem quer saber depois como foi. */
	public static @Nullable Briga travar(GaloEntity um, GaloEntity dois, boolean semFim) {
		if (!(um.level() instanceof ServerLevel mundo) || um.brincadeira != null || dois.brincadeira != null || GolpeSolto.de(um).isEmpty() || GolpeSolto.de(dois).isEmpty())
			return null;
		final Briga b = new Briga(um, dois, semFim);
		if (Lugares.pertoDeRinha(mundo, b.meio))
			return null;
		um.setDormindo(false);
		dois.setDormindo(false);
		um.brincadeira = dois.brincadeira = b;
		final List<Briga> l = ACONTECE.computeIfAbsent(mundo, m -> new ArrayList<>());
		l.removeIf(Briga::acabou);
		l.add(b);
		return b;
	}

	@Override
	public boolean canContinueToUse() {
		return briga() != null && !briga().acabou();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.galo.getNavigation().stop();
		this.galo.brigando(true);
	}

	@Override
	public void tick() {
		final Briga b = briga();
		if (b == null || !(this.galo.level() instanceof ServerLevel mundo))
			return;
		final GaloEntity outro = b.outro(this.galo);
		this.galo.getLookControl().setLookAt(outro, 40, 40);
		if (b.fase == Fase.VEM) {
			if (this.galo.distanceTo(outro) > cara(b) && (b.ha() % 8 == 0 || this.galo.getNavigation().isDone()))
				this.galo.getNavigation().moveTo(outro, this.galo.modPasseio() * 1.35);
		} else
			encarar(outro);
		if (b.fase == Fase.LUTA)
			postar(b);
		if (this.galo == b.um)
			conduzir(mundo, b);
	}

	/** De frente para o outro, com o corpo inteiro. */
	private void encarar(GaloEntity outro) {
		this.galo.getNavigation().stop();
		final double dx = outro.getX() - this.galo.getX(), dz = outro.getZ() - this.galo.getZ();
		if (dx * dx + dz * dz < 0.01)
			return;
		this.galo.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
		this.galo.yBodyRot = this.galo.getYRot();
	}

	/** A distância em que eles ficam um do outro para trocar golpes. */
	private static double cara(Briga b) {
		return 2.8 + (b.um.getBbWidth() + b.dois.getBbWidth()) / 2;
	}

	/** Cada um no lugar dele; quem dá um golpe de contato vai até o outro e volta. */
	private void postar(Briga b) {
		final Vec3 meu = this.galo == b.um ? b.lugarUm : b.lugarDois, dele = this.galo == b.um ? b.lugarDois : b.lugarUm;
		if (meu == null || dele == null)
			return;
		Vec3 para = meu;
		if (b.bate == this.galo && b.golpe != null && b.golpe.avanca() && b.um.tickCount >= b.bateEm - BOTE && b.um.tickCount <= b.bateEm + FICA)
			para = meu.lerp(dele, 0.62);
		final Vec3 falta = para.subtract(this.galo.position()).multiply(1, 0, 1);
		final double anda = Math.min(falta.length() * 0.45, 0.6);
		final Vec3 v = falta.lengthSqr() < 0.0025 ? Vec3.ZERO : falta.normalize().scale(anda);
		this.galo.setDeltaMovement(v.x, this.galo.getDeltaMovement().y, v.z);
	}

	// ---------------------------------------------------------------- quem conduz é um só

	private static void conduzir(ServerLevel mundo, Briga b) {
		final int ha = b.ha();
		switch (b.fase) {
			case CHAMA -> {
				// um canta, o vizinho responde
				if (ha == 2)
					b.um.cantar();
				else if (ha == CHAMA / 2)
					b.dois.cantar();
				else if (ha >= CHAMA)
					b.passar(Fase.VEM);
			}
			case VEM -> {
				if (b.um.distanceTo(b.dois) <= cara(b) && Math.abs(b.um.getY() - b.dois.getY()) < 1.6) {
					b.passar(Fase.MEDE);
					b.enfrentaram = true;
					Famosos.avisarBriga(mundo, b.um, b.dois);
				}
			}
			case MEDE -> {
				if (ha == 2)
					b.um.tocar(GaloEntity.EXIBIR);
				else if (ha == 12)
					b.dois.tocar(GaloEntity.EXIBIR);
				else if (ha >= MEDE) {
					abrir(b);
					b.passar(Fase.LUTA);
				}
			}
			case LUTA -> lutar(mundo, b);
			case FIM -> {
			}
		}
	}

	/** Abrem a roda: a distância certa entre os dois, cada um do seu lado. */
	private static void abrir(Briga b) {
		final Vec3 a = b.um.position(), c = b.dois.position(), meio = a.lerp(c, 0.5);
		Vec3 rumo = c.subtract(a).multiply(1, 0, 1);
		rumo = rumo.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : rumo.normalize();
		b.lugarUm = meio.subtract(rumo.scale(cara(b) / 2));
		b.lugarDois = meio.add(rumo.scale(cara(b) / 2));
		b.proximo = b.um.tickCount + 12;
	}

	private static void lutar(ServerLevel mundo, Briga b) {
		final int agora = b.um.tickCount;
		final RandomSource rnd = mundo.getRandom();
		if (b.golpe == null) {
			if (agora < b.proximo)
				return;
			// quase sempre um de cada vez; de vez em quando alguém emenda dois
			final GaloEntity vai = b.ultimo == null ? rnd.nextBoolean() ? b.um : b.dois : rnd.nextInt(6) == 0 ? b.ultimo : b.outro(b.ultimo);
			final List<GolpeSolto.Pronto> sabe = GolpeSolto.de(vai);
			if (sabe.isEmpty()) {
				b.passar(Fase.FIM);
				return;
			}
			b.bate = b.ultimo = vai;
			b.golpe = sabe.get(rnd.nextInt(sabe.size()));
			b.bateEm = agora + b.golpe.bate();
			b.bateu = false;
			GolpeSolto.comecar(vai, b.outro(vai), b.golpe);
			return;
		}
		if (agora < b.bateEm)
			return;
		if (!b.bateu) {
			b.bateu = true;
			b.golpes++;
			bater(mundo, b, rnd);
			return;
		}
		if (agora < b.bateEm + RESPIRA)
			return;
		b.golpe = null;
		b.proximo = agora + 4 + rnd.nextInt(10);
		if (b.vigorUm <= 0 || b.vigorDois <= 0 || b.golpes >= GOLPES_MAX) {
			if (!b.semFim)
				b.perdeu = b.vigorUm < b.vigorDois ? b.um : b.dois;
			b.passar(Fase.FIM);
		}
	}

	private static void bater(ServerLevel mundo, Briga b, RandomSource rnd) {
		final GaloEntity de = b.bate, em = b.outro(de);
		if (rnd.nextInt(8) == 0) {
			GolpeSolto.errar(de, em, b.golpe);
			return;
		}
		final double rende = GolpeSolto.rende(b.golpe, em);
		final double dano = (20 + rnd.nextInt(9)) * (rende > 1 ? 1.3 : rende < 1 ? 0.75 : 1) * tira(de.individuo().nivel(), em.individuo().nivel());
		if (em == b.um)
			b.vigorUm -= dano;
		else
			b.vigorDois -= dano;
		final boolean ultimo = !b.semFim && (em == b.um ? b.vigorUm : b.vigorDois) <= 0;
		GolpeSolto.acertar(de, em, b.golpe, ultimo || rende > 1 ? 2 : rende < 1 ? 0 : 1);
		em.cansar((int) Math.max(VIGOR_DE_QUEM_VENCEU, em == b.um ? b.vigorUm : b.vigorDois), CANSADO);
		final var cores = em.penas();
		for (int i = 0; i < 4; i++)
			mundo.sendParticles(ParticulasRinha.pena(cores.get(i % cores.size())), em.getX(), em.getY(0.7), em.getZ(), 1, 0.25, 0.2, 0.25, 0.06);
		mundo.sendParticles(Miudos.NUVEM, em.getX(), em.getY() + 0.1, em.getZ(), 4, 0.3, 0.05, 0.3, 0.02);
	}

	/** Quanto o nível pesa: dez níveis a mais batem uma vez e meia mais forte. */
	static double tira(int deQuemBate, int deQuemLeva) {
		return Math.clamp(1 + (deQuemBate - deQuemLeva) * 0.05, 0.5, 1.6);
	}

	@Override
	public void stop() {
		final Briga b = briga();
		this.galo.brincadeira = null;
		this.galo.brigando(false);
		if (b == null)
			return;
		if (this.galo.level() instanceof ServerLevel mundo) {
			this.galo.briguentoEm = this.galo.tickCount + TREGUA;
			if (this.galo == b.um) {
				final List<Paz> l = EM_PAZ.computeIfAbsent(mundo, m -> new ArrayList<>());
				l.removeIf(p -> p.ate() <= mundo.getGameTime());
				l.add(new Paz(b.meio, mundo.getGameTime() + PAZ + mundo.getRandom().nextInt(PAZ_MAIS)));
			}
			if (!pode(this.galo))
				return;
			if (b.perdeu == this.galo)
				Famosos.perdeuABriga(mundo, this.galo, b.outro(this.galo));
			else if (b.perdeu != null)
				Famosos.venceuABriga(mundo, this.galo);
			else if (b.fase == Fase.FIM)
				this.galo.tocar(GaloEntity.EXIBIR);
		}
	}

	/** Só para as provas: em que pé está a briga dele ("CHAMA", "LUTA"...), quantos golpes já houve; "" = não briga. */
	public static String testeComoVai(GaloEntity g) {
		return g.brincadeira instanceof Briga b ? b.fase + " " + b.golpes + " " + (int) b.vigorUm + "x" + (int) b.vigorDois : "";
	}

	/** Só para as provas: este não quer briga com ninguém tão cedo. */
	public static void testeSossegar(GaloEntity g) {
		g.briguentoEm = g.tickCount + TREGUA;
	}

	/** Só para as provas: o lugar deixa de estar em paz. */
	public static void testeSemPaz(ServerLevel mundo) {
		EM_PAZ.remove(mundo);
	}
}
