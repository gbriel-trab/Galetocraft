package br.galetocraft.chefe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import br.galetocraft.mestre.Mestres;
import br.galetocraft.vila.Vilas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Onde alguém que chama para a Rinha fica em pé: o chão mais plano, seco e aberto de um canto do mundo, com lugar para a arena em volta. */
public final class Clareira {
	/** Até onde do meio do canto ele pode ficar, de quantos em quantos blocos se olha, e o raio do chão que tem de ser bom. */
	static final int LONGE = 28, PASSO = 2, RAIO = 5;
	/** Quem gosta de boca de caverna fica até aqui dela, e não mais perto que o outro: a arena precisa de céu. */
	private static final int PERTO_DA_BOCA = 7, FORA_DA_BOCA = 4;
	/** Quanto da área pode ser ruim (nota, com o chão plano valendo zero). */
	private static final double LIMITE = 40;
	/** Uma boca: tantos blocos abaixo do chão de cima, com esta luz do céu. */
	private static final int TETO = 3, FUNDO = 14, LUZ = 7;

	private Clareira() {}

	/** O terreno, visto de cima. */
	interface Terreno {
		/** A altura em que se pisa. */
		int chao(int x, int z);

		/** Chão seco, do lugar que ele quer e que não é de uma vila? */
		boolean bom(int x, int z);

		/** Há copa de árvore por cima? */
		boolean coberto(int x, int z);

		/** Embaixo deste chão começa uma caverna em que ainda entra a luz do céu? */
		boolean boca(int x, int z);
	}

	/** O melhor ponto em volta deste, ou null se ali não há chão que sirva. */
	static @Nullable BlockPos melhor(Terreno t, int cx, int cz, boolean querBoca) {
		return melhor(t, cx, cz, LONGE, querBoca);
	}

	static @Nullable BlockPos melhor(Terreno t, int cx, int cz, int longe, boolean querBoca) {
		return melhor(t, cx, cz, longe, querBoca, p -> true);
	}

	/** O mesmo, só entre os pontos que passam nesta prova. */
	static @Nullable BlockPos melhor(Terreno t, int cx, int cz, int longe, boolean querBoca, Predicate<BlockPos> prova) {
		final int lado = 2 * (longe + RAIO) + 1, x0 = cx - longe - RAIO, z0 = cz - longe - RAIO;
		final int[][] chao = new int[lado][lado];
		final double[][] pesa = new double[lado][lado];
		final List<int[]> bocas = new ArrayList<>();
		for (int i = 0; i < lado; i++)
			for (int k = 0; k < lado; k++) {
				chao[i][k] = t.chao(x0 + i, z0 + k);
				pesa[i][k] = !t.bom(x0 + i, z0 + k) ? 2 : t.coberto(x0 + i, z0 + k) ? 0.15 : 0;
				if (querBoca && t.boca(x0 + i, z0 + k))
					bocas.add(new int[] { i, k });
			}
		double melhor = Double.MAX_VALUE;
		BlockPos onde = null;
		for (int i = RAIO; i < lado - RAIO; i += PASSO)
			for (int k = RAIO; k < lado - RAIO; k += PASSO) {
				final double n = nota(chao, pesa, i, k);
				if (n > LIMITE)
					continue;
				double tudo = n + Math.hypot(i - longe - RAIO, k - longe - RAIO) / 10;
				if (!bocas.isEmpty()) {
					double perto = Double.MAX_VALUE;
					for (int[] b : bocas)
						perto = Math.min(perto, Math.hypot(b[0] - i, b[1] - k));
					tudo += Math.max(0, perto - PERTO_DA_BOCA) * 1.5 + Math.max(0, FORA_DA_BOCA - perto) * 10;
				}
				final BlockPos aqui = new BlockPos(x0 + i, chao[i][k], z0 + k);
				if (tudo < melhor && prova.test(aqui)) {
					melhor = tudo;
					onde = aqui;
				}
			}
		return onde;
	}

	/** Quanto este chão tem de ruim: degrau, tronco, água. Onde ele pisa não pode ter nada. */
	private static double nota(int[][] chao, double[][] pesa, int i, int k) {
		double n = 0;
		for (int a = -RAIO; a <= RAIO; a++)
			for (int b = -RAIO; b <= RAIO; b++) {
				if (a * a + b * b > RAIO * RAIO + 1)
					continue;
				final int d = Math.abs(chao[i + a][k + b] - chao[i][k]);
				if (Math.abs(a) <= 1 && Math.abs(b) <= 1 && (d > 1 || pesa[i + a][k + b] >= 2))
					return Double.MAX_VALUE;
				n += pesa[i + a][k + b] + (d > 1 ? 1 : d * 0.2);
			}
		return n;
	}

	/** O terreno em volta deste ponto já chegou inteiro? */
	static boolean chegou(ServerLevel mundo, BlockPos centro) {
		return chegou(mundo, centro, LONGE);
	}

	public static boolean chegou(ServerLevel mundo, BlockPos centro, int longe) {
		final int r = longe + RAIO;
		return mundo.hasChunksAt(centro.getX() - r, centro.getZ() - r, centro.getX() + r, centro.getZ() + r);
	}

	/** O melhor ponto deste canto do mundo, já carregado: num destes biomas (nenhum = em qualquer um) e fora das vilas. */
	static @Nullable BlockPos escolher(ServerLevel mundo, BlockPos centro, List<String> biomas, boolean querBoca) {
		return escolher(mundo, centro, LONGE, biomas, querBoca);
	}

	public static @Nullable BlockPos escolher(ServerLevel mundo, BlockPos centro, int longe, List<String> biomas, boolean querBoca) {
		return escolher(mundo, centro, longe, biomas, querBoca, p -> true);
	}

	static @Nullable BlockPos escolher(ServerLevel mundo, BlockPos centro, int longe, List<String> biomas, boolean querBoca, Predicate<BlockPos> prova) {
		final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		final Map<ChunkPos, Boolean> deVila = new HashMap<>();
		return melhor(new Terreno() {
			@Override
			public int chao(int x, int z) {
				return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			}

			@Override
			public boolean bom(int x, int z) {
				p.set(x, chao(x, z) - 1, z);
				final BlockState b = mundo.getBlockState(p);
				return b.getFluidState().isEmpty() && !b.is(BlockTags.LOGS) && !b.is(BlockTags.ICE) && (biomas.isEmpty() || Mestres.combina(mundo.getBiome(p), biomas))
						&& !deVila.computeIfAbsent(new ChunkPos(p), c -> Vilas.passaPor(mundo, c));
			}

			@Override
			public boolean coberto(int x, int z) {
				return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) > chao(x, z);
			}

			@Override
			public boolean boca(int x, int z) {
				final int alto = chao(x, z);
				boolean teto = false;
				for (int y = alto - 2; y >= alto - FUNDO; y--) {
					final BlockState b = mundo.getBlockState(p.set(x, y, z));
					if (!b.isAir()) {
						teto = b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(BlockTags.DIRT);
						continue;
					}
					if (teto && y <= alto - TETO && mundo.getBrightness(LightLayer.SKY, p) >= LUZ && !mundo.getBlockState(p.set(x, y - 1, z)).isAir() && mundo.getFluidState(p).isEmpty())
						return true;
				}
				return false;
			}
		}, centro.getX(), centro.getZ(), longe, querBoca, prova);
	}

	/** Dá para ficar em pé aqui: chão firme e seco, e nada no corpo. */
	static boolean serve(ServerLevel mundo, BlockPos onde) {
		final BlockState chao = mundo.getBlockState(onde.below());
		return chao.isFaceSturdy(mundo, onde.below(), Direction.UP) && mundo.getFluidState(onde).isEmpty()
				&& mundo.noCollision(new AABB(onde).inflate(0.2, 0, 0.2).expandTowards(0, 1, 0).move(0, 0.05, 0));
	}
}
