package br.galetocraft.evento;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleBiFunction;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** O rastro de grão que o saco furado deixou, da porteira da vila até onde o Trio se escondeu: uma linha torta, de quem anda olhando para trás. */
final class Trilha {
	/** De quantos em quantos blocos ele tem um ponto; entre um e outro, é reto. */
	static final double PASSO = 3;
	/** Quantas voltas ele dá, e a maior distância, em blocos, entre ele e o caminho sem volta nenhuma. */
	private static final double[] VOLTAS = { 1.2, 2.4 }, TORTO = { 3, 7 };
	/** Entre quantos desenhos se escolhe o que cruza menos água e barranco. */
	private static final int DESENHOS = 10;

	private Trilha() {}

	/**
	 * O melhor dos desenhos.
	 *
	 * @param fora para onde se sai da vila: o rastro começa nesse rumo
	 * @param ruim quanto custa passar por este ponto (x, z)
	 */
	static List<Vec3> tracar(BlockPos beira, Direction fora, BlockPos fim, RandomSource rnd, ToDoubleBiFunction<Double, Double> ruim) {
		return IntStream.range(0, DESENHOS).mapToObj(i -> desenho(Vec3.atBottomCenterOf(beira), fora, Vec3.atBottomCenterOf(fim), rnd))
				.min(Comparator.comparingDouble(l -> custo(l, ruim))).orElseThrow();
	}

	/** Quanto custa esta linha, por ponto. */
	static double custo(List<Vec3> linha, ToDoubleBiFunction<Double, Double> ruim) {
		return linha.stream().mapToDouble(p -> ruim.applyAsDouble(p.x, p.z)).average().orElse(0);
	}

	/** Uma curva que sai reto da porteira e vai cambaleando até o fim; perto das pontas ela cambaleia menos. */
	private static List<Vec3> desenho(Vec3 de, Direction fora, Vec3 ate, RandomSource rnd) {
		final Vec3 sai = de.add(Vec3.atLowerCornerOf(fora.getUnitVec3i()).scale(de.distanceTo(ate) * 0.35)), rumo = ate.subtract(de).multiply(1, 0, 1).normalize(),
				lado = new Vec3(-rumo.z, 0, rumo.x);
		final double voltas = Mth.lerp(rnd.nextDouble(), VOLTAS[0], VOLTAS[1]) * 2 * Math.PI, torto = Mth.lerp(rnd.nextDouble(), TORTO[0], TORTO[1]) * (rnd.nextBoolean() ? 1 : -1),
				comeca = rnd.nextDouble() * Math.PI;
		final List<Vec3> fino = new ArrayList<>();
		for (int i = 0; i <= 200; i++) {
			final double t = i / 200.0, u = 1 - t, solta = Math.sin(Math.PI * t);
			fino.add(de.scale(u * u).add(sai.scale(2 * u * t)).add(ate.scale(t * t)).add(lado.scale(torto * solta * Math.sin(comeca + voltas * t))));
		}
		final List<Vec3> l = new ArrayList<>(List.of(fino.getFirst()));
		double andou = 0;
		for (int i = 1; i < fino.size() - 1; i++) {
			andou += noPlano(fino.get(i - 1), fino.get(i));
			if (andou >= PASSO) {
				l.add(fino.get(i));
				andou = 0;
			}
		}
		l.add(fino.getLast());
		return l;
	}

	static double comprimento(List<Vec3> l) {
		return IntStream.range(1, l.size()).mapToDouble(i -> noPlano(l.get(i - 1), l.get(i))).sum();
	}

	private static double noPlano(Vec3 a, Vec3 b) {
		return RevoadaRegras.noPlano(a, b);
	}
}
