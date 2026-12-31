package br.galetocraft.itens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** As contas dos itens de ajudar. */
class UteisTest {
	/** O Minecraft anda com a velocidade e só depois puxa para baixo: com o freio no meio, a descida fica na certa. */
	@Test
	void oParaquedasDesceSempreNaMesmaVelocidade() {
		for (double comeco : new double[] { 0, -0.5, -3 }) {
			Vec3 anda = new Vec3(0.1, comeco, 0);
			for (int i = 0; i < 60; i++) {
				anda = Uteis.descendo(anda);
				if (i < 59)
					anda = new Vec3(anda.x, (anda.y - 0.08) * 0.98, 0);
			}
			assertEquals(-Numeros.PARAQUEDAS_DESCE / 20.0, anda.y, 0.001);
			assertEquals(0.1, anda.x, 1e-9, "para os lados ele não freia");
		}
		assertTrue(Uteis.descendo(new Vec3(0, 0.4, 0)).y == 0.4, "subindo, não freia");
	}
}
