package br.galetocraft.estreia;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import net.minecraft.util.RandomSource;

/** Quem vem na estreia e com que força, lido uma vez de resources/galetocraft_dados/estreia.json. */
public record Elenco(Map<String, String> desafiantes, double vigor, double forca, double cansado, int esperaEscolha, int esperaEntrada) {
	private static final Elenco VALORES = ler();
	/** A raridade dos Caipiras no banco. */
	private static final String CAIPIRA = "Comum";

	public static Elenco get() {
		return VALORES;
	}

	/** O nível do desafiante: um a menos que o inicial, sem passar do chão. */
	public static int nivel(int doInicial) {
		return Math.max(1, doInicial - 1);
	}

	/** Quem desafia este inicial. A primeira forma e a adulta dela têm o mesmo desafiante. */
	public Especie atrevido(String inicial) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final Especie e = d.especie(inicial);
		return d.especie(desafiantes.getOrDefault(e != null && e.primeiraForma() ? e.formaAdulta() : inicial, desafiantes.values().iterator().next()));
	}

	/** Os três que chegam para quem tem este inicial, todos diferentes; o primeiro é o mais atrevido. */
	public List<Especie> sortear(String inicial, RandomSource rnd) {
		final List<Especie> caipiras = new ArrayList<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (CAIPIRA.equals(e.raridade()))
				caipiras.add(e);
		for (int i = caipiras.size(); i > 1; i--)
			Collections.swap(caipiras, i - 1, rnd.nextInt(i));
		final Especie atrevido = atrevido(inicial);
		caipiras.remove(atrevido);
		caipiras.add(0, atrevido);
		return List.copyOf(caipiras.subList(0, 3));
	}

	private static Elenco ler() {
		try (InputStream in = Elenco.class.getResourceAsStream("/galetocraft_dados/estreia.json")) {
			if (in == null)
				throw new IllegalStateException("estreia.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, String> quem = new HashMap<>();
			o.getAsJsonObject("desafiante").entrySet().forEach(e -> quem.put(e.getKey(), e.getValue().getAsString()));
			return new Elenco(Map.copyOf(quem), o.get("vigor").getAsDouble(), o.get("forca").getAsDouble(), o.get("cansado").getAsDouble(), o.get("espera_escolha").getAsInt(),
					o.get("espera_entrada").getAsInt());
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo estreia.json", e);
		}
	}
}
