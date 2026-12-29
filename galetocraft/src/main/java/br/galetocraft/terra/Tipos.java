package br.galetocraft.terra;

import br.galetocraft.GaletocraftMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** O que o jogo precisa conhecer para criar e ler de volta as construções soltas e as terras. */
final class Tipos {
	static final StructurePieceType PECA = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, GaletocraftMod.id("solta"), (StructurePieceType.StructureTemplateType) PecaSolta::new);
	static final StructureType<Solta> SOLTA = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, GaletocraftMod.id("solta"), () -> Solta.CODEC);
	static final StructureType<TerraEstrutura> TERRA = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, GaletocraftMod.id("terra"), () -> TerraEstrutura.CODEC);

	private Tipos() {}

	/** Chamado na abertura do jogo, antes de os registros fecharem. */
	static void registrar() {}
}
