package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.galetocraft.vila.Clareira;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Enquanto o mundo nasce, árvore, bambu, cacto, poça de lava e estalagmite do Minecraft pulam o terreno das vilas ({@link Clareira}). */
@Mixin(ConfiguredFeature.class)
abstract class ConfiguredFeatureMixin {
	@Shadow
	@Final
	private Feature<?> feature;

	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void galetocraft$foraDaVila(WorldGenLevel mundo, ChunkGenerator gerador, RandomSource sorte, BlockPos onde, CallbackInfoReturnable<Boolean> volta) {
		if (Clareira.impede(feature, mundo, onde))
			volta.setReturnValue(false);
	}
}
