package br.galetocraft.entidade;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Gente que segue viagem: enquanto {@code indo} for verdade, a pessoa se afasta andando de quem está perto e some longe dos
 * olhos, ou depois de {@code limite} ticks. Serve a qualquer pessoa que chega e vai embora (Mestre, galista de passagem).
 * Some no próprio passo dela, nunca dentro de um evento do mundo.
 */
public class SeguirViagemGoal extends Goal {
	/** Sem ninguém a esta distância, já pode sumir. */
	private static final double LONGE = 24;
	private final PathfinderMob quem;
	private final double passo;
	private final int limite;
	private final BooleanSupplier indo;
	private int andou;

	public SeguirViagemGoal(PathfinderMob quem, double passo, int limite, BooleanSupplier indo) {
		this.quem = quem;
		this.passo = passo;
		this.limite = limite;
		this.indo = indo;
		// sem Flag.JUMP: ela é de quem boia, e dentro d'água ele também precisa seguir viagem
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return indo.getAsBoolean();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		final Player perto = quem.level().getNearestPlayer(quem, LONGE);
		if (++andou >= limite || perto == null) {
			if (quem.level() instanceof ServerLevel mundo)
				mundo.sendParticles(ParticleTypes.POOF, quem.getX(), quem.getY() + 1, quem.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
			quem.discard();
			return;
		}
		if (quem.getNavigation().isDone()) {
			final Vec3 para = DefaultRandomPos.getPosAway(quem, 16, 7, perto.position());
			if (para != null)
				quem.getNavigation().moveTo(para.x, para.y, para.z, passo);
		}
	}
}
