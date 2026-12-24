package br.galetocraft.vila;

import br.galetocraft.GaletocraftMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * O chão do quintal é o do lugar: onde a planta traz o bloco combinado, entra o que já cobria a terra naquela coluna (capim na savana,
 * areia no deserto, barro nas terras vermelhas). É do estilo que mora em mais de um chão: DO_LUGAR, em ferramentas/vilas/kit.py.
 */
public final class ChaoDoLugar extends StructureProcessor {
	public static final MapCodec<ChaoDoLugar> CODEC = BlockState.CODEC.fieldOf("no_lugar_de").xmap(ChaoDoLugar::new, c -> c.combinado);
	private static final StructureProcessorType<ChaoDoLugar> TIPO = () -> CODEC;

	private final BlockState combinado;

	private ChaoDoLugar(BlockState combinado) {
		this.combinado = combinado;
	}

	public static void registrar() {
		Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, GaletocraftMod.id("chao_do_lugar"), TIPO);
	}

	@Override
	protected StructureProcessorType<?> getType() {
		return TIPO;
	}

	@Override
	public StructureBlockInfo processBlock(LevelReader mundo, BlockPos canto, BlockPos meio, StructureBlockInfo naPlanta, StructureBlockInfo posto, StructurePlaceSettings como) {
		final BlockPos p = posto.pos();
		final BoundingBox caixa = como.getBoundingBox();
		// a planta passa inteira a cada pedaço de mundo que nasce; fora dele o chão pode nem existir ainda, e terá a vez dele
		if (posto.state() != combinado || caixa != null && !caixa.isInside(p))
			return posto;
		final Heightmap.Types qual = mundo instanceof ServerLevel ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
		final BlockState capa = mundo.getBlockState(p.atY(mundo.getHeight(qual, p.getX(), p.getZ()) - 1));
		return ehChao(capa) ? new StructureBlockInfo(p, capa, posto.nbt()) : posto;
	}

	/** Com água ou copa de árvore por cima, fica o bloco da planta mesmo. */
	private static boolean ehChao(BlockState b) {
		return b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(BlockTags.TERRACOTTA);
	}
}
