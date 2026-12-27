package br.galetocraft.mixin;

import java.util.OptionalInt;

import org.apache.commons.lang3.mutable.MutableObject;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.vila.Nivel;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Nas vilas do mod, cada casa nasce na altura em que a rua passa na porta dela ({@link Nivel}). As outras construções ficam como são. */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
abstract class JigsawPlacementPlacerMixin {
	@Shadow
	@Final
	private ChunkGenerator chunkGenerator;
	@Shadow
	@Final
	private StructureTemplateManager structureTemplateManager;
	@Unique
	private int @Nullable [] galetocraft$rua;

	@Inject(method = "tryPlacingChildren", at = @At("HEAD"))
	private void galetocraft$medirARua(PoolElementStructurePiece daqui, MutableObject<VoxelShape> livre, int fundo, boolean folga, LevelHeightAccessor alturas, RandomState sorte, PoolAliasLookup apelidos,
			LiquidSettings agua, CallbackInfo ci) {
		galetocraft$rua = Nivel.medir(daqui, structureTemplateManager, chunkGenerator, alturas, sorte);
	}

	@WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;getFirstFreeHeight(IILnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/world/level/LevelHeightAccessor;Lnet/minecraft/world/level/levelgen/RandomState;)I"))
	private int galetocraft$naAlturaDaRua(ChunkGenerator terreno, int x, int z, Heightmap.Types qual, LevelHeightAccessor alturas, RandomState sorte, Operation<Integer> doMinecraft,
			@Local(argsOnly = true) PoolElementStructurePiece daqui) {
		final OptionalInt y = Nivel.naSaida(daqui, galetocraft$rua, structureTemplateManager, x, z);
		return y.isPresent() ? y.getAsInt() : doMinecraft.call(terreno, x, z, qual, alturas, sorte);
	}
}
