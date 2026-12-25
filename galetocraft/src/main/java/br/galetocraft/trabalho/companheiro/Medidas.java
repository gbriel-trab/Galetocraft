package br.galetocraft.trabalho.companheiro;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.trabalho.Talentos;

/** Os números do companheiro: {@code galetocraft_dados/companheiro.json}. */
public final class Medidas {
	/** Por nível do talento, do 1 ao 4. */
	private static final Map<String, int[]> POR_NIVEL = new HashMap<>();
	private static final Map<String, Integer> SOLTOS = new HashMap<>();

	/** Até onde a pessoa aponta um serviço, e a distância dela em que ele larga o serviço e volta. */
	public static final int ALCANCE, LONGE_DO_SERVICO;
	/** Com ninguém fora, a dica da mira some depois de tantos pedidos. */
	public static final int DICA_ATE;

	static {
		final JsonObject o = ler();
		for (String grupo : new String[] { "por_vez", "perto" })
			o.getAsJsonObject(grupo).entrySet().forEach(e -> POR_NIVEL.put(e.getKey(), quatro(e.getKey(), e.getValue().getAsJsonArray())));
		for (Map.Entry<String, JsonElement> e : o.entrySet())
			if (e.getValue().isJsonObject() && !POR_NIVEL.containsKey(e.getKey()))
				e.getValue().getAsJsonObject().entrySet().stream().filter(x -> x.getValue().isJsonPrimitive())
						.forEach(x -> SOLTOS.put(e.getKey() + "." + x.getKey(), x.getValue().getAsInt()));
			else if (e.getValue().isJsonPrimitive() && !e.getKey().startsWith("_"))
				SOLTOS.put(e.getKey(), e.getValue().getAsInt());
		ALCANCE = um("alcance.tecla");
		LONGE_DO_SERVICO = um("alcance.servico");
		DICA_ATE = um("dica_ate");
	}

	private Medidas() {}

	private static JsonObject ler() {
		try (InputStream in = Medidas.class.getResourceAsStream("/galetocraft_dados/companheiro.json")) {
			if (in == null)
				throw new IllegalStateException("companheiro.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo companheiro.json", e);
		}
	}

	private static int[] quatro(String nome, JsonArray a) {
		if (a.size() != Talentos.NIVEL_MAXIMO)
			throw new IllegalStateException("companheiro.json: " + nome + " precisa de " + Talentos.NIVEL_MAXIMO + " números");
		return a.asList().stream().mapToInt(JsonElement::getAsInt).toArray();
	}

	/** O número deste nível de talento: "arvore", "veio", "corredor", "obra", "colheita", "alforje", "carga", "rega", "faro", "fogo" ou "energia". */
	public static int de(String qual, int nivel) {
		return POR_NIVEL.get(qual)[Math.clamp(nivel, 1, Talentos.NIVEL_MAXIMO) - 1];
	}

	/** Um número que não depende do nível: "ticks.tora", "andar.perto", "faro"... */
	public static int um(String qual) {
		final Integer n = SOLTOS.get(qual);
		if (n == null)
			throw new IllegalStateException("companheiro.json: falta " + qual);
		return n;
	}
}
