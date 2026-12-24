package br.galetocraft.captura;

import java.util.EnumSet;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Cismado ({@link Cisma}), ele vira as costas: enquanto a pessoa fica por perto, não passeia nem olha para ela. */
public final class CismaGoal extends Goal {
	private static final double PERTO = 7;
	/** De quanto em quanto tempo ele resmunga, em ticks. */
	private static final int RESMUNGA = 90;

	private final GaloEntity galo;
	private @Nullable ServerPlayer quem;
	private int ticks;

	public CismaGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!Cisma.comAlguem(this.galo) || !this.galo.capturavel())
			return false;
		this.quem = ((ServerLevel) this.galo.level()).players().stream()
				.filter(p -> p.isAlive() && !p.isSpectator() && Cisma.cismado(this.galo, p) && this.galo.distanceTo(p) <= PERTO)
				.min(java.util.Comparator.comparingDouble(this.galo::distanceToSqr)).orElse(null);
		return this.quem != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.galo.getNavigation().stop();
		this.ticks = 0;
	}

	@Override
	public void tick() {
		final Vec3 olho = this.galo.getEyePosition(), costas = olho.subtract(this.quem.getEyePosition()).multiply(1, 0, 1);
		if (costas.lengthSqr() > 0.01) {
			final Vec3 la = olho.add(costas.normalize().scale(4));
			this.galo.getLookControl().setLookAt(la.x, la.y + 0.6, la.z, 14, 40);
		}
		if (++this.ticks % RESMUNGA == 20)
			((ServerLevel) this.galo.level()).sendParticles(this.quem, ParticleTypes.ANGRY_VILLAGER, false, false, this.galo.getX(), this.galo.getBoundingBox().maxY - 0.1, this.galo.getZ(), 1, 0, 0, 0, 0);
	}

	@Override
	public void stop() {
		this.quem = null;
	}
}
