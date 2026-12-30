package br.galetocraft.terra;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import org.jspecify.annotations.Nullable;

/** Dá para construir aqui? Pergunta ao gerador do mundo, antes de o terreno existir. */
public final class Chao {
	private Chao() {}

	/**
	 * O bloco de chão no meio de um terreno quadrado, na altura do meio dele.
	 *
	 * @param lado     metade do lado, em blocos
	 * @param ladeira  a maior diferença de altura entre os cantos
	 * @param molhado  pode ter água
	 * @return null se é água ou barranco
	 */
	public static @Nullable BlockPos achar(ChunkGenerator ger, LevelHeightAccessor mundo, RandomState estado, int x, int z, int lado, int ladeira, boolean molhado) {
		final int[] alturas = new int[5];
		for (int i = 0; i < 5; i++) {
			final int px = i == 4 ? x : x + (i % 2 == 0 ? -lado : lado), pz = i == 4 ? z : z + (i < 2 ? -lado : lado);
			alturas[i] = ger.getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, mundo, estado);
			if (!molhado && ger.getFirstOccupiedHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, mundo, estado) > alturas[i])
				return null;
		}
		Arrays.sort(alturas);
		return alturas[4] - alturas[0] > ladeira ? null : new BlockPos(x, alturas[2], z);
	}
}
