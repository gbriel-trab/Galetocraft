package br.galetocraft.dados;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * O que o corpo faz em cada golpe (resources/galetocraft_dados/gestos.json, gerado por ferramentas/animacao/mestre/golpes.py):
 * bicada, esporada, asada, sopro, canto... Os gestos "golpe_" batem no tick {@link #BATE_GOLPE} e os "apoio_" acendem no
 * {@link #BATE_APOIO}. Toda espécie tem os gestos dos golpes que ela aprende e mais quatro de reserva.
 */
public final class GestosDoCorpo {
	public static final int BATE_GOLPE = 22, BATE_APOIO = 16;
	private static final Map<String, String> GESTO = new LinkedHashMap<>();
	private static final Set<String> PERTO = ler();

	private GestosDoCorpo() {}

	/** O clipe que esta espécie toca neste golpe. */
	public static String de(String especie, String golpe, boolean ofensivo) {
		final String gesto = GESTO.get(golpe);
		return gesto != null && Animacoes.de(especie).tem(gesto) ? gesto : ofensivo ? "golpe_corpo" : "apoio_forca";
	}

	/** Em que tick do clipe o golpe bate. */
	public static int bate(String gesto) {
		return gesto.startsWith("golpe_") ? BATE_GOLPE : BATE_APOIO;
	}

	/** Golpe de contato: ele vai até o adversário e volta. */
	public static boolean avanca(String gesto) {
		return PERTO.contains(gesto);
	}

	public static Map<String, String> todos() {
		return Map.copyOf(GESTO);
	}

	private static Set<String> ler() {
		try (InputStream in = GestosDoCorpo.class.getResourceAsStream("/galetocraft_dados/gestos.json")) {
			if (in == null)
				throw new IllegalStateException("gestos.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			o.getAsJsonObject("golpes").entrySet().forEach(e -> GESTO.put(e.getKey(), e.getValue().getAsString()));
			return o.getAsJsonArray("perto").asList().stream().map(e -> e.getAsString()).collect(Collectors.toUnmodifiableSet());
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo gestos.json", e);
		}
	}
}
