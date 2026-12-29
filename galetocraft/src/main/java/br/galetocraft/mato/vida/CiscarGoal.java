package br.galetocraft.mato.vida;

import java.util.EnumSet;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;

/** Ciscar o chão atrás de comida, com a terra voando; na areia e na terra solta, às vezes um banho de poeira. Um começa, e a turma vai junto. */
final class CiscarGoal extends Goal {
	private static final int CHANCE = 300, COM_OS_OUTROS = 40;
	private final GaloEntity galo;
	private int ate, proximo;
	private boolean banho;

	CiscarGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	private BlockState chao() {
		return this.galo.level().getBlockState(BlockPos.containing(this.galo.getX(), this.galo.getY() - 0.3, this.galo.getZ()));
	}

	@Override
	public boolean canUse() {
		// quem vê um da turma ciscando fica com vontade
		final boolean animado = this.galo.vontadeDeCiscarAte > this.galo.tickCount;
		if (this.galo.getRandom().nextInt(reducedTickDelay(animado ? COM_OS_OUTROS : CHANCE)) != 0 || !Turma.livre(this.galo) || !Turma.temPlateia(this.galo))
			return false;
		final BlockState chao = chao();
		return chao.is(BlockTags.DIRT) || chao.is(BlockTags.SAND) || chao.is(BlockTags.SNOW) || chao.is(BlockTags.TERRACOTTA);
	}

	@Override
	public void start() {
		this.galo.getNavigation().stop();
		this.ate = this.galo.tickCount + 60 + this.galo.getRandom().nextInt(80);
		this.proximo = this.galo.tickCount + 6;
		this.banho = !chao().is(BlockTags.SNOW) && this.galo.getRandom().nextInt(5) == 0;
		Turma.companheiros(this.galo).forEach(o -> o.vontadeDeCiscarAte = o.tickCount + 100);
	}

	@Override
	public boolean canContinueToUse() {
		return this.galo.tickCount < this.ate && Turma.livre(this.galo);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (!(this.galo.level() instanceof ServerLevel mundo))
			return;
		if (this.galo.tickCount >= this.proximo && this.galo.acionar(this.banho ? "sacudir" : "ciscar", 1))
			this.proximo = this.galo.tickCount + this.galo.duracao(this.banho ? "sacudir" : "ciscar") + 4 + this.galo.getRandom().nextInt(16);
		if (!this.galo.ocupado() || this.galo.tickCount % 5 != 0)
			return;
		final BlockState chao = chao();
		if (chao.isAir())
			return;
		final double r = this.banho ? 0 : this.galo.getBbWidth() * 0.6, giro = Math.toRadians(this.galo.yBodyRot);
		mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, chao), this.galo.getX() - Math.sin(giro) * r, this.galo.getY() + 0.1, this.galo.getZ() + Math.cos(giro) * r,
				this.banho ? 8 : 3, this.banho ? 0.4 : 0.12, this.banho ? 0.25 : 0.05, this.banho ? 0.4 : 0.12, 0.05);
		if (this.galo.tickCount % 15 == 0)
			mundo.playSound(null, this.galo, chao.getSoundType().getHitSound(), SoundSource.NEUTRAL, 0.12f, 1.4f);
	}
}
