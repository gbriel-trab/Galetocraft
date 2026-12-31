package br.galetocraft.mato.vida;

import br.galetocraft.efeito.Miudos;
import java.util.EnumSet;
import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Pega-pega: dois da mesma turma correm em roda, um atrás do outro. Quem é pego vira o pegador; no fim, os dois cantam. */
final class PegaPegaGoal extends Goal {
	private static final int CHANCE = 260, DURA = 170;
	/** Até que distância está quem se chama para brincar, em blocos. */
	private static final double PERTO = 14;
	/** O tamanho da roda e quão perto é "peguei". */
	private static final double RODA = 4.5;

	/** Uma brincadeira de dois. */
	private static final class Pega {
		final GaloEntity um, dois;
		final Vec3 meio;
		final int ate;
		GaloEntity foge;
		int trocou;
		double angulo;

		Pega(GaloEntity um, GaloEntity dois) {
			this.um = um;
			this.dois = dois;
			this.foge = dois;
			this.meio = um.position().lerp(dois.position(), 0.5);
			this.ate = um.tickCount + DURA;
			this.angulo = Math.atan2(dois.getZ() - this.meio.z, dois.getX() - this.meio.x);
		}

		boolean acabou() {
			return this.um.tickCount > this.ate || !podeSeguir(this.um) || !podeSeguir(this.dois);
		}
	}

	private final GaloEntity galo;

	PegaPegaGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
	}

	private Pega pega() {
		return this.galo.brincadeira instanceof Pega p ? p : null;
	}

	private static boolean podeSeguir(GaloEntity g) {
		return g.isAlive() && !g.isAssustado() && !g.emRinha() && !g.preso() && !g.isDormindo() && !g.isInWater();
	}

	@Override
	public boolean canUse() {
		if (pega() != null) {
			if (!pega().acabou())
				return true;
			this.galo.brincadeira = null; // acabou antes de ele entrar: fica livre para a próxima
			return false;
		}
		if (this.galo.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0 || !Turma.livre(this.galo) || !Turma.temPlateia(this.galo))
			return false;
		final List<GaloEntity> amigos = this.galo.level().getEntitiesOfClass(GaloEntity.class, this.galo.getBoundingBox().inflate(PERTO, 4, PERTO),
				o -> o != this.galo && o.brincadeira == null && Turma.livre(o) && o.getBbWidth() < 2 * this.galo.getBbWidth() && this.galo.getBbWidth() < 2 * o.getBbWidth());
		if (amigos.isEmpty())
			return false;
		final GaloEntity amigo = amigos.get(this.galo.getRandom().nextInt(amigos.size()));
		this.galo.brincadeira = amigo.brincadeira = new Pega(this.galo, amigo);
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return pega() != null && !pega().acabou();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.galo.setAggressive(true); // o clipe de correr
	}

	@Override
	public void tick() {
		final Pega p = pega();
		final double mod = this.galo.modPara(Math.clamp(GaloEntity.pernas(this.galo.especie()) * 0.55, 1.6, 3.4));
		final GaloEntity outro = p.um == this.galo ? p.dois : p.um;
		if (p.foge == this.galo) {
			if (this.galo.getNavigation().isDone() || this.galo.tickCount % 12 == 0) {
				p.angulo += 0.9;
				this.galo.getNavigation().moveTo(p.meio.x + Math.cos(p.angulo) * RODA, p.meio.y, p.meio.z + Math.sin(p.angulo) * RODA, mod);
			}
		} else {
			this.galo.getLookControl().setLookAt(outro);
			if (this.galo.tickCount % 5 == 0)
				this.galo.getNavigation().moveTo(outro, mod * 1.12);
			// pegou: um pulo de alegria, e a roda vira
			if (this.galo.tickCount - p.trocou > 30 && this.galo.distanceTo(outro) < 0.9 + this.galo.getBbWidth()) {
				p.trocou = this.galo.tickCount;
				p.foge = this.galo;
				if (this.galo.onGround())
					this.galo.getJumpControl().jump();
				if (this.galo.level() instanceof ServerLevel mundo)
					mundo.sendParticles(Miudos.BRILHO, outro.getX(), outro.getY(0.8), outro.getZ(), 5, 0.3, 0.2, 0.3, 0);
			}
		}
	}

	@Override
	public void stop() {
		this.galo.setAggressive(false);
		this.galo.getNavigation().stop();
		final Pega p = pega();
		this.galo.brincadeira = null;
		if (p != null && podeSeguir(this.galo) && this.galo.tickCount >= p.ate && this.galo.level() instanceof ServerLevel mundo) {
			this.galo.getLookControl().setLookAt(p.um == this.galo ? p.dois : p.um);
			this.galo.tocar(GaloEntity.EXIBIR);
			mundo.sendParticles(Miudos.NOTA, this.galo.getX(), this.galo.getY(1.1), this.galo.getZ(), 2, 0.3, 0.1, 0.3, 0.6);
		}
	}
}
