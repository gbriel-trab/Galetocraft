package br.galetocraft.captura;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Pattern;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;

/**
 * O que a busca e o filtro do Plantel deixam ver, e em que ordem: os favoritos primeiro; depois, por espécie (os iguais ficam
 * juntos e dá para comparar) e, em cada espécie, do maior nível para o menor.
 */
public final class FiltroPlantel {
	private static final Pattern ACENTOS = Pattern.compile("\\p{M}+"), ESPACOS = Pattern.compile("\\s+");

	private static final Comparator<EquipeTreinador.Guardado> ORDEM = Comparator
			.comparing((EquipeTreinador.Guardado g) -> !g.memoria().favorito())
			.thenComparingInt(FiltroPlantel::numero)
			.thenComparingInt(g -> -g.individuo().nivel());

	private FiltroPlantel() {}

	/** Sem acento e em minúsculas: "Pirococó" e "pirococo" são a mesma busca. */
	public static String simples(String texto) {
		return ACENTOS.matcher(Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT).strip();
	}

	/** O nome (espécie e apelido) tem todas as palavras da busca, em qualquer ordem, e a espécie tem o elemento (null = todos). */
	public static boolean passa(EquipeTreinador.Guardado g, String busca, Elemento elemento, Function<EquipeTreinador.Guardado, String> nome) {
		if (elemento != null) {
			final Especie e = DadosGaletocraft.get().especie(g.especie());
			if (e == null || !e.elementos().contains(elemento))
				return false;
		}
		final String procurado = simples(busca);
		if (procurado.isEmpty())
			return true;
		final String dele = simples(nome.apply(g));
		return ESPACOS.splitAsStream(procurado).allMatch(dele::contains);
	}

	/** Quem aparece, na ordem da tela. */
	public static List<EquipeTreinador.Guardado> ver(List<EquipeTreinador.Guardado> plantel, String busca, Elemento elemento,
			Function<EquipeTreinador.Guardado, String> nome) {
		return plantel.stream().filter(g -> passa(g, busca, elemento, nome)).sorted(ORDEM).toList();
	}

	private static int numero(EquipeTreinador.Guardado g) {
		final Especie e = DadosGaletocraft.get().especie(g.especie());
		return e == null ? Integer.MAX_VALUE : e.numero();
	}
}
