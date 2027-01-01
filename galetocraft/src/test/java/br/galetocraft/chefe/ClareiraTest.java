package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** A escolha do chão de um chefe, em terrenos de mentira. */
class ClareiraTest {
	/** Um terreno plano e bom; cada teste muda o que quer. */
	private static class Plano implements Clareira.Terreno {
		@Override
		public int chao(int x, int z) {
			return 70;
		}

		@Override
		public boolean bom(int x, int z) {
			return true;
		}

		@Override
		public boolean coberto(int x, int z) {
			return false;
		}

		@Override
		public boolean boca(int x, int z) {
			return false;
		}
	}

	private static BlockPos achar(Clareira.Terreno t, boolean boca) {
		return Clareira.melhor(t, 1000, -400, boca);
	}

	@Test
	void noChaoPlanoFicaNoMeio() {
		assertEquals(new BlockPos(1000, 70, -400), achar(new Plano(), false));
	}

	@Test
	void ondeTudoEAguaNaoHaLugar() {
		assertNull(achar(new Plano() {
			@Override
			public boolean bom(int x, int z) {
				return false;
			}
		}, false));
	}

	@Test
	void fogeDaBeiraDaAgua() {
		final BlockPos p = achar(new Plano() {
			@Override
			public boolean bom(int x, int z) {
				return x > 1010;
			}
		}, false);
		assertNotNull(p);
		assertTrue(p.getX() >= 1010 + Clareira.RAIO && p.getX() < 1020, "" + p);
	}

	/** Numa encosta de um degrau por bloco, só o patamar serve. */
	@Test
	void naLadeiraAchaOPatamar() {
		final BlockPos p = achar(new Plano() {
			@Override
			public int chao(int x, int z) {
				return Math.hypot(x - 1014, z + 390) < 7 ? 84 : 70 + (x - 1000);
			}
		}, false);
		assertNotNull(p);
		assertEquals(84, p.getY());
		assertTrue(Math.hypot(p.getX() - 1014, p.getZ() + 390) < 3, "" + p);
	}

	@Test
	void prefereOCeuAbertoACopaDasArvores() {
		final BlockPos p = achar(new Plano() {
			@Override
			public boolean coberto(int x, int z) {
				return Math.hypot(x - 985, z + 400) > 6;
			}
		}, false);
		assertNotNull(p);
		assertTrue(Math.hypot(p.getX() - 985, p.getZ() + 400) < 3, "" + p);
	}

	/** Perto da boca da caverna, mas não em cima dela: debaixo de teto a arena não se desenha. */
	@Test
	void ficaNaFrenteDaBocaDaCaverna() {
		final Clareira.Terreno t = new Plano() {
			@Override
			public boolean boca(int x, int z) {
				return Math.abs(x - 1018) <= 1 && Math.abs(z + 382) <= 1;
			}
		};
		assertEquals(new BlockPos(1000, 70, -400), achar(t, false), "os outros não ligam para ela");
		final BlockPos p = achar(t, true);
		assertNotNull(p);
		final double longe = Math.hypot(p.getX() - 1018, p.getZ() + 382);
		assertTrue(longe >= 4 && longe <= 9, p + " a " + longe);
	}

	@Test
	void oMelhorPontoQueNaoPassaNaProvaCedeAVezAoVizinho() {
		final Clareira.Terreno t = new Plano();
		final BlockPos livre = Clareira.melhor(t, 0, 0, 3, false);
		final BlockPos outro = Clareira.melhor(t, 0, 0, 3, false, p -> !p.equals(livre));
		assertNotNull(outro);
		assertNotEquals(livre, outro);
		assertTrue(outro.closerThan(livre, 4), "o mais perto que dá: " + livre + " → " + outro);
		assertNull(Clareira.melhor(t, 0, 0, 3, false, p -> false));
	}
}
