package br.galetocraft.mato.vida;

import java.util.EnumSet;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Quem é da turma não se perde do chefe: ficou para trás, vai para o lugar dele na roda em volta do chefe, que é larga o bastante para
 * ninguém ficar por cima de ninguém. Só o filhote anda colado na mãe. Longe, aperta o passo.
 */
final class SeguirChefeGoal extends Goal {
	private static final int OLHADA = 20;
	private final GaloEntity galo;
	private GaloEntity chefe;
	private int proxima, cansou;

	SeguirChefeGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE));
	}

	private boolean filhote() {
		return this.galo.dadosEspecie().primeiraForma() && !this.chefe.dadosEspecie().primeiraForma();
	}

	/** O tamanho da roda: os grandes andam mais espalhados. */
	private double roda() {
		return filhote() ? 1.6 + this.galo.getBbWidth() : 5 + this.galo.getBbWidth() / 2 + this.chefe.getBbWidth() / 2;
	}

	/** Quanto ele deixa o chefe se afastar. */
	private double folga() {
		return roda() + 3 + this.galo.getId() % 4;
	}

	@Override
	public boolean canUse() {
		if (this.galo.turma() == null || this.galo.tickCount < this.proxima || !Turma.livre(this.galo))
			return false;
		this.proxima = this.galo.tickCount + OLHADA + this.galo.getRandom().nextInt(OLHADA);
		this.chefe = Turma.chefe(this.galo);
		return this.chefe != null && this.chefe != this.galo && this.chefe.distanceTo(this.galo) > folga() && this.chefe.distanceTo(this.galo) < Turma.ALCANCE;
	}

	@Override
	public void start() {
		this.cansou = 0;
		ir();
	}

	private void ir() {
		final double angulo = this.galo.getId() * 2.4, r = roda();
		this.galo.getNavigation().moveTo(this.chefe.getX() + Math.cos(angulo) * r, this.chefe.getY(), this.chefe.getZ() + Math.sin(angulo) * r,
				this.galo.modPasseio() * (this.chefe.distanceTo(this.galo) > 11 ? 1.25 : 1.05));
	}

	@Override
	public boolean canContinueToUse() {
		return this.chefe.isAlive() && !this.galo.isDormindo() && this.chefe.distanceTo(this.galo) > roda() + 1 && ++this.cansou < 400;
	}

	@Override
	public void tick() {
		if (this.cansou % 15 == 0 || this.galo.getNavigation().isDone())
			ir();
	}

	@Override
	public void stop() {
		this.galo.getNavigation().stop();
	}
}
