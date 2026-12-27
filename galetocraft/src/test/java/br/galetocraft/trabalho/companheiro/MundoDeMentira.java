package br.galetocraft.trabalho.companheiro;

import java.util.HashMap;
import java.util.Map;

import br.galetocraft.vila.ConferirVilasTest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Um pedaço de mundo escrito à mão, para as contas que só olham os blocos. Chão de grama no 0; o resto é ar. */
final class MundoDeMentira implements BlockGetter {
	private static boolean etiquetas;
	private final Map<BlockPos, BlockState> blocos = new HashMap<>();
	private final BlockState chao;

	MundoDeMentira(Block chao) {
		if (!etiquetas)
			ConferirVilasTest.ligarEtiquetas();
		etiquetas = true;
		this.chao = chao.defaultBlockState();
	}

	MundoDeMentira por(int x, int y, int z, BlockState s) {
		blocos.put(new BlockPos(x, y, z), s);
		return this;
	}

	MundoDeMentira por(int x, int y, int z, Block b) {
		return por(x, y, z, b.defaultBlockState());
	}

	MundoDeMentira encher(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
		return encher(x0, y0, z0, x1, y1, z1, b.defaultBlockState());
	}

	MundoDeMentira encher(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
		for (int x = x0; x <= x1; x++)
			for (int y = y0; y <= y1; y++)
				for (int z = z0; z <= z1; z++)
					por(x, y, z, s);
		return this;
	}

	void tirar(BlockPos p) {
		blocos.put(p, Blocks.AIR.defaultBlockState());
	}

	@Override
	public BlockState getBlockState(BlockPos p) {
		return blocos.getOrDefault(p, p.getY() <= 0 ? chao : Blocks.AIR.defaultBlockState());
	}

	@Override
	public FluidState getFluidState(BlockPos p) {
		return getBlockState(p).getFluidState();
	}

	@Override
	public BlockEntity getBlockEntity(BlockPos p) {
		return null;
	}

	@Override
	public int getHeight() {
		return 384;
	}

	@Override
	public int getMinY() {
		return -64;
	}
}
