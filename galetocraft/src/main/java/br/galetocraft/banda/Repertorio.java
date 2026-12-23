package br.galetocraft.banda;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Os toques da bandinha e as frases de fecho, lidos uma vez de resources/galetocraft_dados/banda.json. */
public final class Repertorio {
	/** Um toque com os dois jeitos de acabar. */
	public record Musica(Toque toque, Toque vitoria, Toque derrota) {}

	private static final List<Musica> MUSICAS = ler();

	private Repertorio() {}

	public static List<Musica> musicas() {
		return MUSICAS;
	}

	private static List<Musica> ler() {
		try (InputStream in = Repertorio.class.getResourceAsStream("/galetocraft_dados/banda.json")) {
			if (in == null)
				throw new IllegalStateException("banda.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final JsonObject volume = o.getAsJsonObject("volume"), fechos = o.getAsJsonObject("fechos");
			final List<Musica> l = new ArrayList<>();
			for (var t : o.getAsJsonArray("toques")) {
				final Toque toque = Toque.ler(t.getAsJsonObject(), volume);
				l.add(new Musica(toque, toque.fecho("vitória", fechos.getAsJsonObject("vitoria"), volume),
						toque.fecho("derrota", fechos.getAsJsonObject("derrota"), volume)));
			}
			return List.copyOf(l);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo banda.json", e);
		}
	}
}
