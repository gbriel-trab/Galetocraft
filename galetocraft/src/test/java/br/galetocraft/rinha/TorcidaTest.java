package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Torcida do Terreiro (03/12): enche, acende o Embalo, não passa da ponta e volta a zero ao usar. */
class TorcidaTest {
	@Test
	void encheAcendeEUsa() {
		final Torcida t = new Torcida(0);
		assertFalse(t.acesa());
		assertFalse(t.empurrar(Torcida.INEDITO));
		assertEquals(Torcida.INEDITO, t.valor());
		// perder um galeto (azarão) e um golpe forte com super eficaz
		assertFalse(t.empurrar(Torcida.AZARAO));
		assertFalse(t.empurrar(Torcida.SUPER_EFICAZ + Torcida.GOLPE_FORTE));
		assertTrue(t.empurrar(Torcida.NOCAUTE + Torcida.ESQUIVA)); // acabou de encher
		assertTrue(t.acesa());
		assertEquals(Torcida.PONTA, t.valor());
		// cheia não enche mais (e não avisa de novo)
		assertFalse(t.empurrar(Torcida.INEDITO));
		assertEquals(Torcida.PONTA, t.valor());
		// usar o Embalo: volta a zero
		assertTrue(t.usar());
		assertEquals(0, t.valor());
		assertFalse(t.usar());
	}

	@Test
	void esfriaSemPassarDeZero() {
		final Torcida t = new Torcida(30);
		t.empurrar(-25);
		assertEquals(5, t.valor());
		t.empurrar(-25);
		assertEquals(0, t.valor());
		// valor guardado fora da faixa volta para ela
		assertEquals(Torcida.PONTA, new Torcida(500).valor());
		assertEquals(0, new Torcida(-3).valor());
	}

	@Test
	void numerosDaMedicao() {
		// os números medidos em ferramentas/simular_torcida.py
		assertEquals(100, Torcida.PONTA);
		assertEquals(20, Torcida.INEDITO);
		// tudo o que não é golpe inédito nem azarão vale 10
		assertEquals(10, Torcida.SUPER_EFICAZ);
		assertEquals(10, Torcida.NOCAUTE);
		assertEquals(50, Torcida.AZARAO);
		assertEquals(0.5, Torcida.EMBALO_DANO, 1e-9);
	}
}
