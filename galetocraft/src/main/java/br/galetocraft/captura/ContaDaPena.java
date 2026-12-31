package br.galetocraft.captura;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A conta da captura: uma soma de 10 em 10, que cabe na cabeça de quem joga. Os números moram em
 * {@code galetocraft_dados/penas.json}. Aqui só há contas; quem olha o mundo e junta a situação é a {@link CapturaPena}.
 */
public final class ContaDaPena {
	static final JsonObject NUMEROS = ler();

	/** A chance de quem não tem como escapar. */
	public static final int CERTA = 100;
	/** A soma nunca passa do teto; abaixo do mínimo a Pena nem tenta. */
	public static final int TETO = numero("teto"), MINIMO = numero("minimo");
	/** Tentativas no mesmo galeto: no mato, por dia; na Rinha, em cada uma. */
	public static final int TENTATIVAS = numero("tentativas");
	/** Espécies diferentes que fazem a Pena subir um nível. */
	public static final int ESPECIES_POR_NIVEL = numero("especies_por_nivel");
	/** Quanto a Pena segura o galeto antes do resultado, e quanto o jogador espera depois dele. */
	public static final int SUSPENSE = numero("suspense_ticks"), FOLEGO = numero("folego_ticks");
	/** Quanto tempo o galeto do mato que perdeu a Rinha fica tonto, à espera da última Pena (a Lenda, mais), e o que ela soma. */
	public static final int TONTO = 20 * numero("ultima_pena", "segundos"), TONTA_LENDA = 20 * numero("ultima_pena", "segundos_da_lenda"),
			ULTIMA_PENA = numero("ultima_pena", "soma");
	/** O que uma pena especial soma na hora certa. */
	public static final int ESPECIAL = numero("especiais", "soma"), DE_PRIMEIRA = numero("especiais", "soma_de_primeira");
	/** A Têmpera de quem chega com a Pena de Cafuné. */
	public static final int CAFUNE = numero("especiais", "cafune_tempera");

	private ContaDaPena() {}

	/**
	 * A chance de 0 a {@link #TETO}: o que a raridade dá, mais a Pena e os erros, menos o fosso. Pode dar menos que
	 * {@link #MINIMO}: aí a Pena nem tenta.
	 *
	 * @param nivel   o nível dele
	 * @param maior   o nível do mais forte do Bando
	 * @param erros   quantas vezes ele já escapou deste jogador hoje
	 * @param ajuda   o resto da soma: {@link #naRinha}, {@link #ULTIMA_PENA}, {@link #ESPECIAL}...
	 */
	public static int chance(String raridade, int nivel, int maior, int nivelDaPena, int erros, int ajuda) {
		final int soma = base(raridade) + numero("por_nivel_da_pena") * (nivelDaPena - 1) - fosso(nivel, maior) + numero("por_erro") * erros + ajuda;
		return Math.clamp(soma, 0, TETO);
	}

	private static int base(String raridade) {
		final JsonObject base = NUMEROS.getAsJsonObject("base");
		return base.get(raridade != null && base.has(raridade) ? raridade : "outras").getAsInt();
	}

	/** O que se perde contra quem é bem mais forte que o Bando: a cada tantos níveis inteiros acima do maior. */
	static int fosso(int nivel, int maior) {
		return Math.max(0, nivel - maior) / numero("fosso", "a_cada_niveis") * numero("fosso", "tira");
	}

	/** O que o cansaço dele soma no meio da Rinha: Vigor na metade ou num quarto (só o maior dos dois) e qualquer estado ruim. */
	public static int naRinha(int vigor, int vigorMaximo, boolean estadoRuim) {
		final int cansaco = vigor * 4 <= vigorMaximo ? numero("na_rinha", "vigor_num_quarto") : vigor * 2 <= vigorMaximo ? numero("na_rinha", "vigor_na_metade") : 0;
		return cansaco + (estadoRuim ? numero("na_rinha", "estado_ruim") : 0);
	}

	/** O nível que a Pena de quem capturou tantas espécies diferentes merece (1 a 5). */
	public static int nivelDaPena(int especies) {
		return Math.min(5, 1 + especies / ESPECIES_POR_NIVEL);
	}

	/**
	 * As frequências de um sorteio com os especiais (Raçudos e Campeões) valendo {@code vezes} mais (o Café Coado). O dobro é o dobro em qualquer
	 * lugar: onde os moradores já enchem o sorteio, os outros é que cedem o lugar.
	 *
	 * @param cheio quanto vale um sorteio cheio
	 */
	public static double[] comMaisEspeciais(double[] frequencias, boolean[] especial, double cheio, int vezes) {
		double total = 0, deles = 0;
		for (int i = 0; i < frequencias.length; i++) {
			total += frequencias[i];
			deles += especial[i] ? frequencias[i] : 0;
		}
		if (vezes == 1 || deles == 0)
			return frequencias;
		final double inteiro = Math.max(total, cheio), outros = total - deles, sobra = Math.max(0, inteiro - vezes * deles);
		final double[] novas = new double[frequencias.length];
		for (int i = 0; i < novas.length; i++)
			novas[i] = frequencias[i] * (especial[i] ? vezes : outros == 0 ? 1 : Math.min(1, sobra / outros));
		return novas;
	}

	static int numero(String campo) {
		return NUMEROS.get(campo).getAsInt();
	}

	static int numero(String grupo, String campo) {
		return NUMEROS.getAsJsonObject(grupo).get(campo).getAsInt();
	}

	private static JsonObject ler() {
		try (InputStream in = ContaDaPena.class.getResourceAsStream("/galetocraft_dados/penas.json")) {
			if (in == null)
				throw new IllegalStateException("penas.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo penas.json", e);
		}
	}
}
