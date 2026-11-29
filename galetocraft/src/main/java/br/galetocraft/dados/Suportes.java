package br.galetocraft.dados;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Efeito estruturado de cada golpe de suporte ({@code galetocraft_dados/suportes.json}, gerado por
 * ferramentas/exportar_suportes.py a partir dos textos do banco vigente). Cada entrada tem "exige" (condição para
 * usar), "efeitos" (lista aplicada em ordem pelo motor da Rinha) e, quando parte do texto ainda não existe no jogo,
 * "falta".
 */
public final class Suportes {
	private static Suportes instancia;
	private final Map<String, JsonObject> golpes = new LinkedHashMap<>();

	public static synchronized Suportes get() {
		if (instancia == null)
			instancia = new Suportes();
		return instancia;
	}

	private Suportes() {
		try (InputStream in = Suportes.class.getResourceAsStream("/galetocraft_dados/suportes.json")) {
			if (in == null)
				throw new IllegalStateException("galetocraft_dados/suportes.json não encontrado");
			final JsonObject raiz = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : raiz.getAsJsonObject("golpes").entrySet())
				golpes.put(e.getKey(), e.getValue().getAsJsonObject());
		} catch (java.io.IOException ex) {
			throw new IllegalStateException("erro lendo suportes.json", ex);
		}
	}

	/** O efeito do golpe, ou null se ele não tiver efeito de suporte estruturado. */
	public JsonObject efeito(String golpeId) {
		return golpes.get(golpeId);
	}

	public Map<String, JsonObject> todos() {
		return Collections.unmodifiableMap(golpes);
	}
}
