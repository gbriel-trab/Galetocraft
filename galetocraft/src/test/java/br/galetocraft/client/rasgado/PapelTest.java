package br.galetocraft.client.rasgado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import br.galetocraft.rasgado.Mesa;
import org.junit.jupiter.api.Test;

/** O papel rasgado em quatro: nenhum ponto se perde nem aparece duas vezes, e os pedaços juntos dão a folha. */
class PapelTest {
	private static final int F = Papel.FOLHA, Q = Papel.QUARTO, S = Papel.SOBRA, L = Papel.QUADRO;

	@Test
	void osQuatroPedacosDaoAFolha() {
		for (long semente : new long[] { 1, 77, -4000, 123456789 }) {
			final int[] folha = new int[F * F];
			final Random r = new Random(5);
			for (int i = 0; i < folha.length; i++)
				folha[i] = 0xFF000000 | r.nextInt(0x800000);
			final int[][] p = Papel.rasgar(folha, semente);
			assertEquals(Mesa.PEDACOS + 1, p.length);
			int iguais = 0, tortos = 0;
			for (int y = 0; y < F; y++)
				for (int x = 0; x < F; x++) {
					int donos = 0;
					for (int d = 0; d < Mesa.PEDACOS; d++) {
						final int px = x - (d & 1) * Q + S, py = y - (d >> 1) * Q + S;
						if (px < 0 || py < 0 || px >= L || py >= L || p[d][py * L + px] == 0)
							continue;
						donos++;
						if (p[d][py * L + px] == folha[y * F + x])
							iguais++;
						if (d != (x >= Q ? 1 : 0) + (y >= Q ? 2 : 0))
							tortos++;
					}
					assertEquals(1, donos, "ponto " + x + " " + y);
				}
			assertTrue(iguais > F * F * 0.94, "só a beira do rasgo muda de cor: " + iguais);
			assertTrue(tortos > 60, "o rasgo não é uma linha reta: " + tortos);
			int pintados = 0;
			for (int d = 0; d < Mesa.PEDACOS; d++)
				for (int c : p[d])
					pintados += c != 0 ? 1 : 0;
			assertEquals(F * F, pintados, "nada pintado fora da folha");
		}
	}
}
