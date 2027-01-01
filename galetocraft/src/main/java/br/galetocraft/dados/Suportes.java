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
	/** Regras extras dos golpes de ataque ({@code ataques.json}): poder condicional, efeitos depois do dano. */
	private final Map<String, JsonObject> ataques = new LinkedHashMap<>();

	public static synchronized Suportes get() {
		if (instancia == null)
			instancia = new Suportes();
		return instancia;
	}

	private Suportes() {
		ler("suportes.json", golpes);
		ler("ataques.json", ataques);
	}

	private static void ler(String arquivo, Map<String, JsonObject> destino) {
		try (InputStream in = Suportes.class.getResourceAsStream("/galetocraft_dados/" + arquivo)) {
			if (in == null)
				throw new IllegalStateException("galetocraft_dados/" + arquivo + " não encontrado");
			final JsonObject raiz = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : raiz.getAsJsonObject("golpes").entrySet())
				destino.put(e.getKey(), e.getValue().getAsJsonObject());
		} catch (java.io.IOException ex) {
			throw new IllegalStateException("erro lendo " + arquivo, ex);
		}
	}

	/** O efeito do golpe, ou null se ele não tiver efeito de suporte estruturado. */
	public JsonObject efeito(String golpeId) {
		return golpes.get(golpeId);
	}

	/** As regras extras do golpe de ataque, ou null. */
	public JsonObject ataque(String golpeId) {
		return ataques.get(golpeId);
	}

	/** O poder do golpe inteiro: o de cada acerto vezes quantos ele dá, com certeza, numa ação. */
	public int poderInteiro(String golpeId, Integer poder) {
		final JsonObject r = ataques.get(golpeId);
		return (poder == null ? 0 : poder) * (r != null && r.has("acertos") ? r.get("acertos").getAsInt() : 1);
	}

	public Map<String, JsonObject> todos() {
		return Collections.unmodifiableMap(golpes);
	}
}
