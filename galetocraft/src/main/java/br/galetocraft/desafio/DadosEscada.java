package br.galetocraft.desafio;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.rinha.Comandante;

/** O quanto cada degrau da escada aperta, de galetocraft_dados/escada.json (escrito à mão: para mudar, é só mudar lá). */
final class DadosEscada {
	/**
	 * Um trecho da escada: vale de {@code degrau} até o próximo trecho.
	 *
	 * @param raridades peso de cada raridade no sorteio do trio
	 * @param coringa   chance de o trio se cobrir
	 * @param tempera   pontos de Têmpera no melhor atributo de cada galeto do trio
	 */
	record Trecho(int degrau, Map<String, Double> raridades, double coringa, Comandante comandante, int tempera) {}

	private static List<Trecho> trechos;

	private DadosEscada() {}

	/** O trecho em que fica este degrau (1 = o primeiro). */
	static Trecho de(int degrau) {
		if (trechos == null)
			trechos = ler();
		Trecho qual = trechos.get(0);
		for (Trecho t : trechos)
			if (t.degrau() <= degrau)
				qual = t;
		return qual;
	}

	private static List<Trecho> ler() {
		try (InputStream in = DadosEscada.class.getResourceAsStream("/galetocraft_dados/escada.json")) {
			if (in == null)
				throw new IllegalStateException("escada.json ausente");
			final List<Trecho> l = new ArrayList<>();
			JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("trechos").forEach(e -> {
				final JsonObject o = e.getAsJsonObject();
				final Map<String, Double> raridades = new LinkedHashMap<>();
				o.getAsJsonObject("raridades").entrySet().forEach(r -> raridades.put(r.getKey(), r.getValue().getAsDouble()));
				l.add(new Trecho(o.get("degrau").getAsInt(), raridades, o.get("coringa").getAsDouble(),
						new Comandante(o.get("suporte").getAsDouble(), o.get("trocas").getAsInt(), o.get("esperteza").getAsDouble()), o.get("tempera").getAsInt()));
			});
			l.sort(Comparator.comparingInt(Trecho::degrau));
			return List.copyOf(l);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo escada.json", e);
		}
	}
}
