package br.galetocraft.entidade;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;

/**
 * O caminho a pé do Minecraft, com uma diferença: quem para fica parado. Lá, parar só esquece o caminho de agora; se uma porta abriu e fechou
 * por perto, ficou marcado refazê-lo, e um segundo depois a pessoa ou o galeto voltava a andar sozinho para onde ia antes. E quem é do mar também vai por ele.
 */
public class Caminho extends GroundPathNavigation {
	public Caminho(Mob quem, Level mundo) {
		super(quem, mundo);
	}

	@Override
	public void stop() {
		super.stop();
		hasDelayedRecomputation = false;
	}

	/** Para quem é do mar, a água também é lugar de chegar. */
	@Override
	public boolean isStableDestination(BlockPos pos) {
		return super.isStableDestination(pos) || this.mob instanceof GaloEntity g && g.nada() && this.level.getFluidState(pos).is(FluidTags.WATER);
	}
}
