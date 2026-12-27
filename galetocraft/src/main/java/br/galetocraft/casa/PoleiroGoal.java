package br.galetocraft.casa;

import java.util.EnumSet;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Enquanto o poleiro manda no morador (disputa, sono, Rinha por perto), ele não passeia nem olha em volta por conta própria. */
public final class PoleiroGoal extends Goal {
	private final GaloEntity galo;

	public PoleiroGoal(GaloEntity galo) {
		this.galo = galo;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return this.galo.guiado();
	}
}
