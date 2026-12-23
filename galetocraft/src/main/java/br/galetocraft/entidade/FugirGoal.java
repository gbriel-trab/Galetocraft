package br.galetocraft.entidade;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * Levou um susto ({@link GaloEntity#isAssustado}): corre uns 16 blocos para longe de quem bateu e volta ao que fazia. O rival
 * de crista baixa volta andando para onde estava, porque é ali que ele espera a Pena.
 */
final class FugirGoal extends Goal {
	private static final double LONGE = 16, CHEGOU = 1.2;
	/** Quanto ele tenta voltar para o lugar dele, no máximo (ticks). */
	private static final int VOLTANDO_MAX = 600;

	private final GaloEntity galo;
	private int voltando;

	FugirGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return this.galo.foraDoLugar();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (this.galo.isAssustado())
			fugir();
		else
			voltar();
	}

	private void fugir() {
		this.voltando = 0;
		if (this.galo.position().distanceTo(this.galo.assustadoEm) >= LONGE) {
			this.galo.sossegarDoSusto();
			return;
		}
		if (!this.galo.getNavigation().isDone())
			return;
		Vec3 para = DefaultRandomPos.getPosAway(this.galo, 16, 7, this.galo.fogeDe.position());
		if (para == null) // encurralado: para onde der
			para = DefaultRandomPos.getPos(this.galo, 10, 7);
		if (para != null)
			this.galo.getNavigation().moveTo(para.x, para.y, para.z, GaloEntity.MOD_PERSEGUIR);
	}

	private void voltar() {
		final Vec3 lugar = this.galo.voltaPara;
		if (lugar == null)
			return;
		if (++this.voltando > VOLTANDO_MAX || this.galo.position().distanceTo(lugar) < CHEGOU)
			this.galo.voltaPara = null;
		else if (this.galo.getNavigation().isDone())
			this.galo.getNavigation().moveTo(lugar.x, lugar.y, lugar.z, this.galo.modPasseio());
	}

	@Override
	public void stop() {
		this.voltando = 0;
		this.galo.getNavigation().stop();
	}
}
