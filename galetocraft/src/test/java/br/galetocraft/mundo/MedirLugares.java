package br.galetocraft.mundo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.chefe.DonosRegras;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;

/** Mede em muitos mundos a que distância ficam os Donos, e quanto do chão em volta é do bioma deles. Argumentos: quantos mundos, folga. */
public final class MedirLugares {
	public static void main(String[] a) {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		final int mundos = Integer.parseInt(a[0]);
		for (int folga : Arrays.stream(a[1].split(",")).mapToInt(Integer::parseInt).toArray()) {
			final Map<String, List<double[]>> tudo = new LinkedHashMap<>();
			final Map<String, List<String>> lugares = new LinkedHashMap<>();
			DonosRegras.N.donos().values().forEach(d -> {
				lugares.put(d.especie(), d.biomas());
				tudo.put(d.especie(), new ArrayList<>());
			});
			for (int s = 0; s < mundos; s++) {
				final MundoDeVerdade m = new MundoDeVerdade(s * 7919L + 11);
				final BlockPos c = m.comeco();
				final Map<String, BlockPos> r = m.procurar(c, DonosRegras.N.longeDoComeco(), DonosRegras.N.raio(), DonosRegras.N.longeUmDoOutro(), folga, lugares);
				r.forEach((id, onde) -> tudo.get(id).add(new double[] { Math.hypot(onde.getX() - c.getX(), onde.getZ() - c.getZ()), m.parte(onde, 33, lugares.get(id)) }));
			}
			System.out.println("folga " + folga + ", " + mundos + " mundos: dono | achados | distância metade/9 em 10/pior | chão do bioma num raio de 33: pior, e quantos com menos de 70%");
			tudo.forEach((id, l) -> {
				final double[] d = l.stream().mapToDouble(x -> x[0]).sorted().toArray(), p = l.stream().mapToDouble(x -> x[1]).sorted().toArray();
				System.out.printf("%-12s %3d | %5.0f %5.0f %5.0f | %.2f %d%n", id, l.size(), d[d.length / 2], d[(int) (d.length * 0.9)], d[d.length - 1], p[0], Arrays.stream(p).filter(x -> x < 0.7).count());
			});
		}
	}
}
