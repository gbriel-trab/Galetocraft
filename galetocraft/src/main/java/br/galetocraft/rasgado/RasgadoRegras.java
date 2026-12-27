package br.galetocraft.rasgado;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import br.galetocraft.mestre.Mestres;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/** Os números do mapa rasgado, de {@code galetocraft_dados/rasgado.json}. */
public record RasgadoRegras(int de, int ate, int longeDeVila, int folga, int ve, int balaio, int galista, int revoada, List<Tesouro> tesouros,
		Map<Jeito, List<String>> jeitos) {
	/**
	 * O que um baú guarda.
	 *
	 * @param id     o enfeite: o nome do bloco
	 * @param trofeu o desenho para o estandarte
	 * @param galeto a espécie de quem o enterrou, e assina o bilhete
	 * @param perto  os biomas parecidos com a terra dele
	 */
	public record Tesouro(String id, String trofeu, String galeto, List<String> perto) {}

	/** Como o cartógrafo pinta um chão. A ordem é a que vai para o papel (client/rasgado/Cartografo). */
	public enum Jeito {
		PAPEL, CAPIM, MATA, SELVA, PINHEIROS, SAVANA, DESERTO, BARRANCO, NEVE, BREJO, PRAIA, PEDRA, FLORES, COGUMELO
	}

	public static final RasgadoRegras N = ler();

	private static RasgadoRegras ler() {
		try (var r = new InputStreamReader(Objects.requireNonNull(RasgadoRegras.class.getResourceAsStream("/galetocraft_dados/rasgado.json")), StandardCharsets.UTF_8)) {
			final JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			final Map<Jeito, List<String>> jeitos = new java.util.LinkedHashMap<>();
			o.getAsJsonObject("jeitos").entrySet().forEach(e -> {
				jeitos.put(Jeito.valueOf(e.getKey().toUpperCase(java.util.Locale.ROOT)), textos(e.getValue()));
			});
			final List<Tesouro> tesouros = new ArrayList<>();
			o.getAsJsonArray("tesouros").forEach(e -> {
				final JsonObject t = e.getAsJsonObject();
				tesouros.add(new Tesouro(t.get("id").getAsString(), t.get("trofeu").getAsString(), t.get("galeto").getAsString(), textos(t.get("perto"))));
			});
			return new RasgadoRegras(o.get("de").getAsInt(), o.get("ate").getAsInt(), o.get("longe_de_vila").getAsInt(), o.get("folga").getAsInt(), o.get("ve").getAsInt(), o.get("balaio").getAsInt(),
					o.get("galista").getAsInt(), o.get("revoada").getAsInt(), List.copyOf(tesouros), jeitos);
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static List<String> textos(JsonElement lista) {
		final List<String> l = new ArrayList<>();
		lista.getAsJsonArray().forEach(b -> l.add(b.getAsString()));
		return List.copyOf(l);
	}

	Jeito jeito(Holder<Biome> bioma) {
		return jeito(l -> Mestres.combina(bioma, l));
	}

	Jeito jeito(Predicate<List<String>> esta) {
		return jeitos.entrySet().stream().filter(e -> esta.test(e.getValue())).map(Map.Entry::getKey).findFirst().orElse(Jeito.CAPIM);
	}
}
