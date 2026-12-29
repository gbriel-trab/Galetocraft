package br.galetocraft.terra;

import java.util.List;

import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Uma peça que nasce sozinha no mundo: uma maravilha inteira ({@link Solta}), o terreiro de uma terra ou a estátua dela ({@link TerraEstrutura}). */
final class PecaSolta extends TemplateStructurePiece {
	/** A estátua é uma planta da prancheta: a grama e o ar dela ficam de fora. */
	private static final BlockIgnoreProcessor SO_A_ESTATUA = new BlockIgnoreProcessor(List.of(Blocks.STRUCTURE_BLOCK, Blocks.AIR, Blocks.GRASS_BLOCK));

	private final boolean estatua;

	private PecaSolta(StructureTemplateManager moldes, Identifier qual, Rotation giro, boolean estatua, BlockPos onde) {
		super(ModBlocos.PECA_SOLTA, 0, moldes, qual, qual.toString(), ajuste(giro, estatua), onde);
		this.estatua = estatua;
	}

	PecaSolta(StructureTemplateManager moldes, CompoundTag dados) {
		super(ModBlocos.PECA_SOLTA, dados, moldes, qual -> ajuste(Rotation.values()[dados.getIntOr("giro", 0) & 3], dados.getBooleanOr("estatua", false)));
		this.estatua = dados.getBooleanOr("estatua", false);
	}

	/** A peça com o meio dela neste ponto; {@code meio.getY()} é a altura da primeira camada. */
	static PecaSolta noMeio(StructureTemplateManager moldes, Identifier qual, Rotation giro, boolean estatua, BlockPos meio) {
		final var molde = moldes.getOrCreate(qual);
		final Vec3i tam = molde.getSize(giro);
		final BlockPos canto = meio.offset(-tam.getX() / 2, 0, -tam.getZ() / 2);
		return new PecaSolta(moldes, qual, giro, estatua, molde.getZeroPositionWithTransform(canto, Mirror.NONE, giro));
	}

	private static StructurePlaceSettings ajuste(Rotation giro, boolean estatua) {
		return new StructurePlaceSettings().setRotation(giro).setMirror(Mirror.NONE).addProcessor(estatua ? SO_A_ESTATUA : BlockIgnoreProcessor.STRUCTURE_BLOCK);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext contexto, CompoundTag dados) {
		super.addAdditionalSaveData(contexto, dados);
		dados.putInt("giro", getRotation().ordinal());
		dados.putBoolean("estatua", this.estatua);
	}

	@Override
	protected void handleDataMarker(String nome, BlockPos onde, ServerLevelAccessor mundo, RandomSource sorte, BoundingBox caixa) {}
}
