package br.galetocraft.dados;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Dados de jogo exportados do banco vigente por ferramentas/exportar_dados_jogo.py
 * (resources/galetocraft_dados/*.json). Carregados uma vez, só leitura.
 */
public final class DadosGaletocraft {
	private static final String PASTA = "/galetocraft_dados/";
	private static DadosGaletocraft instancia;

	private final Map<String, Especie> porId = new LinkedHashMap<>();
	private final Map<Integer, Especie> porNumero = new HashMap<>();
	private final Map<Integer, List<Golpe>> golpes = new HashMap<>();
	private final Map<String, String> descricaoEstados = new HashMap<>();
	private final Map<Elemento, EnumMap<Elemento, Double>> matriz = new EnumMap<>(Elemento.class);
	private final EnumMap<Elemento, Double> eficaciaQuetzalcoco = new EnumMap<>(Elemento.class);
	/** índice = nível (1..100) */
	private final int[] fatorNumerador = new int[101];
	private final int[] fatorDenominador = new int[101];
	private final long[] xpTotal = new long[101];
	private final double[] fatorForcaPena = new double[6];
	private final long[] xpTotalPena = new long[6];
	private final Map<String, Integer> xpBaseRaridade = new HashMap<>();
	private int xpPorNivelAlvo = 2;
	private final Map<String, Double> xpRinhaRaridade = new HashMap<>();
	private final Map<String, Double> xpRinhaModalidade = new HashMap<>();
	private final Map<String, Double> fatorRaridadeCaptura = new HashMap<>();
	private double divisorNivelCaptura = 60.0;
	private double alcanceCaptura = 12.0;

	public static synchronized DadosGaletocraft get() {
		if (instancia == null)
			instancia = new DadosGaletocraft();
		return instancia;
	}

	private DadosGaletocraft() {
		lerEspecies(ler("especies.json"));
		lerElementos(ler("elementos.json"));
		lerProgressao(ler("progressao.json"));
		lerGolpes(ler("golpes.json"));
		lerCaptura(ler("captura.json"));
	}

	// ---------------------------------------------------------------- consultas

	public Especie especie(String id) {
		return porId.get(id);
	}

	public Especie especie(int numero) {
		return porNumero.get(numero);
	}

	public Iterable<Especie> especies() {
		return Collections.unmodifiableCollection(porId.values());
	}

	public int totalEspecies() {
		return porId.size();
	}

	public List<Golpe> golpes(int especie) {
		return golpes.getOrDefault(especie, List.of());
	}

	/** Multiplicador da matriz para um elemento de ataque contra UM elemento de defesa (Neutro = 1). */
	public double multiplicador(Elemento ataque, Elemento defesa) {
		if (ataque == null || defesa == null || ataque == Elemento.NEUTRO || defesa == Elemento.NEUTRO)
			return 1.0;
		final Map<Elemento, Double> linha = matriz.get(ataque);
		if (linha == null)
			return 1.0;
		return linha.getOrDefault(defesa, 1.0);
	}

	/** Eficácia final recebida pelo #023 (3 elementos), fixada pela norma do Nexo; null para outros elementos. */
	public Double eficaciaQuetzalcoco(Elemento ataque) {
		return eficaciaQuetzalcoco.get(ataque);
	}

	public int fatorNumerador(int nivel) {
		return fatorNumerador[Regras.limitarNivel(nivel)];
	}

	public int fatorDenominador(int nivel) {
		return fatorDenominador[Regras.limitarNivel(nivel)];
	}

	/** XP total mínima para estar no nível (T(N), v1260). */
	public long xpTotal(int nivel) {
		return xpTotal[Regras.limitarNivel(nivel)];
	}

	public double fatorForcaPena(int nivelPena) {
		return fatorForcaPena[Math.max(1, Math.min(5, nivelPena))];
	}

	/** XP acumulada para a Pena chegar ao nível (0 / 1000 / 4000 / 11000 / 26000). */
	public long xpTotalPena(int nivelPena) {
		return xpTotalPena[Math.max(1, Math.min(5, nivelPena))];
	}

	public int xpBaseRaridade(String raridade) {
		return xpBaseRaridade.getOrDefault(raridade, 15);
	}

	public int xpPorNivelAlvo() {
		return xpPorNivelAlvo;
	}

	/** M_raridade da XP de Rinha (v1260). */
	public double xpRinhaRaridade(String raridade) {
		return xpRinhaRaridade.getOrDefault(raridade, 1.0);
	}

	/** M_modo da XP de Rinha ("PvE_selvagem" = 1, "PvP_valido" = 0,75). */
	public double xpRinhaModalidade(String modalidade) {
		return xpRinhaModalidade.getOrDefault(modalidade, 1.0);
	}

	public double fatorRaridadeCaptura(String raridade) {
		return fatorRaridadeCaptura.getOrDefault(raridade, 1.0);
	}

	public double divisorNivelCaptura() {
		return divisorNivelCaptura;
	}

	public double alcanceCaptura() {
		return alcanceCaptura;
	}

	// ---------------------------------------------------------------- leitura

	private static JsonObject ler(String arquivo) {
		try (InputStream in = DadosGaletocraft.class.getResourceAsStream(PASTA + arquivo)) {
			if (in == null)
				throw new IllegalStateException("Dados do Galetocraft ausentes: " + PASTA + arquivo
						+ " (rode ferramentas/exportar_dados_jogo.py)");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo " + arquivo, e);
		}
	}

	private static String texto(JsonObject o, String chave) {
		final JsonElement e = o.get(chave);
		return e == null || e.isJsonNull() ? null : e.getAsString();
	}

	private static Integer inteiro(JsonObject o, String chave) {
		final JsonElement e = o.get(chave);
		return e == null || e.isJsonNull() ? null : (int) Math.round(e.getAsDouble());
	}

	private static Habito habito(JsonElement el) {
		if (el == null || el.isJsonNull())
			return null;
		final List<Habito.Regra> regras = new ArrayList<>();
		for (JsonElement r : el.getAsJsonObject().getAsJsonArray("regras")) {
			final JsonObject o = r.getAsJsonObject();
			final List<String> golpes = new ArrayList<>();
			if (o.has("golpes"))
				o.getAsJsonArray("golpes").forEach(g -> golpes.add(g.getAsString()));
			regras.add(new Habito.Regra(o.has("se") ? o.getAsJsonObject("se") : null, List.copyOf(golpes), texto(o, "usa")));
		}
		return new Habito(texto(el.getAsJsonObject(), "texto"), List.copyOf(regras));
	}

	private void lerEspecies(JsonObject raiz) {
		for (JsonElement el : raiz.getAsJsonArray("especies")) {
			final JsonObject o = el.getAsJsonObject();
			final List<Elemento> elementos = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("elementos"))
				elementos.add(Elemento.deNome(e.getAsString()));
			final EnumMap<Atributo, Integer> atributos = new EnumMap<>(Atributo.class);
			final JsonObject a = o.getAsJsonObject("atributos_nivel_50");
			for (Atributo at : Atributo.values())
				atributos.put(at, inteiro(a, at.chave));
			final JsonElement peso = o.get("peso_kg");
			final Especie esp = new Especie(o.get("numero").getAsInt(), texto(o, "id"), texto(o, "nome"),
					texto(o, "raridade"), List.copyOf(elementos), atributos,
					peso == null || peso.isJsonNull() ? 0 : peso.getAsDouble(), texto(o, "passiva"),
					texto(o, "ala_principal"), texto(o, "ala_secundaria"), o.get("probabilidade_macho").getAsDouble(),
					Nomes.texto(texto(o, "passiva_descricao")), habito(o.get("habito")));
			porId.put(esp.id(), esp);
			porNumero.put(esp.numero(), esp);
		}
	}

	private void lerElementos(JsonObject raiz) {
		final JsonObject m = raiz.getAsJsonObject("matriz");
		for (String atk : m.keySet()) {
			final Elemento a = Elemento.deNome(atk);
			final EnumMap<Elemento, Double> linha = new EnumMap<>(Elemento.class);
			final JsonObject l = m.getAsJsonObject(atk);
			for (String dfn : l.keySet())
				linha.put(Elemento.deNome(dfn), l.get(dfn).getAsDouble());
			matriz.put(a, linha);
		}
		final JsonElement q = raiz.get("eficacia_final_quetzalcoco");
		if (q != null && q.isJsonObject())
			for (Map.Entry<String, JsonElement> e : q.getAsJsonObject().entrySet())
				eficaciaQuetzalcoco.put(Elemento.deNome(e.getKey()), e.getValue().getAsDouble());
	}

	private void lerProgressao(JsonObject raiz) {
		for (JsonElement el : raiz.getAsJsonArray("niveis")) {
			final JsonObject o = el.getAsJsonObject();
			final int n = o.get("nivel").getAsInt();
			fatorNumerador[n] = o.get("numerador").getAsInt();
			fatorDenominador[n] = o.get("denominador").getAsInt();
			xpTotal[n] = o.get("xp_total").getAsLong();
		}
		final JsonObject xr = raiz.getAsJsonObject("xp_rinha");
		if (xr != null) {
			for (Map.Entry<String, JsonElement> e : xr.getAsJsonObject("fator_raridade").entrySet())
				xpRinhaRaridade.put(e.getKey(), e.getValue().getAsDouble());
			for (Map.Entry<String, JsonElement> e : xr.getAsJsonObject("fator_modalidade").entrySet())
				xpRinhaModalidade.put(e.getKey(), e.getValue().getAsDouble());
		}
	}

	/** Descrição curta de um estado negativo ("Queimadura" -> o que ele faz). */
	public String descricaoEstado(String estado) {
		return descricaoEstados.getOrDefault(estado, "");
	}

	private void lerGolpes(JsonObject raiz) {
		if (raiz.has("estados"))
			for (Map.Entry<String, JsonElement> e : raiz.getAsJsonObject("estados").entrySet())
				descricaoEstados.put(e.getKey(), Nomes.texto(e.getValue().getAsString()));
		for (JsonElement el : raiz.getAsJsonArray("golpes")) {
			final JsonObject o = el.getAsJsonObject();
			final Golpe g = new Golpe(o.get("especie").getAsInt(), texto(o, "grupo"), o.get("posicao").getAsInt(),
					texto(o, "id"), texto(o, "nome"), Elemento.deNome(texto(o, "elemento")), texto(o, "categoria"),
					inteiro(o, "poder"), inteiro(o, "energia"), texto(o, "efeito"), Nomes.texto(texto(o, "descricao")), texto(o, "estado"),
					o.has("chance_estado") && !o.get("chance_estado").isJsonNull() ? o.get("chance_estado").getAsDouble() : null,
					o.has("efeito_nucleo") && o.get("efeito_nucleo").isJsonObject() ? o.getAsJsonObject("efeito_nucleo") : new JsonObject());
			golpes.computeIfAbsent(g.especie(), k -> new ArrayList<>()).add(g);
		}
	}

	private void lerCaptura(JsonObject raiz) {
		for (JsonElement el : raiz.getAsJsonArray("pena")) {
			final JsonObject o = el.getAsJsonObject();
			fatorForcaPena[o.get("nivel").getAsInt()] = o.get("fator_forca").getAsDouble();
			xpTotalPena[o.get("nivel").getAsInt()] = o.get("xp_total").getAsLong();
		}
		for (Map.Entry<String, JsonElement> e : raiz.getAsJsonObject("fator_raridade").entrySet())
			fatorRaridadeCaptura.put(e.getKey(), e.getValue().getAsDouble());
		for (Map.Entry<String, JsonElement> e : raiz.getAsJsonObject("xp_base_raridade").entrySet())
			xpBaseRaridade.put(e.getKey(), e.getValue().getAsInt());
		xpPorNivelAlvo = raiz.get("xp_por_nivel_alvo").getAsInt();
		divisorNivelCaptura = raiz.get("divisor_nivel").getAsDouble();
		alcanceCaptura = raiz.get("alcance_blocos").getAsDouble();
	}
}
