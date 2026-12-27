package br.galetocraft.mundo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/** O que acontece uma vez por dia continua acontecendo com o relógio parado ou voltando atrás. */
class DiaTest {
	private Dia.Conta conta = new Dia.Conta(1, 0, 0);

	private long em(long calendario, long tick) {
		conta = conta.em(calendario, tick);
		return conta.hoje();
	}

	@Test
	void umDiaComumViraNoAmanhecerESoNele() {
		final long primeiro = em(0, 500);
		assertEquals(primeiro, em(0, 23999));
		final long segundo = em(1, 24000);
		assertNotEquals(primeiro, segundo);
		assertEquals(segundo, em(1, 47999), "a noite toda ainda é o mesmo dia");
		assertNotEquals(segundo, em(2, 48000));
	}

	@Test
	void dormirAdiantaODia() {
		final long primeiro = em(0, 500), segundo = em(1, 13000);
		assertNotEquals(primeiro, segundo);
		assertEquals(segundo, em(1, 36000));
	}

	@Test
	void relogioParadoOuVoltandoAtrasNaoPrendeODia() {
		long antes = em(0, 500);
		for (int dia = 1; dia < 5; dia++) { // sempre o dia 0 do calendário
			assertEquals(antes, em(0, 24000L * dia - 1), "ainda não passou um dia de jogo");
			final long agora = em(0, 24000L * dia);
			assertNotEquals(antes, agora);
			antes = agora;
		}
	}

	@Test
	void umNumeroNuncaSeRepete() {
		long maior = 0;
		for (int i = 1; i < 200; i++) {
			final long agora = em(i % 3, i * 7000L); // alguém mexendo no relógio sem parar
			assertEquals(true, agora >= maior);
			maior = agora;
		}
	}
}
