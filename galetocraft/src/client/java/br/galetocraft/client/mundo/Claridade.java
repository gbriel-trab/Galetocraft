package br.galetocraft.client.mundo;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Claridade que só existe no jogo de quem vê: blocos de luz invisíveis que o cliente põe no ar para si mesmo e tira depois. Ela
 * ilumina o chão, os galetos e a arena de verdade para os olhos, e o servidor nunca fica sabendo. Cada dono (a roda dos Mestres
 * Mestres, um galeto na Rinha) cuida da sua.
 */
public final class Claridade {
	private static final int SO_AQUI = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	/** Quantos blocos olha até achar ar livre. */
	private static final int PROCURA = 4;

	/** O que este dono já pôs: onde e com que força. */
	private final Map<BlockPos, Integer> tenho = new HashMap<>();

	/** Pede uma luz no primeiro ar livre a partir daqui, neste rumo. */
	public void pedir(Map<BlockPos, Integer> luzes, ClientLevel mundo, Vec3 onde, int forca, Direction rumo) {
		BlockPos p = BlockPos.containing(onde);
		for (int i = 0; i < PROCURA; i++, p = p.relative(rumo)) {
			final BlockState b = mundo.getBlockState(p);
			if (b.isAir() || b.is(Blocks.LIGHT) && tenho.containsKey(p)) {
				luzes.merge(p, forca, Math::max);
				return;
			}
		}
	}

	/** Ficam acesas só estas: apaga o que sobrou e acende o que falta. */
	public void acender(ClientLevel mundo, Map<BlockPos, Integer> quero) {
		for (final Iterator<BlockPos> it = tenho.keySet().iterator(); it.hasNext();) {
			final BlockPos p = it.next();
			if (quero.containsKey(p))
				continue;
			if (mundo.getBlockState(p).is(Blocks.LIGHT))
				mundo.setBlock(p, Blocks.AIR.defaultBlockState(), SO_AQUI);
			it.remove();
		}
		quero.forEach((p, forca) -> {
			if (!forca.equals(tenho.get(p)) || mundo.getBlockState(p).isAir()) {
				mundo.setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, forca), SO_AQUI);
				tenho.put(p.immutable(), forca);
			}
		});
	}

	/** Onde há luz acesa agora. */
	public Set<BlockPos> acesas() {
		return tenho.keySet();
	}
}
