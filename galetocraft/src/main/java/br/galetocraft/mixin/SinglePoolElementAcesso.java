package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.mojang.datafixers.util.Either;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** De que arquivo é esta peça de construção: é assim que as vilas do mod se distinguem das outras construções. */
@Mixin(SinglePoolElement.class)
public interface SinglePoolElementAcesso {
	@Accessor("template")
	Either<Identifier, StructureTemplate> galetocraft$planta();
}
