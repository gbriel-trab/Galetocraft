package br.galetocraft.rival;

import java.util.EnumSet;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import net.minecraft.world.entity.ai.goal.Goal;

/** O rival que perdeu a revanche fica onde está, de cabeça baixa: não passeia, não olha em volta, não dorme nem voa. Só sai dali se alguém bate nele. */
public final class CristaBaixaGoal extends Goal {
	private final GaloEntity galo;

	public CristaBaixaGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return this.galo.papel() == Papel.RIVAL_VENCIDO && !this.galo.foraDoLugar();
	}

	@Override
	public void start() {
		this.galo.getNavigation().stop();
	}
}
