package br.galetocraft.vila;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.comercio.NomesDeGente;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * Os povos do mundo: a lista de galetocraft_dados/povos.json, escrita por ferramentas/gerar_vilas.py. O servidor e o cliente leem a
 * mesma, do próprio mod. Quem morava aqui antes deles (os seis estilos de vilas.json) não está nela.
 */
public final class Povos {
	private static final List<PovoDoMundo> TODOS = ler();
	private static final Map<String, PovoDoMundo> POR_ID = new HashMap<>();

	static {
		TODOS.forEach(p -> POR_ID.put(p.id(), p));
	}

	private Povos() {}

	public static List<PovoDoMundo> todos() {
		return TODOS;
	}

	/** O povo que faz as vilas deste estilo; null = um dos seis de sempre, ou nenhum. */
	public static @Nullable PovoDoMundo de(String id) {
		return POR_ID.get(id);
	}

	/** É criança quem tem este rosto ({@link Pessoa#cara})? */
	static boolean crianca(String cara) {
		final PovoDoMundo povo = de(Pessoa.povo(cara));
		return povo != null && povo.gente().stream().anyMatch(c -> c.crianca() && c.cara().equals(cara));
	}

	/** As vilas deste estilo nascem na areia? O barranco embaixo das casas delas é de areia, e não de terra. */
	static boolean naAreia(String estilo) {
		return estilo.equals("praia") || de(estilo) != null && de(estilo).areia();
	}

	/** Um povo escrito errado fica de fora, com o motivo no registro do jogo: ele não impede ninguém de jogar. */
	private static List<PovoDoMundo> ler() {
		final JsonObject lista = json("povos");
		final List<PovoDoMundo> l = new ArrayList<>();
		if (lista != null)
			for (JsonElement e : lista.getAsJsonArray("povos"))
				try {
					l.add(PovoDoMundo.ler(e.getAsString(), json("povos/" + e.getAsString())));
				} catch (RuntimeException erro) {
					GaletocraftMod.LOGGER.error("O povo \"{}\" ficou de fora", e.getAsString(), erro);
				}
		return List.copyOf(l);
	}

	private static @Nullable JsonObject json(String nome) {
		try (InputStream in = Povos.class.getResourceAsStream("/galetocraft_dados/" + nome + ".json")) {
			return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo " + nome + ".json", e);
		}
	}

	/**
	 * Quem vem trabalhar longe de qualquer vila: metade das vezes é de um povo do mundo; na outra, a gente de sempre, com este corpo.
	 *
	 * @param usados os corpos e os nomes de quem já está ali; os dela entram
	 */
	public static Pessoa sorteada(Oficio oficio, int corpo, long semente, Set<String> usados) {
		return sorteada(TODOS, oficio, corpo, semente, usados);
	}

	static Pessoa sorteada(List<PovoDoMundo> povos, Oficio oficio, int corpo, long semente, Set<String> usados) {
		final Pessoa deLonge = deLonge(povos, oficio, RandomSource.create(HashCommon.murmurHash3(semente)), usados); // sementes seguidas começariam o sorteio quase iguais
		return deLonge != null ? deLonge : new Pessoa(oficio, corpo, "", NomesDeGente.novo(oficio, corpo, semente, usados));
	}

	/** Quem anda pelo mundo, metade das vezes ("de_fora" de vilas.json): um adulto de um destes povos. null = desta vez é a gente de sempre, ou ainda não há povo nenhum. */
	public static @Nullable Pessoa deLonge(List<PovoDoMundo> povos, Oficio oficio, RandomSource sorte, Set<String> usados) {
		if (!povos.isEmpty() && sorte.nextInt(10) < DadosDaVila.deFora("estrada"))
			for (int vez = 0; vez < 20; vez++) {
				final PovoDoMundo povo = povos.get(sorte.nextInt(povos.size()));
				final PovoDoMundo.Corpo c = povo.gente().get(sorte.nextInt(povo.gente().size()));
				if (!c.crianca() && usados.add(c.cara()))
					return povo.pessoa(oficio, c, sorte.nextInt(), usados);
			}
		return null;
	}
}
