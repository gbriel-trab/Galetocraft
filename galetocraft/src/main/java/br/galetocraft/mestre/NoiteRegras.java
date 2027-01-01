package br.galetocraft.mestre;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/**
 * Os números da Noite dos Mestres ({@code galetocraft_dados/noite_dos_mestres.json}): o nível de todos, as horas em que eles
 * chegam e os trios que cada Mestre pode trazer, com os golpes de cada galeto.
 */
public record NoiteRegras(int nivel, int lutas, int chegamDe, int chegamAte, int longe, int perto, int paciencia,
		Map<String, List<List<String>>> trios, Map<String, List<String>> golpes, Set<String> versosPorAprovar) {
	private static NoiteRegras lidas;

	public static NoiteRegras get() {
		if (lidas == null)
			try (InputStream in = NoiteRegras.class.getResourceAsStream("/galetocraft_dados/noite_dos_mestres.json")) {
				final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				final Map<String, List<List<String>>> trios = new HashMap<>();
				o.getAsJsonObject("trios").entrySet().forEach(e -> {
					final List<List<String>> l = new ArrayList<>();
					e.getValue().getAsJsonArray().forEach(t -> l.add(textos(t)));
					trios.put(e.getKey(), List.copyOf(l));
				});
				final Map<String, List<String>> golpes = new HashMap<>();
				o.getAsJsonObject("golpes").entrySet().forEach(e -> golpes.put(e.getKey(), textos(e.getValue())));
				lidas = new NoiteRegras(o.get("nivel").getAsInt(), o.get("lutas").getAsInt(), o.getAsJsonArray("chegam_das").get(0).getAsInt(),
						o.getAsJsonArray("chegam_das").get(1).getAsInt(), o.get("longe").getAsInt(), o.get("perto_do_combinado").getAsInt(),
						o.get("paciencia").getAsInt(), Map.copyOf(trios), Map.copyOf(golpes), Set.copyOf(textos(o.get("versos_por_aprovar"))));
			} catch (Exception e) {
				throw new IllegalStateException("Erro lendo noite_dos_mestres.json", e);
			}
		return lidas;
	}

	private static List<String> textos(JsonElement lista) {
		return lista.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList();
	}

	/** Um dos trios deste Mestre, pronto para lutar. */
	public List<EquipeTreinador.Guardado> trio(String mestre, RandomSource rnd) {
		final List<List<String>> l = trios.get(mestre);
		return l.get(rnd.nextInt(l.size())).stream().map(e -> galeto(e, rnd)).toList();
	}

	/** Um galeto de Mestre: no nível da noite e com os golpes certos. */
	public EquipeTreinador.Guardado galeto(String especie, RandomSource rnd) {
		return galeto(especie, nivel, golpes.getOrDefault(especie, List.of()), rnd);
	}

	/** Um galeto deste nível com estes golpes, também os que só um Mestre ensina. */
	public static EquipeTreinador.Guardado galeto(String especie, int nivel, List<String> leva, RandomSource rnd) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		final Individuo i = Individuo.novo(e, rnd, nivel);
		Aprendizado.get().porMestre(e.numero()).stream().map(Aprendizado.Item::id).filter(leva::contains).forEach(i::aprenderComMestre);
		i.escolherGolpes(leva);
		return new EquipeTreinador.Guardado(UUID.randomUUID(), e.id(), i);
	}

	/** Esta estrofe do cordel ("luta.braseiro", "meio.2") já pode entrar no livro? */
	boolean vale(String estrofe) {
		return !versosPorAprovar.contains(estrofe);
	}

	// ---- a que noite pertence esta hora

	/**
	 * O número da noite em curso ou da próxima a chegar. Vira quando já não dá tempo de eles virem: quem chama de madrugada
	 * está chamando para a noite seguinte.
	 */
	public long noite(long hora) {
		return Math.floorDiv(hora + 24000 - chegamAte, 24000L);
	}

	/** Já dá para eles chegarem a esta hora? */
	public boolean escuro(long hora) {
		final long h = Math.floorMod(hora, 24000L);
		return h >= chegamDe && h < chegamAte;
	}
}
