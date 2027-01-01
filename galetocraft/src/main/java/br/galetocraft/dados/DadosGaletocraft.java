package br.galetocraft.dados;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

	/** Na ordem do Galetário. */
	private final Map<String, Especie> porId = new LinkedHashMap<>();
	private final Map<String, Integer> lugares = new HashMap<>();
	private final Map<Integer, Especie> porNumero = new HashMap<>();
	private final Map<Integer, List<Golpe>> golpes = new HashMap<>();
	private final Map<String, String> descricaoEstados = new HashMap<>();
	private final Map<Elemento, EnumMap<Elemento, Double>> matriz = new EnumMap<>(Elemento.class);
	private final Set<Elemento> emJogo = EnumSet.noneOf(Elemento.class);
	/** índice = nível (1..100) */
	private final int[] fatorNumerador = new int[101];
	private final int[] fatorDenominador = new int[101];
	private final long[] xpTotal = new long[101];
	private final long[] xpTotalPena = new long[6];
	private final Map<String, Double> xpRinhaRaridade = new HashMap<>();
	private final Map<String, Double> xpRinhaModalidade = new HashMap<>();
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

	/** Pelo número de criação, o dos golpes ({@link Especie#numero}); o que se vê no jogo é o {@link #lugar}. */
	public Especie especie(int numero) {
		return porNumero.get(numero);
	}

	/** O lugar desta espécie no Galetário, de 1 em diante. */
	public int lugar(String id) {
		return lugares.get(id);
	}

	/**
	 * Todas, na ordem do Galetário (a regra está em ferramentas/galetario.py): as famílias dos oito iniciais, cada primeira forma antes da
	 * adulta; depois as outras, da raridade mais comum à mais rara. As Lendas fecham a fila.
	 */
	public Iterable<Especie> especies() {
		return Collections.unmodifiableCollection(porId.values());
	}

	/** A primeira forma desta espécie; ela mesma, se não tem uma menor. */
	/** A raridade da família: a da forma adulta. As primeiras formas são Raras, e só viram Míticas ao evoluir (pedido do dono, 29/12). */
	public String raridadeDaFamilia(Especie e) {
		return (e.primeiraForma() ? especie(e.formaAdulta()) : e).raridade();
	}

	public Especie primeiraFormaDe(Especie e) {
		return e == null ? null : porId.values().stream().filter(p -> e.id().equals(p.formaAdulta())).findFirst().orElse(e);
	}

	/** As que não são a primeira forma de ninguém, na ordem do Galetário: é delas que saem os times de quem não é jogador. */
	public List<Especie> adultas() {
		return porId.values().stream().filter(e -> !e.primeiraForma()).toList();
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

	/**
	 * Os elementos que algum galeto tem. Um elemento que só existe na matriz (o Gelo, até chegar o primeiro galeto)
	 * não é ameaça para ninguém: Mestre, escada e dica de quem perdeu contam só com estes.
	 */
	public Set<Elemento> emJogo() {
		return Collections.unmodifiableSet(emJogo);
	}

	/** Dos {@link Elemento#OITO}, os que algum galeto tem: os filtros das telas, que nunca mostram um elemento vazio. */
	public List<Elemento> elementosDosGaletos() {
		return Elemento.OITO.stream().filter(emJogo::contains).toList();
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

	/** A XP que guarda cada nível da Pena (0 / 1000 / 4000 / 11000 / 26000), do tempo em que ela subia assim. */
	public long xpTotalPena(int nivelPena) {
		return xpTotalPena[Math.max(1, Math.min(5, nivelPena))];
	}

	/** M_raridade da XP de Rinha (v1260). */
	public double xpRinhaRaridade(String raridade) {
		return xpRinhaRaridade.getOrDefault(raridade, 1.0);
	}

	/** M_modo da XP de Rinha ("PvE_selvagem" = 1, "PvP_valido" = 0,75). */
	public double xpRinhaModalidade(String modalidade) {
		return xpRinhaModalidade.getOrDefault(modalidade, 1.0);
	}

	/** Até quantos blocos a Pena alcança. */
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
		final List<JsonObject> fila = new ArrayList<>();
		raiz.getAsJsonArray("especies").forEach(e -> fila.add(e.getAsJsonObject()));
		fila.sort(Comparator.comparingInt(o -> o.get("galetario").getAsInt()));
		for (JsonObject o : fila) {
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
					peso == null || peso.isJsonNull() ? 0 : peso.getAsDouble(), texto(o, o.has("passiva_id") ? "passiva_id" : "id"), texto(o, "passiva"),
					texto(o, "ala_principal"), texto(o, "ala_secundaria"), o.get("probabilidade_macho").getAsDouble(),
					Nomes.texto(texto(o, "passiva_descricao")), habito(o.get("habito")), texto(o, "forma_adulta"));
			emJogo.addAll(elementos);
			porId.put(esp.id(), esp);
			lugares.put(esp.id(), o.get("galetario").getAsInt());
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
			xpTotalPena[o.get("nivel").getAsInt()] = o.get("xp_total").getAsLong();
		}
		alcanceCaptura = raiz.get("alcance_blocos").getAsDouble();
	}
}
