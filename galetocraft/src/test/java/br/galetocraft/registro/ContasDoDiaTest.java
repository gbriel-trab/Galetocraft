package br.galetocraft.registro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.galetocraft.registro.ContasDoDia.Previsao;
import org.junit.jupiter.api.Test;

/** Os enfeites das ruínas: a hora na sombra, a noite do vitral e do sino, e o que a biruta sente. */
class ContasDoDiaTest {
	private static final int MIN = 1200;

	@Test
	void aSombraMarcaDasSeisAsDezoito() {
		assertEquals(6, ContasDoDia.sombra(0, true));
		assertEquals(12, ContasDoDia.sombra(6000, true));
		assertEquals(15, ContasDoDia.sombra(24_000 * 7 + 9100, true));
		assertEquals(18, ContasDoDia.sombra(12_000, true));
		assertEquals(0, ContasDoDia.sombra(13_000, true), "de noite não há sombra");
		assertEquals(0, ContasDoDia.sombra(23_400, true), "nem antes do sol");
		assertEquals(0, ContasDoDia.sombra(6000, false), "nem debaixo de teto ou de chuva");
	}

	@Test
	void aNoiteVaiDoFimDoPorDoSolAoAmanhecer() {
		assertFalse(ContasDoDia.noite(12_000));
		assertTrue(ContasDoDia.noite(12_700));
		assertTrue(ContasDoDia.noite(24_000 * 3 + 18_000));
		assertFalse(ContasDoDia.noite(23_300));
	}

	@Test
	void aBirutaSenteOTempoQueVem() {
		assertEquals(new Previsao("firme", 5), ContasDoDia.previsao(false, false, 5 * MIN, 9 * MIN, MIN), "tempo mandado por comando");
		assertEquals(new Previsao("vem_chuva", 9), ContasDoDia.previsao(false, false, 0, 9 * MIN, 20 * MIN));
		assertEquals(new Previsao("vem_trovoada", 9), ContasDoDia.previsao(false, false, 0, 9 * MIN, 4 * MIN), "o trovão já vai estar armado");
		assertEquals(new Previsao("vem_trovoada", 9), ContasDoDia.previsao(false, true, 0, 9 * MIN, 12 * MIN));
		assertEquals(new Previsao("vem_chuva", 9), ContasDoDia.previsao(false, true, 0, 9 * MIN, 3 * MIN), "o trovão acaba antes de chover");
		assertEquals(new Previsao("chuva", 2), ContasDoDia.previsao(true, false, 0, 2 * MIN, 5 * MIN));
		assertEquals(new Previsao("vem_trovoada", 3), ContasDoDia.previsao(true, false, 0, 7 * MIN, 3 * MIN));
		assertEquals(new Previsao("trovoada", 3), ContasDoDia.previsao(true, true, 0, 7 * MIN, 3 * MIN));
		assertEquals(1, ContasDoDia.previsao(true, false, 0, 10, MIN).minutos(), "nunca zero");
	}
}
