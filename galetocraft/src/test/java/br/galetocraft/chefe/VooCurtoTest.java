package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class VooCurtoTest {
	@Test
	void oArcoSaiDeOndeEleEstaEPousaOndeQuer() {
		final Vec3 de = new Vec3(3.5, 70, -8.5), ate = new Vec3(21.5, 74, -2.5);
		assertEquals(0, VooCurto.em(de, ate, 4, 0).distanceTo(de), 1e-9);
		assertEquals(0, VooCurto.em(de, ate, 4, 1).distanceTo(ate), 1e-9);
		assertEquals(72 + 4, VooCurto.em(de, ate, 4, 0.5).y, 1e-9, "no meio, o que ele sobe além da linha reta");
	}

	@Test
	void vaiSempreParaAFrenteESemSolavanco() {
		final Vec3 de = Vec3.ZERO, ate = new Vec3(28, -3, 0);
		for (double alto : new double[] { 1.4, 4, 9 }) {
			double maior = 0, menor = 99;
			for (int i = 1; i <= 100; i++) {
				final Vec3 a = VooCurto.em(de, ate, alto, (i - 1) / 100.0), b = VooCurto.em(de, ate, alto, i / 100.0);
				assertTrue(b.x > a.x);
				maior = Math.max(maior, a.distanceTo(b));
				menor = Math.min(menor, a.distanceTo(b));
			}
			assertTrue(maior < menor * 1.8, "com arco de " + alto + " a pressa vai de " + menor + " a " + maior);
		}
	}
}
