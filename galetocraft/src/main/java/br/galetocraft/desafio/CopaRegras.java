package br.galetocraft.desafio;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Mote;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.RandomSource;

/**
 * Os números da Copa dos Espantalhos ({@code galetocraft_dados/copa.json}). Vale nos dois lados.
 *
 * @param semana  cada prêmio sai uma vez a cada tantos dias
 * @param guarda  de quantas pessoas o mundo lembra o Bando
 * @param motes   os que podem sair; cada Copa tem três diferentes
 * @param fases   como jogam os outros nas quartas, na semifinal e na final
 * @param premios as coisas de cada prêmio, e quantas ({@code prato}, {@code adereco} e {@code marmita} se decidem na hora)
 */
public record CopaRegras(int semana, int guarda, List<Mote> motes, List<Comandante> fases, Map<String, Map<String, Integer>> premios) {
	public static final CopaRegras N = ler();

	private static CopaRegras ler() {
		try (InputStream in = CopaRegras.class.getResourceAsStream("/galetocraft_dados/copa.json")) {
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			final Map<String, Map<String, Integer>> premios = new LinkedHashMap<>();
			o.getAsJsonObject("premios").entrySet().forEach(e -> {
				final Map<String, Integer> m = new LinkedHashMap<>();
				e.getValue().getAsJsonObject().entrySet().forEach(x -> m.put(x.getKey(), x.getValue().getAsInt()));
				premios.put(e.getKey(), Collections.unmodifiableMap(m));
			});
			return new CopaRegras(o.get("semana").getAsInt(), o.get("guarda").getAsInt(),
					o.getAsJsonArray("motes").asList().stream().map(m -> Mote.valueOf(m.getAsString().toUpperCase(Locale.ROOT))).toList(),
					o.getAsJsonArray("fases").asList().stream().map(JsonElement::getAsJsonObject).map(f -> new Comandante(f.get("suporte").getAsDouble(),
							f.get("trocas").getAsInt(), f.get("esperteza").getAsDouble())).toList(),
					Collections.unmodifiableMap(premios));
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo copa.json", e);
		}
	}

	/** Os três motes de uma Copa. */
	public List<Mote> sortearMotes(Random sorte) {
		final List<Mote> l = new ArrayList<>(motes);
		Collections.shuffle(l, sorte);
		return List.copyOf(l.subList(0, fases.size()));
	}

	/** O time de alguém da vila: três espécies diferentes da terra dele. O nível é o de quem luta contra ele, acertado na hora. */
	public static List<Guardado> time(List<String> daTerra, Random sorte) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final List<Especie> l = new ArrayList<>(daTerra.stream().distinct().map(d::especie).filter(Objects::nonNull).toList());
		Collections.shuffle(l, sorte);
		// numa terra de poucos galetos, o time se completa com os Caipiras de toda parte
		final List<Especie> comuns = new ArrayList<>(IntStream.rangeClosed(1, d.totalEspecies()).mapToObj(d::especie)
				.filter(e -> e != null && Regras.caipira(e.raridade()) && !l.contains(e)).toList());
		Collections.shuffle(comuns, sorte);
		return Mestres.galetos(Stream.concat(l.stream(), comuns.stream()).limit(3).toList(), 1, RandomSource.create(sorte.nextLong()));
	}

	/** Estes galetos, todos no mesmo nível. */
	public static List<Guardado> noNivel(List<Guardado> time, int nivel) {
		return time.stream().map(g -> {
			final Individuo i = g.individuo().copia();
			i.definirNivel(nivel);
			return new Guardado(g.id(), g.especie(), i, g.memoria());
		}).toList();
	}
}
