package br.galetocraft.mato.vida;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.QuireraGoal;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * A turma: galetos do mato que chegaram juntos e vivem juntos. O id da turma é o do chefe dela, quem os outros seguem. Se ele some
 * (foi capturado, foi embora), o primeiro dos que ficaram assume.
 * <p>Com ela, o mato tem o que ver: a turma passeia atrás do chefe ({@link SeguirChefeGoal}), brinca de pega-pega
 * ({@link PegaPegaGoal}), cisca e toma banho de poeira ({@link CiscarGoal}), bebe na beira da água ({@link BeberGoal}), chega perto
 * para olhar quem passa ({@link CuriosoGoal}), e dois chefes que se cruzam medem forças de mentirinha ({@link PeitadaGoal}).
 */
public final class Turma {
	/** Até onde a turma se enxerga, em blocos. */
	static final double ALCANCE = 32;
	/** Só há cena com alguém por perto para ver: longe disto, eles só passeiam. */
	static final double PLATEIA = 48;

	private Turma() {}

	/** Os hábitos de quem vive no mato, depois dos sustos, do sono e da chegada (as prioridades de {@code GaloEntity.registerGoals}). */
	public static void ensinar(GaloEntity g, GoalSelector goals) {
		goals.addGoal(4, new PeitadaGoal(g));
		goals.addGoal(4, new PegaPegaGoal(g));
		goals.addGoal(4, new CuriosoGoal(g));
		goals.addGoal(4, new BeberGoal(g));
		goals.addGoal(4, new CiscarGoal(g));
		goals.addGoal(4, new SeguirChefeGoal(g));
	}

	/** Do mato, acordado, no chão e sem nada mais importante para fazer. */
	static boolean livre(GaloEntity g) {
		return g.isAlive() && g.papel() == Papel.MATO && !g.preso() && !g.emRinha() && !g.isDormindo() && !g.isAssustado() && !g.bravo() && !g.isVoando()
				&& !g.isDesmaiado() && !g.isLevantando() && g.danca() == GaloEntity.SEM_DANCA && g.chegou() && g.onGround() && !g.isInWater() && !g.isLeashed()
				&& !g.isPassenger() && !g.isVehicle() && !g.isNoAi() && !QuireraGoal.comendo(g);
	}

	/** Alguém está perto o bastante para ver. */
	static boolean temPlateia(GaloEntity g) {
		return g.level().getNearestPlayer(g, PLATEIA) != null;
	}

	/** Os da turma dele por perto, menos ele. */
	static List<GaloEntity> companheiros(GaloEntity g) {
		final UUID turma = g.turma();
		return turma == null ? List.of() : g.level().getEntitiesOfClass(GaloEntity.class, g.getBoundingBox().inflate(ALCANCE), o -> o != g && turma.equals(o.turma()) && o.isAlive());
	}

	/** O chefe da turma dele (ele mesmo, se é ele); null se ele vive sozinho. */
	public static @Nullable GaloEntity chefe(GaloEntity g) {
		if (g.turma() == null || !(g.level() instanceof ServerLevel mundo))
			return null;
		if (g.turma().equals(g.getUUID()))
			return g;
		if (mundo.getEntity(g.turma()) instanceof GaloEntity c && c.isAlive() && c.papel() == Papel.MATO && c.selvagem())
			return c;
		// ficaram sem chefe: assume o de nível mais alto dos que estão juntos
		final List<GaloEntity> juntos = new java.util.ArrayList<>(companheiros(g));
		juntos.add(g);
		final GaloEntity novo = juntos.stream().max(Comparator.comparingInt((GaloEntity o) -> o.individuo().nivel()).thenComparing(GaloEntity::getUUID)).orElse(g);
		juntos.forEach(o -> o.entrarNaTurma(juntos.size() < 2 ? null : novo.getUUID()));
		return juntos.size() < 2 ? null : novo;
	}

	/** Um deles levou um susto: a turma toda dispara junto, cada um para o seu lado, sem gritar de novo. */
	public static void debandar(GaloEntity g, net.minecraft.world.entity.Entity quem) {
		for (GaloEntity o : companheiros(g))
			if (o.papel() == Papel.MATO && !o.preso() && !o.emRinha() && !o.isAssustado() && !o.bravo() && !o.isPassenger() && o.distanceTo(g) < 14)
				o.assustarJunto(quem);
	}

	static @Nullable Player pessoaPerto(GaloEntity g, double ate) {
		return g.level().getNearestPlayer(g.getX(), g.getY(), g.getZ(), ate, e -> !e.isSpectator() && e.isAlive());
	}
}
