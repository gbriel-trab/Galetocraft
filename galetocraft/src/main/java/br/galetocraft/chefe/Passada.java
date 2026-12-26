package br.galetocraft.chefe;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.vila.Estrada;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O andar de um galeto que vai longe: ele segue a linha reta até onde quer chegar, um trecho de cada vez, e desvia do que dá para desviar.
 * Quando o chão não deixa (um rio, um barranco), passa batendo asa até o próximo lugar firme; se nem pelo ar há passagem, some em fumaça e
 * aparece lá.
 */
public final class Passada {
	/** Em blocos: o tamanho de um trecho e quanto conta como ter andado; até onde vai um pulo; e até onde ele voa, se for preciso (um lago). */
	private static final int TRECHO = 14, ANDOU = 3;
	public static final int PULO = 28, VOO = 68;
	/** Em ticks: parado no mesmo lugar por tanto tempo, ele pula; e de quanto em quanto ele olha o caminho de novo. */
	private static final int EMPACOU = 140, OLHA = 100;
	/** Quantas vezes seguidas, de cinco em cinco ticks, ele procura um caminho pelo chão antes de desistir. */
	private static final int PROCURA = 8;
	/** Os rumos que ele tenta, em graus, a contar do certo; e os lados em que um pulo pode cair, em blocos. */
	private static final int[] LEQUE = { 0, 25, -25, 50, -50 }, LADOS = { 0, 3, -3, 6, -6 };

	private double faltava = Double.MAX_VALUE;
	private long andouEm = -1, olhaEm;
	private int procurou;
	private @Nullable VooCurto voo;

	/** Como se começasse agora: o que ele andou antes não conta. Se está no ar, cai. */
	public void recomecar() {
		if (voo != null)
			voo.largar();
		voo = null;
		faltava = Double.MAX_VALUE;
		andouEm = -1;
		olhaEm = 0;
		procurou = 0;
	}

	/** Está passando por cima de alguma coisa: quem manda nele espera que pouse. */
	public boolean voando() {
		return voo != null;
	}

	/** Mais um passo; é para chamar em todo tick. Devolve false quando não há chão firme adiante, e ele tem de sumir de vista. */
	public boolean andar(ServerLevel mundo, GaloEntity g, Vec3 alvo, double blocosPorSegundo) {
		if (voo != null) {
			if (!voo.voar(mundo))
				recomecar();
			return true;
		}
		final long agora = mundo.getGameTime();
		final double falta = noPlano(g.position(), alvo);
		if (andouEm < 0 || falta < faltava - ANDOU) {
			faltava = falta;
			andouEm = agora;
		}
		if (agora - andouEm > EMPACOU || procurou > PROCURA)
			return pular(mundo, g, alvo);
		if ((g.getNavigation().isDone() && g.onGround() || agora >= olhaEm) && agora % 5 == 0) {
			olhaEm = agora + OLHA;
			procurou = tracar(mundo, g, alvo, g.modPara(blocosPorSegundo)) ? 0 : procurou + 1;
		}
		return true;
	}

	/** Há quantos ticks ele não avança. */
	public long parado(long agora) {
		return andouEm < 0 ? 0 : agora - andouEm;
	}

	/** Passa já para o próximo lugar firme, sem esperar que ele empaque. Devolve false quando não há nenhum adiante. */
	public boolean saltar(ServerLevel mundo, GaloEntity g, Vec3 alvo) {
		return pular(mundo, g, alvo);
	}

	/** Um trecho do caminho, pelo rumo que chega mais perto. Devolve false quando nenhum leva adiante. */
	private static boolean tracar(ServerLevel mundo, GaloEntity g, Vec3 alvo, double pressa) {
		final double falta = noPlano(g.position(), alvo), longe = Math.min(TRECHO, falta);
		final Vec3 rumo = alvo.subtract(g.position()).multiply(1, 0, 1).normalize();
		Path melhor = null;
		double menor = falta - ANDOU;
		for (int graus : LEQUE) {
			final Vec3 p = g.position().add(rumo.yRot((float) Math.toRadians(graus)).scale(longe));
			final BlockPos b = Estrada.chao(mundo, BlockPos.containing(p).getX(), BlockPos.containing(p).getZ());
			if (!mundo.isPositionEntityTicking(b) || !firme(mundo, b))
				continue;
			final Path c = g.getNavigation().createPath(b, 1);
			if (c == null || c.getEndNode() == null)
				continue;
			if (c.canReach()) {
				g.getNavigation().moveTo(c, pressa);
				return true;
			}
			final double sobra = noPlano(Vec3.atBottomCenterOf(c.getEndNode().asBlockPos()), alvo);
			if (sobra < menor) {
				menor = sobra;
				melhor = c;
			}
		}
		if (melhor != null)
			g.getNavigation().moveTo(melhor, pressa);
		return melhor != null || !g.getNavigation().isDone();
	}

	/** Para o lugar firme mais perto adiante a que se chega pelo ar; se não se chega a nenhum, para o primeiro deles, em fumaça. */
	private boolean pular(ServerLevel mundo, GaloEntity g, Vec3 alvo) {
		final Vec3 rumo = alvo.subtract(g.position()).multiply(1, 0, 1).normalize(), lado = rumo.yRot((float) Math.PI / 2);
		final double falta = noPlano(g.position(), alvo);
		BlockPos primeiro = null;
		for (int longe = 6; longe <= VOO && longe < falta + 4; longe += longe < PULO ? 2 : 4)
			for (int l : LADOS) {
				final Vec3 p = g.position().add(rumo.scale(Math.min(longe, falta))).add(lado.scale(l));
				final BlockPos b = Estrada.chao(mundo, BlockPos.containing(p).getX(), BlockPos.containing(p).getZ());
				if (!mundo.isPositionEntityTicking(b) || !cabe(mundo, g, b))
					continue;
				if (primeiro == null && longe <= PULO)
					primeiro = b;
				final VooCurto v = VooCurto.levantar(mundo, g, Vec3.atBottomCenterOf(b));
				if (v != null) {
					recomecar();
					voo = v;
					return true;
				}
			}
		if (primeiro == null)
			return false;
		fumaca(mundo, g);
		g.getNavigation().stop();
		g.teleportTo(primeiro.getX() + 0.5, primeiro.getY(), primeiro.getZ() + 0.5);
		fumaca(mundo, g);
		recomecar();
		return true;
	}

	/** Chão em que se pisa: nem folha, nem o toco de uma árvore, nem água. */
	public static boolean firme(ServerLevel mundo, BlockPos b) {
		return Estrada.chaoFirme(mundo, b) && !mundo.getBlockState(b.below()).is(BlockTags.LOGS);
	}

	private static boolean cabe(ServerLevel mundo, GaloEntity g, BlockPos b) {
		return firme(mundo, b) && mundo.noCollision(g, g.getDimensions(g.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(b)));
	}

	public static void fumaca(ServerLevel mundo, GaloEntity g) {
		mundo.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + g.getBbHeight() / 2, g.getZ(), 24, g.getBbWidth() / 2, g.getBbHeight() / 3, g.getBbWidth() / 2, 0.02);
	}

	/** O chão firme mais perto deste ponto, a poucos blocos; null se não há (é água, ou a copa de uma árvore). */
	public static @Nullable BlockPos perto(ServerLevel mundo, Vec3 ponto) {
		final BlockPos meio = BlockPos.containing(ponto);
		for (int longe = 0; longe <= 6; longe += 2)
			for (int x = -longe; x <= longe; x += 2)
				for (int z = -longe; z <= longe; z += 2) {
					if (Math.max(Math.abs(x), Math.abs(z)) != longe)
						continue;
					final BlockPos b = Estrada.chao(mundo, meio.getX() + x, meio.getZ() + z);
					if (mundo.isPositionEntityTicking(b) && firme(mundo, b))
						return b;
				}
		return null;
	}

	static double noPlano(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}
}
