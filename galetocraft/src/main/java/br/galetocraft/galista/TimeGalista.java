package br.galetocraft.galista;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mestre.Mestres;
import net.minecraft.util.RandomSource;

/** Os dois galetos que o galista traz: no nível do jogador, quase sempre Caipiras e Raçudos. */
public final class TimeGalista {
	static final int QUANTOS = 2;
	/** Quantos galetos do Bando contam para o nível: os três que entram na Rinha. */
	private static final int CONTAM = 3;

	private TimeGalista() {}

	/** A média dos três primeiros do Bando, arredondada; nunca acima do maior deles. */
	public static int nivel(List<EquipeTreinador.Guardado> bando) {
		final int[] n = bando.stream().limit(CONTAM).mapToInt(g -> g.individuo().nivel()).toArray();
		if (n.length == 0)
			return 1;
		return Math.clamp(Math.round(IntStream.of(n).average().getAsDouble()), 1, IntStream.of(n).max().getAsInt());
	}

	/** Dois galetos de espécies diferentes e, se der, sem elemento em comum: a Rinha curta fica com duas caras. */
	static List<EquipeTreinador.Guardado> sortear(List<EquipeTreinador.Guardado> bando, DadosGalista d, RandomSource rnd) {
		final int nivel = nivel(bando);
		final List<Especie> comuns = deRaridade("Comum", "Raro"), time = new ArrayList<>();
		if (nivel > d.nivelCampeao() && rnd.nextDouble() < d.chanceCampeao())
			time.add(um(deRaridade("Épico"), time, rnd));
		while (time.size() < QUANTOS)
			time.add(um(comuns, time, rnd));
		// o Campeão nem sempre entra primeiro
		if (rnd.nextBoolean())
			Collections.reverse(time);
		return Mestres.galetos(time, nivel, rnd);
	}

	private static Especie um(List<Especie> de, List<Especie> jaVao, RandomSource rnd) {
		final List<Especie> novas = de.stream().filter(e -> !jaVao.contains(e)).toList();
		final List<Especie> outroElemento = novas.stream()
				.filter(e -> jaVao.stream().allMatch(j -> Collections.disjoint(j.elementos(), e.elementos()))).toList();
		final List<Especie> l = outroElemento.isEmpty() ? novas : outroElemento;
		return l.get(rnd.nextInt(l.size()));
	}

	private static List<Especie> deRaridade(String... raridades) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		return IntStream.rangeClosed(1, d.totalEspecies()).mapToObj(d::especie).filter(e -> e != null && List.of(raridades).contains(e.raridade())).toList();
	}
}
