package br.galetocraft.dados;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Como cada espécie aprende os golpes (grade oficial v1261 do banco, exportada por
 * {@code ferramentas/exportar_aprendizado.py}): por nível (com o nível de cada golpe) ou em treino com um Mestre
 * Elemental. Pela regra oficial, qualquer um dos 7 Mestres ensina qualquer golpe compartilhado; a especialidade do
 * Mestre é identidade (usada aqui só para indicar o especialista). Hereditários não entram no treino.
 */
public final class Aprendizado {
	/** Um golpe da grade de uma espécie. {@code nivel} = 0 nos golpes de Mestre. */
	public record Item(String id, String nome, boolean porMestre, int nivel, Elemento elemento, String categoria, Integer poder,
			Integer energia, String descricao, boolean exclusivo) {}

	public record Mestre(String nome, String titulo, String elemento) {}

	private static Aprendizado instancia;

	private final Map<Integer, List<Item>> porEspecie = new HashMap<>();
	private final List<Mestre> mestres = new ArrayList<>();

	public static synchronized Aprendizado get() {
		if (instancia == null)
			instancia = new Aprendizado();
		return instancia;
	}

	private Aprendizado() {
		try (InputStream in = Aprendizado.class.getResourceAsStream("/galetocraft_dados/aprendizado.json")) {
			if (in == null)
				return;
			final JsonObject raiz = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : raiz.getAsJsonArray("mestres")) {
				final JsonObject m = e.getAsJsonObject();
				mestres.add(new Mestre(m.get("nome").getAsString(), m.get("titulo").getAsString(), m.get("elemento").getAsString()));
			}
			for (Map.Entry<String, JsonElement> esp : raiz.getAsJsonObject("especies").entrySet()) {
				final List<Item> lista = new ArrayList<>();
				for (JsonElement e : esp.getValue().getAsJsonArray()) {
					final JsonObject o = e.getAsJsonObject();
					final boolean mestre = "mestre".equals(o.get("metodo").getAsString());
					lista.add(new Item(o.get("id").getAsString(), o.get("nome").getAsString(), mestre,
							mestre || !o.has("nivel") ? 0 : o.get("nivel").getAsInt(), Elemento.deNome(texto(o, "elemento")),
							texto(o, "categoria"), inteiro(o, "poder"), inteiro(o, "energia"), texto(o, "descricao"),
							o.has("exclusivo") && o.get("exclusivo").getAsBoolean()));
				}
				porEspecie.put(Integer.parseInt(esp.getKey()), lista);
			}
		} catch (Exception e) {
			throw new IllegalStateException("Falha ao ler aprendizado.json", e);
		}
	}

	private static String texto(JsonObject o, String chave) {
		return o.has(chave) && !o.get(chave).isJsonNull() ? o.get(chave).getAsString() : null;
	}

	private static Integer inteiro(JsonObject o, String chave) {
		return o.has(chave) && !o.get(chave).isJsonNull() ? o.get(chave).getAsInt() : null;
	}

	/** A espécie tem grade de aprendizado no banco? (hoje: #001–#012) */
	public boolean temGrade(int especie) {
		return porEspecie.containsKey(especie);
	}

	/** Golpes aprendidos subindo de nível, em ordem de nível. */
	public List<Item> porNivel(int especie) {
		return porEspecie.getOrDefault(especie, List.of()).stream().filter(i -> !i.porMestre())
				.sorted(Comparator.comparingInt(Item::nivel).thenComparing(Item::nome)).toList();
	}

	/** Golpes ensinados em treino com Mestre Elemental, em ordem alfabética. */
	public List<Item> porMestre(int especie) {
		return porEspecie.getOrDefault(especie, List.of()).stream().filter(Item::porMestre).sorted(Comparator.comparing(Item::nome)).toList();
	}

	public List<Mestre> mestres() {
		return mestres;
	}

	/** O Mestre especialista no elemento do golpe (Neutro/sem elemento → Mestre Terreiro). */
	public Mestre especialista(Elemento e) {
		for (Mestre m : mestres)
			if (e != null && e != Elemento.NEUTRO && m.elemento().startsWith(e.nome))
				return m;
		for (Mestre m : mestres)
			if (m.elemento().startsWith("Neutro"))
				return m;
		return null;
	}
}
