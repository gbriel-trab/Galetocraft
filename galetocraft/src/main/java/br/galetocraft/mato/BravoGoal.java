package br.galetocraft.mato;

import java.util.EnumSet;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * O bravo ({@link Bravos}) avança em quem está por perto e bica. Antes de cada bicada ele arma o corpo por meio segundo: é a hora de
 * levantar o escudo ou sair da frente. Se não consegue chegar, larga de mão e descansa.
 */
public final class BravoGoal extends Goal {
	/** De quanto em quanto tempo olhar em volta e refazer o caminho, em ticks. */
	private static final int OLHADA = 10, PASSO = 6;

	private final GaloEntity galo;
	private @Nullable ServerPlayer alvo;
	private int ticks, semBicar, proxima, armada;
	/** Até que hora do mundo ele deixa todo mundo em paz. */
	private long descansaAte;

	public BravoGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	private boolean disposto() {
		return this.galo.bravo() && this.galo.papel() == Papel.MATO && this.galo.desafiavel() && !this.galo.isAssustado() && !this.galo.isPassenger();
	}

	@Override
	public boolean canUse() {
		if (!disposto() || (this.galo.tickCount + this.galo.getId()) % OLHADA >= 2 || this.galo.level().getGameTime() < this.descansaAte)
			return false;
		this.alvo = ((ServerLevel) this.galo.level()).players().stream()
				.filter(p -> Bravos.serve(this.galo, p, Bravos.VE) && this.galo.hasLineOfSight(p) && Bravos.temVez(this.galo, p) && !Bravos.abrigada(p))
				.min(java.util.Comparator.comparingDouble(this.galo::distanceToSqr)).orElse(null);
		return this.alvo != null;
	}

	@Override
	public boolean canContinueToUse() {
		return this.alvo != null && disposto() && this.semBicar < Bravos.CANSA && Bravos.serve(this.galo, this.alvo, Bravos.DESISTE)
				&& (this.ticks % (2 * OLHADA) != OLHADA || !Bravos.abrigada(this.alvo));
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.ticks = this.semBicar = this.armada = 0;
		this.proxima = Bravos.ESPERA / 2;
		this.galo.sossegar();
		this.galo.setAggressive(true);
		Bravos.avanca(this.galo, this.alvo);
		this.galo.encarar();
		((ServerLevel) this.galo.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, this.galo.getX(), this.galo.getBoundingBox().maxY + 0.2, this.galo.getZ(), 3,
				this.galo.getBbWidth() * 0.4, 0.1, this.galo.getBbWidth() * 0.4, 0);
	}

	@Override
	public void tick() {
		this.ticks++;
		this.semBicar++;
		this.galo.getLookControl().setLookAt(this.alvo, 30, 40);
		final boolean perto = alcanca();
		if (this.armada > 0) { // já armou: fica no lugar, e quem saiu da frente escapou
			if (--this.armada == 0 && perto && this.galo.hasLineOfSight(this.alvo))
				bicar();
			return;
		}
		if (this.proxima > 0)
			this.proxima--;
		if (perto) {
			this.galo.getNavigation().stop();
			if (this.proxima == 0) {
				this.armada = Bravos.AVISO;
				this.proxima = Bravos.ESPERA;
				this.galo.tocar(GaloEntity.ATAQUE_SOMADO);
			}
		} else if (this.ticks % PASSO == 1)
			this.galo.getNavigation().moveTo(this.alvo, this.galo.modPara(Bravos.CORRE));
	}

	/** O bico chega: um bloco além do corpo dele, e a pessoa nem muito acima nem muito abaixo. */
	private boolean alcanca() {
		final double longe = this.alvo.position().subtract(this.galo.position()).horizontalDistance();
		return longe <= this.galo.getBbWidth() / 2 + this.alvo.getBbWidth() / 2 + 1.1 && Math.abs(this.alvo.getY() - this.galo.getY()) < this.galo.getBbHeight() + 0.6;
	}

	private void bicar() {
		final ServerLevel mundo = (ServerLevel) this.galo.level();
		if (this.alvo.hurtServer(mundo, mundo.damageSources().mobAttack(this.galo), Bravos.bicada(this.galo.individuo().nivel())))
			this.alvo.knockback(0.3, this.galo.getX() - this.alvo.getX(), this.galo.getZ() - this.alvo.getZ());
		this.semBicar = 0;
	}

	@Override
	public void stop() {
		if (this.semBicar >= Bravos.CANSA)
			this.descansaAte = this.galo.level().getGameTime() + Bravos.TREGUA;
		Bravos.avanca(this.galo, null);
		this.alvo = null;
		this.galo.setAggressive(false);
		this.galo.getNavigation().stop();
	}
}
