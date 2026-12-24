package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.DoubleStream;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonElement;
import org.junit.jupiter.api.Test;

/** A conta da captura, com os números combinados. */
class ContaDaPenaTest {
	private static final String CAIPIRA = "Comum", RACUDO = "Raro", CAMPEAO = "Épico", ENCANTADO = "Mítico", LENDA = "Lendário Original";

	/** No mato, do mesmo nível do Bando e sem nada a favor. */
	private static int noMato(String raridade, int nivelDaPena) {
		return ContaDaPena.chance(raridade, 20, 20, nivelDaPena, 0, 0);
	}

	@Test
	void aRaridadeDaABaseECadaNivelDaPenaSomaDez() {
		assertEquals(50, noMato(CAIPIRA, 1));
		assertEquals(40, noMato(RACUDO, 1));
		assertEquals(20, noMato(CAMPEAO, 1));
		assertEquals(10, noMato(ENCANTADO, 1));
		assertEquals(90, noMato(CAIPIRA, 5));
		assertEquals(50, noMato(ENCANTADO, 5));
	}

	/** Só a Lenda fica na base das "outras": se uma raridade mudar de nome nos dados, isto avisa. */
	@Test
	void todaRaridadeTemBase() {
		final var base = ContaDaPena.NUMEROS.getAsJsonObject("base");
		DadosGaletocraft.get().especies().forEach(e -> assertTrue(base.has(e.raridade()) || Regras.lendario(e.raridade()), e.id() + " " + e.raridade()));
	}

	@Test
	void oFossoSoContaNiveisInteirosAcimaDoMaisForte() {
		assertEquals(0, ContaDaPena.fosso(29, 20));
		assertEquals(20, ContaDaPena.fosso(30, 20));
		assertEquals(20, ContaDaPena.fosso(39, 20));
		assertEquals(40, ContaDaPena.fosso(40, 20));
		assertEquals(0, ContaDaPena.fosso(5, 80), "mais fraco que o Bando não ajuda nem atrapalha");
		assertEquals(30, ContaDaPena.chance(CAIPIRA, 30, 20, 1, 0, 0));
	}

	@Test
	void cadaErroAjudaEASomaTemTeto() {
		assertEquals(60, ContaDaPena.chance(CAIPIRA, 10, 20, 1, 1, 0));
		assertEquals(70, ContaDaPena.chance(CAIPIRA, 10, 20, 1, 2, 0));
		assertEquals(90, ContaDaPena.chance(CAIPIRA, 10, 20, 5, 2, 50), "nada passa de 90 sem ser certo");
		assertTrue(ContaDaPena.TETO < ContaDaPena.CERTA);
	}

	@Test
	void forteDemaisNemTentaMasCansadoNaRinhaVem() {
		assertTrue(ContaDaPena.chance(CAIPIRA, 45, 10, 1, 0, 0) < ContaDaPena.MINIMO);
		assertTrue(ContaDaPena.chance(ENCANTADO, 30, 20, 1, 0, 0) < ContaDaPena.MINIMO);
		assertEquals(40, ContaDaPena.chance(ENCANTADO, 30, 20, 1, 0, ContaDaPena.naRinha(10, 40, true)));
		assertEquals(50, ContaDaPena.chance(LENDA, 50, 50, 1, 0, ContaDaPena.naRinha(1, 40, false)), "a Lenda, no meio da Rinha, é das mais difíceis, mas dá");
	}

	/** Vigor na metade +20, num quarto +40 (só o maior) e qualquer estado ruim +10. */
	@Test
	void oCansacoNaRinha() {
		assertEquals(0, ContaDaPena.naRinha(40, 40, false));
		assertEquals(0, ContaDaPena.naRinha(21, 40, false));
		assertEquals(20, ContaDaPena.naRinha(20, 40, false));
		assertEquals(20, ContaDaPena.naRinha(11, 40, false));
		assertEquals(40, ContaDaPena.naRinha(10, 40, false));
		assertEquals(10, ContaDaPena.naRinha(40, 40, true));
		assertEquals(50, ContaDaPena.naRinha(1, 40, true));
	}

	@Test
	void aPenaSobeACadaCincoEspecies() {
		final Map<Integer, Integer> nivel = Map.of(0, 1, 4, 1, 5, 2, 9, 2, 10, 3, 15, 4, 19, 4, 20, 5, 24, 5);
		nivel.forEach((especies, n) -> assertEquals(n, ContaDaPena.nivelDaPena(especies), especies + " espécies"));
		assertTrue(DadosGaletocraft.get().totalEspecies() >= 4 * ContaDaPena.ESPECIES_POR_NIVEL, "dá para chegar ao nível 5");
	}

	/** Com o Café Coado o Encantado vem no dobro das vezes, e os outros não perdem mais que o lugar dele. */
	@Test
	void oCafeDobraOsEncantadosEmQualquerLugar() {
		// o Encantado mora quase sozinho: 1 em 30 vira 1 em 15, e o lugar sai de quem está de passagem
		umCafe(new double[] { 1, 2 }, 30, 1 / 30.0);
		// a casa enche o sorteio: 1 em 10 vira 1 em 5, e o lugar sai dos outros moradores
		umCafe(new double[] { 3, 20, 7 }, 10, 0.1);
		// mais da metade já é dele: não passa de tudo
		assertEquals(1, fatia(ContaDaPena.comMaisEncantados(new double[] { 8, 2 }, new boolean[] { true, false }, 10, 2), 10));
		assertEquals(1, fatia(ContaDaPena.comMaisEncantados(new double[] { 12, 0 }, new boolean[] { true, false }, 10, 2), 10));
		// sem café, ou sem Encantado ali, nada muda
		final double[] iguais = { 1, 2 };
		assertEquals(iguais, ContaDaPena.comMaisEncantados(iguais, new boolean[] { true, false }, 30, 1));
		assertEquals(iguais, ContaDaPena.comMaisEncantados(iguais, new boolean[2], 30, 2));
	}

	/** O primeiro é o Encantado, e era esta a parte dele no sorteio. */
	private static void umCafe(double[] frequencias, double cheio, double antes) {
		final boolean[] encantado = new boolean[frequencias.length];
		encantado[0] = true;
		assertEquals(antes, fatia(frequencias, cheio), 1e-9);
		final double[] depois = ContaDaPena.comMaisEncantados(frequencias, encantado, cheio, 2);
		assertEquals(2 * antes, fatia(depois, cheio), 1e-9);
		assertEquals(Math.max(cheio, DoubleStream.of(frequencias).sum()), Math.max(cheio, DoubleStream.of(depois).sum()), 1e-9, "o sorteio continua do mesmo tamanho");
	}

	private static double fatia(double[] frequencias, double cheio) {
		return frequencias[0] / Math.max(cheio, DoubleStream.of(frequencias).sum());
	}

	/** O que muda a chance anda de 10 em 10, para caber na cabeça de quem joga. */
	@Test
	void tudoAndaDeDezEmDez() {
		for (String campo : new String[] { "por_nivel_da_pena", "por_erro", "minimo", "teto" })
			assertEquals(0, ContaDaPena.numero(campo) % 10, campo);
		for (String grupo : new String[] { "base", "na_rinha" })
			for (Map.Entry<String, JsonElement> e : ContaDaPena.NUMEROS.getAsJsonObject(grupo).entrySet())
				assertEquals(0, e.getValue().getAsInt() % 10, grupo + "." + e.getKey());
		for (int n : new int[] { ContaDaPena.numero("fosso", "tira"), ContaDaPena.ULTIMA_PENA, ContaDaPena.ESPECIAL, ContaDaPena.DE_PRIMEIRA })
			assertEquals(0, n % 10);
	}

	/** Os números escritos nos avisos e nas dicas são os da regra. */
	@Test
	void osTextosDizemOsNumerosCertos() {
		for (Textos.Lingua lingua : Textos.Lingua.values()) {
			tem(lingua, "galetocraft.captura.nao_serve.chumbo", ContaDaPena.numero("especiais", "chumbo_kg") + " kg");
			tem(lingua, "item.galetocraft.pena_chumbo.dica", ContaDaPena.numero("especiais", "chumbo_kg") + " kg");
			tem(lingua, "galetocraft.captura.nao_serve.vento", " " + ContaDaPena.numero("especiais", "vento_agilidade") + " ");
			tem(lingua, "item.galetocraft.pena_vento.dica", " " + ContaDaPena.numero("especiais", "vento_agilidade") + " ");
			tem(lingua, "item.galetocraft.pena_cafune.dica", String.valueOf(ContaDaPena.CAFUNE));
			for (PenaEspecial p : PenaEspecial.values()) {
				if (p != PenaEspecial.CAFUNE && p != PenaEspecial.MESTRA)
					tem(lingua, "item.galetocraft." + p.id + ".dica", "+" + p.soma() + "%");
				if (p != PenaEspecial.CAFUNE)
					tem(lingua, "galetocraft.captura.nao_serve." + p.name().toLowerCase(java.util.Locale.ROOT), "");
			}
		}
	}

	private static void tem(Textos.Lingua lingua, String chave, String trecho) {
		final String texto = lingua.textos().getOrDefault(chave, "");
		assertTrue(!texto.isEmpty() && texto.contains(trecho), chave + " em " + lingua + " tem de dizer \"" + trecho + "\": " + texto);
	}
}
