package br.galetocraft.mato.vida;

import java.util.EnumSet;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.ParticulasRinha;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Peitada: dois chefes de turmas diferentes se encontram e medem forças, cara a cara, um pulo de cada vez. Ninguém se machuca: um dos
 * dois desiste e sai de perto, e o outro canta.
 */
final class PeitadaGoal extends Goal {
	private static final int CHANCE = 300, VEZ = 26, TROCAS = 6, ANDA_MAX = 160;

	private static final class Disputa {
		final GaloEntity um, dois;
		final Vec3 meio;
		final int desde;
		/** O tick em que os dois ficaram frente a frente (0 = ainda andando). */
		int frente;
		int trocas;
		GaloEntity perdeu;

		Disputa(GaloEntity um, GaloEntity dois) {
			this.um = um;
			this.dois = dois;
			this.meio = um.position().lerp(dois.position(), 0.5);
			this.desde = um.tickCount;
		}

		boolean acabou() {
			return this.perdeu != null || this.frente == 0 && this.um.tickCount - this.desde > ANDA_MAX || !pode(this.um) || !pode(this.dois);
		}
	}

	private final GaloEntity galo;

	PeitadaGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
	}

	private Disputa disputa() {
		return this.galo.brincadeira instanceof Disputa d ? d : null;
	}

	private static boolean pode(GaloEntity g) {
		return g.isAlive() && !g.isAssustado() && !g.emRinha() && !g.preso() && !g.isDormindo() && !g.isInWater();
	}

	private static boolean manda(GaloEntity g) {
		return g.turma() == null || g.turma().equals(g.getUUID());
	}

	@Override
	public boolean canUse() {
		if (disputa() != null)
			return !disputa().acabou();
		if (!manda(this.galo) || this.galo.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0 || !Turma.livre(this.galo) || !Turma.temPlateia(this.galo))
			return false;
		final List<GaloEntity> outros = this.galo.level().getEntitiesOfClass(GaloEntity.class, this.galo.getBoundingBox().inflate(14, 4, 14),
				o -> o != this.galo && o.brincadeira == null && manda(o) && Turma.livre(o) && (o.turma() == null || !o.turma().equals(this.galo.turma()))
						&& o.getBbWidth() < 2.2 * this.galo.getBbWidth() && this.galo.getBbWidth() < 2.2 * o.getBbWidth());
		if (outros.isEmpty())
			return false;
		final GaloEntity outro = outros.get(this.galo.getRandom().nextInt(outros.size()));
		this.galo.brincadeira = outro.brincadeira = new Disputa(this.galo, outro);
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return disputa() != null && !disputa().acabou();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		final Disputa d = disputa();
		final GaloEntity outro = d.um == this.galo ? d.dois : d.um;
		this.galo.getLookControl().setLookAt(outro, 40, 40);
		final double cara = 1.1 + (this.galo.getBbWidth() + outro.getBbWidth()) / 2;
		if (d.frente == 0) {
			if (this.galo.distanceTo(outro) > cara + 0.7) {
				if (this.galo.tickCount % 8 == 0)
					this.galo.getNavigation().moveTo(outro, this.galo.modPasseio() * 1.1);
				return;
			}
			this.galo.getNavigation().stop();
			outro.getNavigation().stop();
			d.frente = d.um.tickCount;
		}
		this.galo.getNavigation().stop();
		final double dx = outro.getX() - this.galo.getX(), dz = outro.getZ() - this.galo.getZ();
		this.galo.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
		this.galo.yBodyRot = this.galo.getYRot();
		if (this.galo != d.um || (d.um.tickCount - d.frente) % VEZ != VEZ - 1 || !(this.galo.level() instanceof ServerLevel mundo))
			return;
		final GaloEntity vai = d.trocas % 2 == 0 ? d.um : d.dois, leva = vai == d.um ? d.dois : d.um;
		if (++d.trocas > TROCAS) {
			// desiste, quase sempre, o de nível mais baixo
			final int diferenca = d.um.individuo().nivel() - d.dois.individuo().nivel();
			d.perdeu = mundo.getRandom().nextInt(100) < Math.clamp(50 + diferenca * 4L, 10, 90) ? d.dois : d.um;
			return;
		}
		vai.tocar(GaloEntity.EXIBIR);
		if (vai.onGround()) {
			final Vec3 para = leva.position().subtract(vai.position()).multiply(1, 0, 1).normalize().scale(0.16);
			vai.setDeltaMovement(para.x, 0.3, para.z);
			vai.hurtMarked = true;
		}
		mundo.sendParticles(ParticleTypes.CLOUD, leva.getX(), leva.getY() + 0.1, leva.getZ(), 5, 0.3, 0.05, 0.3, 0.02);
		final var cores = leva.penas();
		for (int i = 0; i < 4; i++)
			mundo.sendParticles(ParticulasRinha.pena(cores.get(i % cores.size())), leva.getX(), leva.getY(0.7), leva.getZ(), 1, 0.25, 0.2, 0.25, 0.06);
		if (d.trocas <= 2)
			vai.playAmbientSound();
	}

	@Override
	public void stop() {
		final Disputa d = disputa();
		this.galo.brincadeira = null;
		if (d == null || d.perdeu == null || !pode(this.galo))
			return;
		final GaloEntity outro = d.um == this.galo ? d.dois : d.um;
		if (d.perdeu != this.galo) {
			this.galo.cantar();
			return;
		}
		final Vec3 foge = this.galo.position().subtract(outro.position()).multiply(1, 0, 1).normalize().scale(9).add(this.galo.position());
		this.galo.getNavigation().moveTo(foge.x, foge.y, foge.z, this.galo.modPasseio() * 1.3);
	}
}
