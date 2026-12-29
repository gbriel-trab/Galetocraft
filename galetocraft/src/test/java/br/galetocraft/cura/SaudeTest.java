package br.galetocraft.cura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador;

/** O Vigor que fica de uma luta para a outra, e o tempo que ele leva para voltar. */
class SaudeTest {
	@Test
	void oTempoCura() {
		final Saude.Ferida f = new Saude.Ferida(0, 1000);
		assertEquals(0, f.agora(1000));
		assertEquals(0, f.agora(500), "relógio que voltou para trás não cura nem fere");
		assertEquals(Saude.ACORDA, f.agora(1000 + 60 * 20), "do zero até poder lutar: um minuto");
		assertEquals(100, f.agora(1000 + 5 * 60 * 20), "do zero ao inteiro: cinco minutos");
		assertEquals(100, f.agora(Long.MAX_VALUE / 2));
	}

	@Test
	void osPontosViramPorcento() {
		assertEquals(0, Saude.porcento(0, 80));
		assertEquals(0, Saude.porcento(-5, 80));
		assertEquals(1, Saude.porcento(1, 900), "de pé por um fio ainda é de pé");
		assertEquals(50, Saude.porcento(40, 80));
		assertEquals(100, Saude.porcento(78, 80), "um arranhão não conta");
		assertEquals(100, Saude.porcento(90, 80));
		assertTrue(Saude.ACORDA > 0 && CuradorBlock.ACESOS.getPossibleValues().size() == EquipeTreinador.VAGAS_EQUIPE + 1, "um ovinho para cada vaga do Bando");
	}
}
