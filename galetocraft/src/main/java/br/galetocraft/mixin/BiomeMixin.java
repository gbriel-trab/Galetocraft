package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import br.galetocraft.vila.Varrida;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;

/** A neve não assenta na calçada das vilas ({@link Varrida}). */
@Mixin(Biome.class)
abstract class BiomeMixin {
	@ModifyReturnValue(method = "shouldSnow", at = @At("RETURN"))
	private boolean galetocraft$calcadaVarrida(boolean neva, LevelReader mundo, BlockPos onde) {
		return neva && !Varrida.varrida(mundo, onde);
	}
}
