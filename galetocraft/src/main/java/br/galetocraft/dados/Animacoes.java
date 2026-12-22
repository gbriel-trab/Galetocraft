package br.galetocraft.dados;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Os clipes de animação de cada espécie (resources/galetocraft_dados/animacoes.json, gerado por
 * ferramentas/integrar_aprovados.py a partir dos arquivos de animação): nome → duração em ticks, e a velocidade de chão
 * em que o pé não patina no andar e no correr. O jogo só dispara um clipe que está aqui.
 */
public final class Animacoes {
	/**
	 * @param clipes nome do clipe ("walk", "canto"...) → duração em ticks
	 * @param andar  velocidade (blocos/s) em que o "walk" combina com o chão; 0 = a espécie paira (sem pernas)
	 * @param correr o mesmo para a "corrida"
	 */
	public record Ficha(Map<String, Integer> clipes, double andar, double correr) {
		public boolean tem(String clipe) {
			return clipes.containsKey(clipe);
		}

		/** Duração em ticks (0 se a espécie não tem o clipe). */
		public int ticks(String clipe) {
			return clipes.getOrDefault(clipe, 0);
		}
	}

	private static final Ficha VAZIA = new Ficha(Map.of(), 0, 0);
	private static final Map<String, Ficha> FICHAS = ler();

	private Animacoes() {}

	/** Os clipes de uma espécie pelo id ("pirococo"); vazio se ela não estiver no arquivo. */
	public static Ficha de(String especie) {
		return FICHAS.getOrDefault(especie, VAZIA);
	}

	private static Map<String, Ficha> ler() {
		final Map<String, Ficha> fichas = new LinkedHashMap<>();
		try (InputStream in = Animacoes.class.getResourceAsStream("/galetocraft_dados/animacoes.json")) {
			if (in == null)
				throw new IllegalStateException("animacoes.json ausente");
			final JsonObject especies = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
					.getAsJsonObject("especies");
			for (Map.Entry<String, JsonElement> e : especies.entrySet()) {
				final JsonObject o = e.getValue().getAsJsonObject();
				final Map<String, Integer> clipes = new LinkedHashMap<>();
				o.getAsJsonObject("clipes").entrySet().forEach(c -> clipes.put(c.getKey(), c.getValue().getAsInt()));
				fichas.put(e.getKey(), new Ficha(Map.copyOf(clipes), numero(o, "andar"), numero(o, "correr")));
			}
			return Map.copyOf(fichas);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo animacoes.json", e);
		}
	}

	private static double numero(JsonObject o, String chave) {
		return o.has(chave) && !o.get(chave).isJsonNull() ? o.get(chave).getAsDouble() : 0;
	}
}
