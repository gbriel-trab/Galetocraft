package br.galetocraft.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.mundo.SemBichos;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Colmeia guarda abelha dentro dela, e abelha não existe mais ({@link SemBichos}): sem isto, cada colmeia do mundo tentaria
 * soltar as suas a cada tick, para sempre, e zumbiria vazia.
 */
@Mixin(BeehiveBlockEntity.class)
abstract class BeehiveBlockEntityMixin {
	@Shadow
	@Final
	private List<?> stored;

	@Shadow
	private List<BeehiveBlockEntity.Occupant> getBees() {
		throw new AssertionError();
	}

	@Shadow
	public abstract void storeBee(BeehiveBlockEntity.Occupant quem);

	@Inject(method = "serverTick", at = @At("HEAD"))
	private static void galetocraft$semAbelhas(Level mundo, BlockPos pos, BlockState estado, BeehiveBlockEntity colmeia, CallbackInfo ci) {
		((BeehiveBlockEntityMixin) (Object) colmeia).galetocraft$esvaziar(mundo, colmeia);
	}

	@Unique
	private void galetocraft$esvaziar(Level mundo, BeehiveBlockEntity colmeia) {
		if (this.stored.isEmpty())
			return;
		final List<BeehiveBlockEntity.Occupant> ficam = new ArrayList<>();
		for (BeehiveBlockEntity.Occupant quem : getBees())
			if (!SemBichos.despedir(quem.entityData(), mundo))
				ficam.add(quem);
		if (ficam.size() == this.stored.size())
			return;
		this.stored.clear();
		ficam.forEach(this::storeBee);
		colmeia.setChanged();
	}
}
