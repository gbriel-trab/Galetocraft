package br.galetocraft.trabalho.companheiro;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Um corredor reto de 1 de largura e 2 de altura na pedra. Cada passo olha antes de cavar: água, lava, vazio e coisa de gente param
 * o corredor ali.
 *
 * @param chao  o lugar dos pés no primeiro passo
 * @param rumo  para onde ele vai
 */
record Corredor(BlockPos chao, Direction rumo) {
	/** O corredor que começa nesta pedra, para onde a pessoa olha; null se aqui não começa nenhum. */
	static @Nullable Corredor daqui(BlockGetter mundo, BlockPos pedra, Direction face, int pesDaPessoa) {
		if (face.getAxis().isVertical() || !Natureza.pedra(mundo.getBlockState(pedra)))
			return null;
		// na altura de quem olha, o corredor sai no chão dela; mais alto ou mais baixo, sai ali mesmo
		final int y = pedra.getY() == pesDaPessoa + 1 ? pesDaPessoa : pedra.getY();
		final Corredor c = new Corredor(pedra.atY(y), face.getOpposite());
		return c.passo(mundo, 0) == null ? null : c;
	}

	BlockPos pes(int passo) {
		return chao.relative(rumo, passo);
	}

	/** O que tirar neste passo, de cima para baixo (null = o corredor acaba aqui). */
	@Nullable List<BlockPos> passo(BlockGetter mundo, int passo) {
		final BlockPos pes = pes(passo);
		final List<BlockPos> tirar = new ArrayList<>(2);
		for (BlockPos p : new BlockPos[] { pes.above(), pes }) {
			final BlockState s = mundo.getBlockState(p);
			if (!mundo.getFluidState(p).isEmpty() || molhado(mundo, p))
				return null;
			if (!s.canBeReplaced()) {
				if (!Natureza.chaoFundo(s))
					return null;
				tirar.add(p);
			}
		}
		// os dois já vazios: chegou numa caverna. Sem chão embaixo: a caverna está logo ali
		return tirar.isEmpty() || mundo.getBlockState(pes.below()).canBeReplaced() ? null : tirar;
	}

	/** Os minérios que apareceram nas paredes, no teto e no chão deste passo. */
	List<BlockPos> nasParedes(BlockGetter mundo, int passo) {
		final List<BlockPos> achados = new ArrayList<>();
		for (BlockPos p : new BlockPos[] { pes(passo).above(), pes(passo) })
			for (Direction d : Direction.values()) {
				final BlockPos lado = p.relative(d);
				if (d != rumo && Natureza.minerio(mundo.getBlockState(lado)) && !Veio.encostaEmLava(mundo, lado))
					achados.add(lado);
			}
		return achados;
	}

	/** Algum lado deste bloco tem água ou lava, que entraria no corredor. */
	private static boolean molhado(BlockGetter mundo, BlockPos p) {
		for (Direction d : Direction.values())
			if (!mundo.getFluidState(p.relative(d)).isEmpty())
				return true;
		return false;
	}
}
