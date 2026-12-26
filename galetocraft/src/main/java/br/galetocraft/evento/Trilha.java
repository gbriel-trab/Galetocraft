package br.galetocraft.evento;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.stream.IntStream;

import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O rastro de grão que o saco furado deixou, da porteira da vila até onde o Trio se escondeu: o caminho torto de quem anda a pé e olhando
 * para trás. Dá para seguir andando: não entra na água, contorna tronco e só sobe degrau de um bloco.
 */
final class Trilha {
	/** O caminho se procura de dois em dois blocos, e desiste depois de olhar tantos lugares. Entre um ponto e outro, é reto. */
	static final int CASA = 2;
	private static final int DESISTE = 5000;
	/** Quanto se desce de uma vez sem se machucar. */
	private static final int PULA = 3;
	/** O cambaleio: o chão tem manchas deste tamanho, em blocos, que custam até tantas vezes mais; quem anda à toa vai de uma mancha boa a outra. */
	private static final int MANCHA = 10;
	private static final double TORTO = 2.4;
	/** Sair reto da porteira, por tantos blocos, se der. */
	private static final int RETO = 4;

	/** O terreno, visto de cima. */
	interface Terreno {
		int NAO = Integer.MIN_VALUE;

		/** A altura em que se pisa, ou {@link #NAO}: água, tronco, ou um lugar que ainda não chegou. */
		int chao(int x, int z);

		/** Quanto custa passar por aqui; o campo aberto vale 1. */
		default double custa(int x, int z) {
			return 1;
		}
	}

	private record Casa(int x, int z) {}

	private record Vez(Casa casa, double total) {}

	private Trilha() {}

	/**
	 * O caminho, ou null se não há por onde ir a pé.
	 *
	 * @param fora para onde se sai da vila: o rastro começa nesse rumo
	 */
	static @Nullable List<Vec3> tracar(BlockPos beira, Direction fora, BlockPos fim, RandomSource rnd, Terreno t) {
		final long semente = rnd.nextLong();
		BlockPos de = beira;
		for (int i = 0; i < RETO && passa(t, de.getX(), de.getZ(), de.getX() + fora.getStepX(), de.getZ() + fora.getStepZ()); i++)
			de = de.relative(fora);
		final List<Casa> casas = procurar(new Casa(de.getX(), de.getZ()), new Casa(fim.getX(), fim.getZ()), semente, t);
		if (casas == null)
			return null;
		casas.add(0, new Casa(beira.getX(), beira.getZ()));
		casas.add(new Casa(fim.getX(), fim.getZ()));
		return semQuinas(casas, beira.getY(), t);
	}

	/** Cada ponto vai para a média dele com os dois vizinhos, que tira o jeito de tabuleiro, menos onde isso o poria num barranco ou num tronco. */
	private static List<Vec3> semQuinas(List<Casa> casas, int y, Terreno t) {
		final List<Vec3> l = new ArrayList<>();
		for (int i = 0; i < casas.size(); i++) {
			final Casa a = casas.get(Math.max(0, i - 1)), c = casas.get(i), b = casas.get(Math.min(casas.size() - 1, i + 1));
			l.add(i == 0 || i == casas.size() - 1 ? meio(c, y) : new Vec3((a.x() + c.x() + b.x()) / 3.0 + 0.5, y, (a.z() + c.z() + b.z()) / 3.0 + 0.5));
		}
		for (boolean mexeu = true; mexeu;) {
			mexeu = false;
			for (int i = 1; i < l.size(); i++)
				if (!passa(t, l.get(i - 1), l.get(i).add(l.get(i - 1)).scale(0.5)) || !passa(t, l.get(i).add(l.get(i - 1)).scale(0.5), l.get(i)))
					for (int k = i - 1; k <= i; k++)
						if (!l.get(k).equals(meio(casas.get(k), y))) {
							l.set(k, meio(casas.get(k), y));
							mexeu = true;
						}
		}
		return l;
	}

	private static Vec3 meio(Casa c, int y) {
		return new Vec3(c.x() + 0.5, y, c.z() + 0.5);
	}

	private static boolean passa(Terreno t, Vec3 a, Vec3 b) {
		return passa(t, Mth.floor(a.x), Mth.floor(a.z), Mth.floor(b.x), Mth.floor(b.z));
	}

	/** Dá para dar este passo, de um bloco ou até outro bem perto? */
	private static boolean passa(Terreno t, int x, int z, int ax, int az) {
		final int de = t.chao(x, z), ate = t.chao(ax, az);
		return ate != Terreno.NAO && de != Terreno.NAO && ate - de <= 1 && de - ate <= PULA;
	}

	/** O caminho mais barato, de casa em casa. */
	private static @Nullable List<Casa> procurar(Casa de, Casa ate, long semente, Terreno t) {
		final Map<Casa, Double> custo = new HashMap<>(Map.of(de, 0.0));
		final Map<Casa, Casa> veio = new HashMap<>();
		final PriorityQueue<Vez> fila = new PriorityQueue<>((a, b) -> Double.compare(a.total(), b.total()));
		fila.add(new Vez(de, falta(de, ate)));
		for (int olhou = 0; olhou < DESISTE && !fila.isEmpty(); olhou++) {
			final Casa c = fila.poll().casa();
			if (Math.abs(c.x() - ate.x()) < CASA && Math.abs(c.z() - ate.z()) < CASA) {
				final List<Casa> l = new ArrayList<>();
				for (Casa k = c; k != null; k = veio.get(k))
					l.add(k);
				Collections.reverse(l);
				return l;
			}
			final double ja = custo.get(c);
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					final int mx = c.x() + dx, mz = c.z() + dz, x = mx + dx, z = mz + dz;
					if (dx == 0 && dz == 0 || !passa(t, c.x(), c.z(), mx, mz) || !passa(t, mx, mz, x, z))
						continue;
					final Casa la = new Casa(x, z);
					final double soma = ja + Math.hypot(x - c.x(), z - c.z()) * t.custa(x, z) * (1 + TORTO * mancha(semente, x, z)) + 0.5 * Math.abs(t.chao(x, z) - t.chao(c.x(), c.z()));
					if (soma < custo.getOrDefault(la, Double.MAX_VALUE)) {
						custo.put(la, soma);
						veio.put(la, c);
						fila.add(new Vez(la, soma + falta(la, ate)));
					}
				}
		}
		return null;
	}

	private static double falta(Casa c, Casa ate) {
		return Math.hypot(c.x() - ate.x(), c.z() - ate.z());
	}

	/** De 0 a 1, em manchas macias. */
	private static double mancha(long semente, int x, int z) {
		final int i = Math.floorDiv(x, MANCHA), k = Math.floorDiv(z, MANCHA);
		final double u = Mth.smoothstep(Math.floorMod(x, MANCHA) / (double) MANCHA), v = Mth.smoothstep(Math.floorMod(z, MANCHA) / (double) MANCHA);
		return Mth.lerp2(u, v, sorte(semente, i, k), sorte(semente, i + 1, k), sorte(semente, i, k + 1), sorte(semente, i + 1, k + 1));
	}

	private static double sorte(long semente, int i, int k) {
		return (HashCommon.mix(semente + i * 0x9E3779B97F4A7C15L + HashCommon.mix(k * 0xC2B2AE3D27D4EB4FL)) >>> 11) * 0x1.0p-53;
	}

	static double comprimento(List<Vec3> l) {
		return IntStream.range(1, l.size()).mapToDouble(i -> noPlano(l.get(i - 1), l.get(i))).sum();
	}

	private static double noPlano(Vec3 a, Vec3 b) {
		return RevoadaRegras.noPlano(a, b);
	}
}
