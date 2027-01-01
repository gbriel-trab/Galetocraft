package br.galetocraft.trabalho;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import org.jspecify.annotations.Nullable;

/**
 * Quem sabe trabalhar em quê: {@code galetocraft_dados/talentos.json}. A conta do ritmo é uma só no jogo inteiro (companheiro, base,
 * obra e vila): o nível do talento multiplica (nível 3 = três vezes o de nível 1) e cada nível do galeto soma 1%.
 */
public final class Talentos {
	public static final int NIVEL_MAXIMO = 4;

	private static final Map<String, Map<Talento, Integer>> TODOS = new HashMap<>();
	private static final Set<String> NOITE = new HashSet<>();
	private static final double POR_NIVEL;
	/** Depois de tantos serviços no mesmo trabalho, o galeto sobe um nível nele, uma vez só. */
	public static final int PARA_APRENDER;

	static {
		final JsonObject o = ler();
		o.getAsJsonObject("talentos").entrySet().forEach(e -> {
			final Map<Talento, Integer> m = new HashMap<>();
			e.getValue().getAsJsonObject().entrySet().forEach(t -> {
				final Talento qual = Talento.de(t.getKey());
				if (qual == null)
					throw new IllegalStateException("talentos.json: " + e.getKey() + " tem um trabalho que não existe: " + t.getKey());
				m.put(qual, Math.clamp(t.getValue().getAsInt(), 1, NIVEL_MAXIMO));
			});
			TODOS.put(e.getKey(), emOrdem(m));
		});
		o.getAsJsonArray("varam_a_noite").forEach(e -> NOITE.add(e.getAsString()));
		POR_NIVEL = o.get("ritmo_por_nivel_do_galeto").getAsDouble() / 100;
		PARA_APRENDER = o.get("servicos_para_aprender").getAsInt();
	}

	private Talentos() {}

	private static JsonObject ler() {
		try (InputStream in = Talentos.class.getResourceAsStream("/galetocraft_dados/talentos.json")) {
			if (in == null)
				throw new IllegalStateException("talentos.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo talentos.json", e);
		}
	}

	/** Do que ele sabe mais para o que sabe menos. */
	private static Map<Talento, Integer> emOrdem(Map<Talento, Integer> m) {
		final Map<Talento, Integer> r = new LinkedHashMap<>();
		m.entrySet().stream().sorted(Map.Entry.<Talento, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
				.forEach(e -> r.put(e.getKey(), e.getValue()));
		return Collections.unmodifiableMap(r);
	}

	/** Os talentos com que a espécie nasce, do melhor para o pior (vazio = não trabalha). */
	public static Map<Talento, Integer> de(String especie) {
		return TODOS.getOrDefault(especie, Map.of());
	}

	/** O nível com que a espécie nasce neste trabalho (0 = não sabe). */
	public static int nivel(String especie, Talento t) {
		return de(especie).getOrDefault(t, 0);
	}

	/** Os talentos deste galeto, contando o que ele aprendeu trabalhando. */
	public static Map<Talento, Integer> de(Guardado g) {
		final Map<Talento, Integer> m = new HashMap<>(de(g.especie()));
		m.replaceAll((t, n) -> nivel(g, t));
		return emOrdem(m);
	}

	/** O nível deste galeto neste trabalho (0 = não sabe). */
	public static int nivel(Guardado g, Talento t) {
		final int n = nivel(g.especie(), t);
		return n == 0 ? 0 : Math.min(NIVEL_MAXIMO, n + (aprendeu(g, t) ? 1 : 0));
	}

	/** O ofício em que ele já é mestre e ainda não fez a obra-prima dele (null = nenhum). */
	public static @Nullable Talento deveObraPrima(Guardado g) {
		for (Talento t : de(g).keySet())
			if (aprendeu(g, t) && !g.memoria().comObraPrima(t))
				return t;
		return null;
	}

	/** Já trabalhou o bastante para subir um nível neste trabalho? */
	public static boolean aprendeu(Guardado g, Talento t) {
		return nivel(g.especie(), t) > 0 && g.memoria().servicos(t) >= PARA_APRENDER;
	}

	/** Quantas vezes ele é mais rápido que um galeto de talento 1 e nível 0 (0 = não faz este trabalho). */
	public static double ritmo(Guardado g, Talento t) {
		return ritmo(nivel(g, t), g.individuo().nivel()) * (Jeito.de(g) == Jeito.LIGEIRO ? 1 + Toada.ligeiro() / 100.0 : 1);
	}

	public static double ritmo(int nivelDoTalento, int nivelDoGaleto) {
		return nivelDoTalento * (1 + POR_NIVEL * nivelDoGaleto);
	}

	/** Trabalha de dia e de noite? */
	public static boolean varaANoite(String especie) {
		return NOITE.contains(especie);
	}

	/** Quem destes sabe mais deste trabalho (null = ninguém sabe). Empate fica com o de nível mais alto. */
	public static @Nullable Guardado melhor(List<Guardado> entre, Talento t) {
		return entre.stream().filter(g -> nivel(g, t) > 0).max(Comparator.comparingDouble(g -> ritmo(g, t))).orElse(null);
	}
}
