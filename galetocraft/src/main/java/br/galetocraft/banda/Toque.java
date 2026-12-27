package br.galetocraft.banda;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Um ritmo do terreiro escrito em banda.json (lá está explicado como ler cada linha), já virado em batidas prontas: o que
 * cada instrumento toca em cada passo de cada compasso.
 */
public final class Toque {
	/** Tempos de um compasso. */
	public static final int TEMPOS = 2;
	/** A nota do bloco musical em que o som sai no tom original. */
	private static final int NOTA_NATURAL = 12, NOTA_MAXIMA = 24;

	private final String nome;
	private final int tonica;
	private final int[] escala, passos, ligeiro;
	/** De cada instrumento: compasso → passo → o que soa. */
	private final Map<Instrumento, List<List<List<Batida>>>> partes = new EnumMap<>(Instrumento.class);

	private Toque(String nome, int tonica, int[] escala, JsonObject o, JsonObject volume) {
		this.nome = nome;
		this.tonica = tonica;
		this.escala = escala;
		this.passos = inteiros(o.getAsJsonArray("passos"));
		this.ligeiro = o.has("ligeiro") ? inteiros(o.getAsJsonArray("ligeiro")) : passos;
		if (ligeiro.length != passos.length)
			throw erro("\"ligeiro\" tem de ter tantos pedaços quanto \"passos\"");
		for (Instrumento i : Instrumento.values()) {
			final List<List<List<Batida>>> compassos = new ArrayList<>();
			for (var linha : o.getAsJsonArray(i.name().toLowerCase(java.util.Locale.ROOT)))
				for (String compasso : linha.getAsString().split("\\|"))
					compassos.add(i == Instrumento.PIFANO ? pifano(compasso, linha.getAsString().startsWith("="), volume) : couro(i, compasso, volume));
			partes.put(i, List.copyOf(compassos));
		}
	}

	static Toque ler(JsonObject o, JsonObject volume) {
		return new Toque(o.get("nome").getAsString(), o.get("tonica").getAsInt(), inteiros(o.getAsJsonArray("escala")), o, volume);
	}

	/** Uma frase de fecho no tom e na escala deste toque, para acabar como a mesma música. */
	Toque fecho(String nome, JsonObject frase, JsonObject volume) {
		return new Toque(this.nome + ", " + nome, tonica, escala, frase, volume);
	}

	public String nome() {
		return nome;
	}

	/** Tiques de cada passo do tempo, no andamento normal ou no ligeiro. */
	int[] passos(boolean depressa) {
		return depressa ? ligeiro : passos;
	}

	/** Passos de um compasso. */
	int compasso() {
		return passos.length * TEMPOS;
	}

	/** Quantos compassos a parte deste instrumento tem até recomeçar. */
	int compassos(Instrumento i) {
		return partes.get(i).size();
	}

	List<Batida> batidas(Instrumento i, int compasso, int passo) {
		final var parte = partes.get(i);
		return parte.get(compasso % parte.size()).get(passo);
	}

	// ---------------------------------------------------------------- leitura das linhas

	private List<List<Batida>> couro(Instrumento i, String linha, JsonObject volume) {
		final List<List<Batida>> l = new ArrayList<>();
		for (char c : linha.replace(" ", "").toCharArray())
			l.add(c == '.' ? List.of() : List.of(switch (c) {
				case 'T' -> new Batida(i, "banda.zabumba", volume(volume, "zabumba"), 0.8f, 0);
				case 't' -> new Batida(i, "banda.zabumba", volume(volume, "zabumba") * 0.55f, 0.9f, 0);
				case 'b' -> new Batida(i, "banda.zabumba", volume(volume, "bacalhau"), 1.95f, 0);
				case 'X' -> new Batida(i, "banda.caixa", volume(volume, "caixa"), 1.05f, -0.5f);
				case 'x' -> new Batida(i, "banda.caixa", volume(volume, "caixa") * 0.4f, 1.12f, -0.5f);
				case 'A' -> new Batida(i, "banda.triangulo", volume(volume, "triangulo"), 1.9f, 0.6f);
				case 'f' -> new Batida(i, "banda.triangulo.abafado", volume(volume, "triangulo_abafado"), 1.7f, 0.6f);
				default -> throw erro("\"" + c + "\" não é batida de " + i);
			}));
		return conferir(l, linha);
	}

	private List<List<Batida>> pifano(String linha, boolean dois, JsonObject volume) {
		final List<List<Batida>> l = new ArrayList<>();
		final String s = linha.replace(" ", "").replace("=", "");
		for (int k = 0; k < s.length(); k++) {
			final char c = s.charAt(k);
			if (c == '.') {
				l.add(List.of());
				continue;
			}
			if (c < '1' || c > '7')
				throw erro("\"" + c + "\" não é nota de pífano");
			int grau = c - '1';
			if (k + 1 < s.length() && s.charAt(k + 1) == '\'') {
				grau += 7;
				k++;
			} else if (k + 1 < s.length() && s.charAt(k + 1) == ',') {
				grau -= 7;
				k++;
			}
			final List<Batida> notas = new ArrayList<>();
			notas.add(nota(grau, volume(volume, "pifano"), -0.25f));
			// banda de pífanos toca em terças
			if (dois)
				notas.add(nota(grau - 2, volume(volume, "segundo_pifano"), 0.25f));
			l.add(List.copyOf(notas));
		}
		return conferir(l, linha);
	}

	private Batida nota(int grau, float volume, float lado) {
		final int n = tonica + 12 * Math.floorDiv(grau, 7) + escala[Math.floorMod(grau, 7)];
		if (n < 0 || n > NOTA_MAXIMA)
			throw erro("o pífano não alcança a nota " + n);
		return new Batida(Instrumento.PIFANO, "banda.pifano", volume, (float) Math.pow(2, (n - NOTA_NATURAL) / 12.0), lado);
	}

	private List<List<Batida>> conferir(List<List<Batida>> linha, String texto) {
		if (linha.size() != compasso())
			throw erro("\"" + texto.trim() + "\" tem " + linha.size() + " passos, e o compasso pede " + compasso());
		return List.copyOf(linha);
	}

	private IllegalStateException erro(String oQue) {
		return new IllegalStateException("banda.json, " + nome + ": " + oQue);
	}

	private static float volume(JsonObject volume, String quem) {
		return volume.get(quem).getAsFloat();
	}

	private static int[] inteiros(JsonArray a) {
		final int[] v = new int[a.size()];
		for (int i = 0; i < v.length; i++)
			v[i] = a.get(i).getAsInt();
		return v;
	}
}
