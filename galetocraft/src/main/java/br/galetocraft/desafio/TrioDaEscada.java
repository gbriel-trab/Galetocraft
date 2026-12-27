package br.galetocraft.desafio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.stream.IntStream;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.rinha.Comandante;
import net.minecraft.util.RandomSource;

/** Quem espera no próximo degrau: três espécies diferentes, mais fortes e mais bem casadas quanto mais alto. */
public final class TrioDaEscada {
	private static final int QUANTOS = 3;

	private TrioDaEscada() {}

	/**
	 * O nível do trio: metade a média dos três que lutam pelo jogador, metade o mais forte deles. Só a média deixava um galeto
	 * muito forte subir carregando dois novatos.
	 */
	public static int nivel(List<Guardado> bando) {
		final IntSummaryStatistics n = bando.stream().limit(QUANTOS).mapToInt(g -> g.individuo().nivel()).summaryStatistics();
		return n.getCount() == 0 ? 1 : (int) Math.round((n.getAverage() + n.getMax()) / 2);
	}

	/** O trio que guarda este degrau (1 = o primeiro), todos neste nível. */
	public static List<Guardado> sortear(int degrau, int nivel, RandomSource rnd) {
		final DadosEscada.Trecho t = DadosEscada.de(degrau);
		final List<Especie> trio = new ArrayList<>();
		while (trio.size() < QUANTOS) {
			List<Especie> de = daRaridade(sorteio(t, rnd), trio);
			if (de.isEmpty())
				de = daRaridade("Comum", trio);
			if (trio.size() == QUANTOS - 1 && rnd.nextDouble() < t.coringa()) {
				List<Especie> coringas = de.stream().filter(e -> cobre(e, trio)).toList();
				if (coringas.isEmpty())
					coringas = daRaridade("Comum", trio).stream().filter(e -> cobre(e, trio)).toList();
				if (!coringas.isEmpty())
					de = coringas;
			}
			trio.add(de.get(rnd.nextInt(de.size())));
		}
		// o coringa nem sempre fica por último
		Collections.swap(trio, QUANTOS - 1, 1 + rnd.nextInt(QUANTOS - 1));
		final List<Guardado> galetos = Mestres.galetos(trio, nivel, rnd);
		if (t.tempera() > 0)
			galetos.forEach(g -> g.individuo().ganharTempera(DadosGaletocraft.get().especie(g.especie()).maiorAtributo(), t.tempera()));
		return galetos;
	}

	/** Quão bem o jogo comanda neste degrau. */
	public static Comandante comandante(int degrau) {
		return DadosEscada.de(degrau).comandante();
	}

	private static String sorteio(DadosEscada.Trecho t, RandomSource rnd) {
		double r = rnd.nextDouble() * t.raridades().values().stream().mapToDouble(d -> d).sum();
		String qual = "Comum";
		for (var e : t.raridades().entrySet()) {
			if (r < 0)
				break;
			qual = e.getKey();
			r -= e.getValue();
		}
		return qual;
	}

	private static List<Especie> daRaridade(String raridade, List<Especie> jaVao) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		return IntStream.rangeClosed(1, d.totalEspecies()).mapToObj(d::especie)
				.filter(e -> e != null && e.raridade().equals(raridade) && !jaVao.contains(e)).toList();
	}

	/** Este galeto vence um elemento que vence alguém do trio? É o que torna perigoso insistir na mesma vantagem. */
	static boolean cobre(Especie coringa, List<Especie> trio) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		for (Elemento ameaca : Elemento.values())
			if (trio.stream().anyMatch(e -> e.elementos().stream().mapToDouble(x -> d.multiplicador(ameaca, x)).reduce(1, (a, b) -> a * b) > 1)
					&& coringa.elementos().stream().anyMatch(x -> d.multiplicador(x, ameaca) > 1))
				return true;
		return false;
	}
}
