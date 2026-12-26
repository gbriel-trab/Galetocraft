package br.galetocraft.evento;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Plano;
import br.galetocraft.vila.Povos;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** Os números de "Sumiu o milho!" (galetocraft_dados/trio.json). */
public record TrioRegras(List<String> galetos, Comandante comandante, double[] trilha, double grao, double chamaA, double reparaA, Map<String, Celeiro> celeiros, int[] pratos) {
	/**
	 * O que uma vila guarda.
	 *
	 * @param cor   a do grão, em 0xRRGGBB
	 * @param prato com que ela agradece, "" = o prato do povo dela
	 */
	public record Celeiro(int cor, String prato) {}

	public static final TrioRegras N = ler();

	private static TrioRegras ler() {
		try (InputStream in = TrioRegras.class.getResourceAsStream("/galetocraft_dados/trio.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final JsonArray trilha = o.getAsJsonArray("trilha"), pratos = o.getAsJsonArray("pratos"), comanda = o.getAsJsonArray("comanda");
			return new TrioRegras(o.getAsJsonArray("galetos").asList().stream().map(JsonElement::getAsString).toList(),
					new Comandante(comanda.get(0).getAsDouble(), comanda.get(1).getAsInt(), comanda.get(2).getAsDouble()),
					new double[] { trilha.get(0).getAsDouble(), trilha.get(1).getAsDouble() }, o.get("grao").getAsDouble(), o.get("chama_a").getAsDouble(), o.get("repara_a").getAsDouble(),
					o.getAsJsonObject("celeiros").entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> {
						final JsonObject c = e.getValue().getAsJsonObject();
						return new Celeiro(Integer.parseInt(c.get("cor").getAsString().substring(1), 16), c.has("prato") ? c.get("prato").getAsString() : "");
					})), new int[] { pratos.get(0).getAsInt(), pratos.get(1).getAsInt() });
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo trio.json", e);
		}
	}

	/** Os três deles para esta luta. No plano da fantasia, são das mesmas espécies que os três de quem luta. */
	public List<Guardado> time(@Nullable Plano plano, List<Especie> seus, int nivel, RandomSource rnd) {
		return Mestres.galetos(plano == Plano.FANTASIA ? seus : galetos.stream().map(DadosGaletocraft.get()::especie).toList(), nivel, rnd);
	}

	/** Com que uma vila deste estilo agradece. */
	public String prato(String estilo) {
		final String dela = celeiros.get(estilo).prato();
		return dela.isEmpty() ? Povos.de(estilo).prato().id() : dela;
	}
}
