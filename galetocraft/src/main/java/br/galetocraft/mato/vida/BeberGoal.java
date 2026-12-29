package br.galetocraft.mato.vida;

import java.util.EnumSet;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

/** Com água por perto, vai até a beira, bebe uns goles e volta para a turma. */
final class BeberGoal extends Goal {
	private static final int CHANCE = 600, RAIO = 14, ANDA_MAX = 200;
	private final GaloEntity galo;
	private BlockPos agua, beira;
	private int comecou, goles, proximo;

	BeberGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	private static boolean agua(Level mundo, BlockPos p) {
		return mundo.getFluidState(p).is(FluidTags.WATER) && mundo.getBlockState(p.above()).isAir();
	}

	/** Uma água com chão seco do lado, na mesma altura. */
	private boolean procurar() {
		final Level mundo = this.galo.level();
		final BlockPos daqui = this.galo.blockPosition();
		for (BlockPos p : BlockPos.withinManhattan(daqui.below(), RAIO, 2, RAIO)) {
			if (!agua(mundo, p))
				continue;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				final BlockPos b = p.relative(d);
				if (mundo.getBlockState(b).isFaceSturdy(mundo, b, Direction.UP) && mundo.getBlockState(b.above()).isAir()) {
					this.agua = p.immutable();
					this.beira = b.above();
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public boolean canUse() {
		return this.galo.getRandom().nextInt(reducedTickDelay(CHANCE)) == 0 && Turma.livre(this.galo) && Turma.temPlateia(this.galo) && procurar();
	}

	@Override
	public void start() {
		this.comecou = this.galo.tickCount;
		this.goles = 0;
		this.proximo = 0;
		this.galo.getNavigation().moveTo(this.beira.getX() + 0.5, this.beira.getY(), this.beira.getZ() + 0.5, this.galo.modPasseio());
	}

	@Override
	public boolean canContinueToUse() {
		return this.goles < 4 && this.galo.tickCount - this.comecou < ANDA_MAX && !this.galo.isAssustado() && !this.galo.emRinha() && !this.galo.isDormindo() && !this.galo.preso();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		this.galo.getLookControl().setLookAt(this.agua.getX() + 0.5, this.agua.getY() + 0.8, this.agua.getZ() + 0.5);
		if (!this.galo.getNavigation().isDone() || !(this.galo.level() instanceof ServerLevel mundo))
			return;
		if (this.galo.position().distanceTo(this.beira.getBottomCenter()) > 1.6 + this.galo.getBbWidth()) {
			this.goles = 4; // não deu para chegar
			return;
		}
		final double dx = this.agua.getX() + 0.5 - this.galo.getX(), dz = this.agua.getZ() + 0.5 - this.galo.getZ();
		this.galo.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
		this.galo.yBodyRot = this.galo.getYRot();
		if (this.galo.tickCount < this.proximo)
			return;
		this.goles++;
		this.galo.acionar("ciscar", 1); // a cabeça desce até a água
		this.proximo = this.galo.tickCount + Math.max(20, this.galo.duracao("ciscar")) + 8;
		mundo.sendParticles(ParticleTypes.SPLASH, this.agua.getX() + 0.5 - dx * 0.3, this.agua.getY() + 1, this.agua.getZ() + 0.5 - dz * 0.3, 6, 0.15, 0, 0.15, 0.02);
		mundo.playSound(null, this.galo, SoundEvents.GENERIC_DRINK.value(), SoundSource.NEUTRAL, 0.18f, 1.5f);
	}

	@Override
	public void stop() {
		this.galo.getNavigation().stop();
	}
}
