package br.galetocraft.mixin;

import br.galetocraft.vila.Alicerce;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nas vilas do mod, depois das casas vem o que as segura no morro ({@link Alicerce}). As outras construções ficam como são. */
@Mixin(Structure.class)
abstract class StructureMixin {
	@Inject(method = "afterPlace", at = @At("TAIL"))
	private void galetocraft$alicerce(WorldGenLevel mundo, StructureManager construcoes, ChunkGenerator terreno, RandomSource sorte, BoundingBox pedaco, ChunkPos onde, PiecesContainer pecas, CallbackInfo ci) {
		Alicerce.descer(mundo, pedaco, pecas.pieces());
	}
}
