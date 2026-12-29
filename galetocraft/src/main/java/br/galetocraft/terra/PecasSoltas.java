package br.galetocraft.terra;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Lê de volta uma peça salva no mundo ({@link PecaSolta}). */
public final class PecasSoltas {
	private PecasSoltas() {}

	public static StructurePiece ler(StructureTemplateManager moldes, CompoundTag dados) {
		return new PecaSolta(moldes, dados);
	}
}
