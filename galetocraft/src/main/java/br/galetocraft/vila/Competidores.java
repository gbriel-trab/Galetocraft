package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.vila.PovoDoMundo.Corpo;

/** A gente que uma cidade junta para uma competição: sempre alguém dali e, do resto, uma pessoa de cada povo do mundo. */
public final class Competidores {
	/** @param galetos os da terra de quem ele é: é deles que sai o time */
	public record Competidor(Pessoa pessoa, List<String> galetos) {}

	private Competidores() {}

	/**
	 * @param estilo o da cidade
	 * @return o da casa vem primeiro
	 */
	public static List<Competidor> chamar(String estilo, int quantos, Random sorte) {
		final List<Competidor> l = new ArrayList<>();
		final Set<String> nomes = new HashSet<>(), caras = new HashSet<>();
		final PovoDoMundo dali = Povos.de(estilo);
		final List<PovoDoMundo> povos = new ArrayList<>(Povos.todos());
		Collections.shuffle(povos, sorte);
		if (povos.remove(dali))
			povos.add(dali); // os de fora antes de outro da casa
		l.add(dali == null ? deSempre(estilo, sorte, nomes, caras) : doPovo(dali, sorte, nomes, caras));
		while (l.size() < quantos)
			l.add(povos.isEmpty() ? deSempre(estilo, sorte, nomes, caras) : doPovo(povos.get((l.size() - 1) % povos.size()), sorte, nomes, caras));
		return l;
	}

	private static Competidor doPovo(PovoDoMundo povo, Random sorte, Set<String> nomes, Set<String> caras) {
		final List<Corpo> adultos = povo.gente().stream().filter(c -> !c.crianca()).toList(), novos = adultos.stream().filter(c -> !caras.contains(c.cara())).toList();
		final Corpo c = um(novos.isEmpty() ? adultos : novos, sorte);
		caras.add(c.cara());
		return new Competidor(povo.pessoa(Oficio.MORADOR, c, sorte.nextInt(1000), nomes), povo.galetos());
	}

	/** Numa cidade dos seis estilos de antes, alguém da gente de sempre. */
	private static Competidor deSempre(String estilo, Random sorte, Set<String> nomes, Set<String> caras) {
		final List<Integer> adultos = IntStream.range(0, Oficio.MORADOR.corpos).filter(c -> !NomesDeGente.crianca(Oficio.MORADOR, c)).boxed().toList(),
				novos = adultos.stream().filter(c -> !caras.contains("" + c)).toList();
		final int c = um(novos.isEmpty() ? adultos : novos, sorte);
		caras.add("" + c);
		return new Competidor(new Pessoa(Oficio.MORADOR, c, "", NomesDeGente.novo(Oficio.MORADOR, c, sorte.nextInt(100_000), nomes)), DadosDaVila.galetos(estilo));
	}

	private static <T> T um(List<T> l, Random sorte) {
		return l.get(sorte.nextInt(l.size()));
	}
}
