package br.galetocraft.trabalho.companheiro;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Onde o construtor põe blocos a partir de uma face: na ponta de uma fileira ele a continua; numa parede ou num piso ele cobre, um a
 * um, os blocos iguais ao clicado que se encostam naquele plano. A conta é a mesma no servidor, que põe, e no cliente, que mostra o
 * contorno antes.
 */
public final class Camada {
	private Camada() {}

	/** O bloco cheio que está na mão, ou null se não é um deles (areia não serve: cairia). */
	static @Nullable BlockState naMao(BlockGetter mundo, ItemStack item) {
		if (!(item.getItem() instanceof BlockItem b) || b.getBlock() instanceof FallingBlock)
			return null;
		final BlockState s = b.getBlock().defaultBlockState();
		return s.hasBlockEntity() || !s.isCollisionShapeFullBlock(mundo, BlockPos.ZERO) ? null : s;
	}

	/** O bloco que se põe: igual ao clicado, virado para o mesmo lado, ou o que está na mão como ele vem. */
	static @Nullable BlockState estado(BlockGetter mundo, BlockPos alvo, ItemStack item) {
		final BlockState bloco = naMao(mundo, item), clicado = mundo.getBlockState(alvo);
		return bloco != null && clicado.is(bloco.getBlock()) ? clicado : bloco;
	}

	/**
	 * Os lugares a preencher, do mais perto para o mais longe (vazio = aqui não há camada nem fileira).
	 *
	 * @param olhar para onde a pessoa está virada: é o lado por onde uma fileira continua
	 */
	public static List<BlockPos> lugares(BlockGetter mundo, BlockPos alvo, Direction face, Direction olhar, ItemStack item, int limite) {
		final BlockState bloco = naMao(mundo, item), clicado = mundo.getBlockState(alvo);
		if (bloco == null || limite <= 0)
			return List.of();
		final boolean igual = clicado.is(bloco.getBlock());
		if (igual)
			for (Direction d : face == olhar ? new Direction[] { face } : new Direction[] { face, olhar })
				if (ponta(mundo, alvo, d, clicado))
					return fileira(mundo, alvo, d, limite);
		return igual || face == Direction.UP && clicado.isCollisionShapeFullBlock(mundo, alvo) ? plano(mundo, alvo, face, clicado, limite) : List.of();
	}

	/** É a ponta de uma fileira para este lado: atrás há um igual, na frente há lugar e dos lados não há nenhum igual. */
	private static boolean ponta(BlockGetter mundo, BlockPos p, Direction rumo, BlockState bloco) {
		if (!mundo.getBlockState(p.relative(rumo.getOpposite())).is(bloco.getBlock()) || !livre(mundo, p.relative(rumo)))
			return false;
		for (Direction d : Direction.values())
			if (d.getAxis() != rumo.getAxis() && mundo.getBlockState(p.relative(d)).is(bloco.getBlock()))
				return false;
		return true;
	}

	private static List<BlockPos> fileira(BlockGetter mundo, BlockPos p, Direction rumo, int limite) {
		final List<BlockPos> l = new ArrayList<>();
		for (BlockPos q = p.relative(rumo); l.size() < limite && livre(mundo, q); q = q.relative(rumo))
			l.add(q);
		return l;
	}

	private static List<BlockPos> plano(BlockGetter mundo, BlockPos alvo, Direction face, BlockState clicado, int limite) {
		final List<BlockPos> l = new ArrayList<>();
		final Set<BlockPos> vistos = new HashSet<>();
		final Deque<BlockPos> fila = new ArrayDeque<>();
		vistos.add(alvo);
		fila.add(alvo);
		while (!fila.isEmpty() && l.size() < limite) {
			final BlockPos p = fila.poll();
			if (!mundo.getBlockState(p).is(clicado.getBlock()) || !livre(mundo, p.relative(face)))
				continue;
			l.add(p.relative(face));
			for (Direction d : Direction.values())
				if (d.getAxis() != face.getAxis() && vistos.add(p.relative(d)))
					fila.add(p.relative(d));
		}
		return l;
	}

	private static boolean livre(BlockGetter mundo, BlockPos p) {
		return !mundo.isOutsideBuildHeight(p) && mundo.getBlockState(p).canBeReplaced();
	}
}
