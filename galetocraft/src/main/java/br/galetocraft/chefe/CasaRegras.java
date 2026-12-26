package br.galetocraft.chefe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Os números da casa que não estava ali ontem ({@code galetocraft_dados/casa.json}; lá está o que cada um quer dizer). */
public record CasaRegras(List<String> biomas, int noites, int galetos, int perto, int longe, double chance, int umaDaOutra, int nivelDaCaptura, int naVilaPerto, int naVilaLonge) {
	public static final CasaRegras N = ler();
	/** Quem ela é. */
	public static final String ESPECIE = "cabacoco";

	private static CasaRegras ler() {
		try (InputStream in = CasaRegras.class.getResourceAsStream("/galetocraft_dados/casa.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			return new CasaRegras(o.getAsJsonArray("biomas").asList().stream().map(JsonElement::getAsString).toList(), o.get("noites").getAsInt(), o.get("galetos").getAsInt(),
					o.get("perto").getAsInt(), o.get("longe").getAsInt(), o.get("chance").getAsDouble(), o.get("uma_da_outra").getAsInt(), o.get("nivel_da_captura").getAsInt(),
					o.get("na_vila_perto").getAsInt(), o.get("na_vila_longe").getAsInt());
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo casa.json", e);
		}
	}

	/** O nível dela é o do meio de quem vai lutar. */
	public static int nivel(List<EquipeTreinador.Guardado> vao) {
		return (int) Math.round(vao.stream().mapToInt(g -> g.individuo().nivel()).average().orElse(1));
	}
}
