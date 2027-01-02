package br.galetocraft.dados;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;

/**
 * O que cada golpe mostra na Rinha (resources/galetocraft_dados/efeitos.json, gerado por ferramentas/efeitos_golpes.py): uma
 * receita de gestos ("a garra desce", "o chão racha", "a brasa espalha") com a paleta do elemento e os sons. Os sinais são a mesma
 * coisa para o que não é golpe: estado, cura, clima, esquiva. Quem desenha é client/golpe.
 */
public final class Efeitos {
	/** Um gesto da receita: o nome, o que ele usa ("bico estoca") e as opções ("n:3"). */
	public record Gesto(String nome, List<String> coisas, Map<String, String> opcoes) {
		static Gesto de(String texto) {
			final String[] p = texto.trim().split("\\s+");
			final List<String> coisas = new ArrayList<>();
			final Map<String, String> opcoes = new LinkedHashMap<>();
			for (int i = 1; i < p.length; i++) {
				final int k = p[i].indexOf(':');
				if (k > 0)
					opcoes.put(p[i].substring(0, k), p[i].substring(k + 1));
				else
					coisas.add(p[i]);
			}
			return new Gesto(p[0], List.copyOf(coisas), Map.copyOf(opcoes));
		}

		public String coisa(int i, String padrao) {
			return i < coisas.size() ? coisas.get(i) : padrao;
		}

		public double numero(String opcao, double padrao) {
			final String v = opcoes.get(opcao);
			return v == null ? padrao : Double.parseDouble(v);
		}
	}

	/** Um som do próprio Minecraft: quando toca ("inicio", "voa", "bate" ou "depois"), qual, volume e tom. */
	public record Som(String quando, String qual, float volume, float tom) {}

	/**
	 * @param forca o tamanho do espetáculo: 0,85 num golpe fraquinho, 1,3 num dos mais fortes
	 * @param calmo os desenhos dele piscariam demais para quem é sensível à luz: trocam de quadro mais devagar e têm menos contraste
	 */
	public record Receita(String paleta, String miudo, double forca, List<Gesto> gestos, List<Som> sons, boolean calmo) {}

	private static final Efeitos TODOS = new Efeitos();
	private final Map<String, Receita> golpes = new LinkedHashMap<>(), sinais = new LinkedHashMap<>();
	private final Map<String, int[]> paletas = new LinkedHashMap<>();
	private final Map<String, String> familias = new LinkedHashMap<>();
	private final Map<String, double[]> bicos = new LinkedHashMap<>();

	public static Efeitos get() {
		return TODOS;
	}

	private Efeitos() {
		try (InputStream in = Efeitos.class.getResourceAsStream("/galetocraft_dados/efeitos.json")) {
			if (in == null)
				throw new IllegalStateException("efeitos.json ausente");
			final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			o.getAsJsonObject("paletas").entrySet().forEach(e -> paletas.put(e.getKey(), java.util.Arrays.stream(e.getValue().getAsString().split(" ")).mapToInt(c -> Integer.parseInt(c.substring(1), 16)).toArray()));
			o.getAsJsonObject("familias").entrySet().forEach(e -> familias.put(e.getKey(), e.getValue().getAsString()));
			o.getAsJsonObject("bicos").entrySet().forEach(e -> bicos.put(e.getKey(),
					new double[] { e.getValue().getAsJsonArray().get(0).getAsDouble(), e.getValue().getAsJsonArray().get(1).getAsDouble() }));
			ler(o.getAsJsonObject("golpes"), golpes);
			ler(o.getAsJsonObject("sinais"), sinais);
		} catch (IOException e) {
			throw new IllegalStateException("erro lendo efeitos.json", e);
		}
	}

	private static void ler(JsonObject de, Map<String, Receita> para) {
		for (Map.Entry<String, JsonElement> e : de.entrySet()) {
			final JsonObject o = e.getValue().getAsJsonObject();
			final List<Gesto> gestos = new ArrayList<>();
			o.getAsJsonArray("g").forEach(g -> gestos.add(Gesto.de(g.getAsString())));
			final List<Som> sons = new ArrayList<>();
			for (JsonElement s : o.getAsJsonArray("s")) {
				final JsonArray a = s.getAsJsonArray();
				sons.add(new Som(a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsFloat(), a.get(3).getAsFloat()));
			}
			para.put(e.getKey(), new Receita(o.get("p").getAsString(), o.get("m").getAsString(), o.get("f").getAsDouble(), List.copyOf(gestos), List.copyOf(sons), o.has("calmo")));
		}
	}

	/** A receita de um golpe ("G001") ou de um sinal ("sinal:chamusca"); null se não existir. */
	public @Nullable Receita de(String qual) {
		return qual.startsWith("sinal:") ? sinais.get(qual.substring(6)) : golpes.get(qual);
	}

	public Map<String, Receita> golpes() {
		return golpes;
	}

	public Map<String, Receita> sinais() {
		return sinais;
	}

	/** As cinco cores desta paleta, do escuro ao brilho, e as cinco da que anda com ela (a fumaça do fogo, a terra da raiz). */
	public int[] paleta(String nome) {
		final int[] p = paletas.get(nome);
		if (p == null)
			throw new IllegalArgumentException("paleta que não existe: " + nome);
		return p;
	}

	/** De que matéria esta paleta é feita: fogo, agua, planta, terra, ar, som, eletrico, gelo, escuridao, veneno, neutro ou luz. */
	public String familia(String paleta) {
		return familias.getOrDefault(paleta, "neutro");
	}

	public Map<String, int[]> paletas() {
		return paletas;
	}

	/** Onde fica a ponta do bico de cada espécie, em frações da altura dela: para cima e para a frente. */
	public double[] bico(String especie) {
		return bicos.getOrDefault(especie, new double[] { 0.6, 0.3 });
	}
}
