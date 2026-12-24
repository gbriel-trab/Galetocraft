package br.galetocraft.client.mapa;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * De onde o mapa olha o mundo.
 *
 * @param x    o meio do mapa, em pixels da tela (blocos vezes o zoom). Inteiro, para o chão não tremer quando a pessoa anda
 * @param giro quanto o mapa está virado, em radianos no sentido do relógio; 0 = norte em cima
 */
public record Vista(double x, double z, Zoom zoom, float giro) {
	public static Vista de(double blocoX, double blocoZ, Zoom zoom, float giro) {
		return new Vista(Math.rint(blocoX * zoom.vezes()), Math.rint(blocoZ * zoom.vezes()), zoom, giro);
	}

	/** Onde este ponto do mundo cai, em pixels a partir do meio do mapa. */
	public Ponto ponto(double blocoX, double blocoZ) {
		final double dx = Math.rint(blocoX * zoom.vezes()) - x, dz = Math.rint(blocoZ * zoom.vezes()) - z;
		if (giro == 0)
			return new Ponto(aperta(dx), aperta(dz));
		final float c = Mth.cos(giro), s = Mth.sin(giro);
		return new Ponto(aperta(dx * c - dz * s), aperta(dx * s + dz * c));
	}

	public Ponto ponto(Vec3 onde) {
		return ponto(onde.x, onde.z);
	}

	/** O que está do outro lado do mundo não pode dar a volta no número. */
	private static int aperta(double v) {
		return (int) Math.rint(Math.clamp(v, -1e8, 1e8));
	}

	/** Que ponto do mundo está neste lugar do mapa (com o norte em cima). */
	public double blocoX(double px) {
		return (x + px) / zoom.vezes();
	}

	public double blocoZ(double pz) {
		return (z + pz) / zoom.vezes();
	}

	public record Ponto(int x, int y) {
		public double longe() {
			return Math.hypot(x, y);
		}

		/** O rumo deste ponto visto do meio: em radianos, 0 em cima, no sentido do relógio. */
		public float rumo() {
			return (float) Math.atan2(x, -y);
		}

		/** Neste mesmo rumo, a esta distância do meio. */
		public Ponto a(double raio) {
			final double l = Math.max(1, longe());
			return new Ponto((int) Math.rint(x * raio / l), (int) Math.rint(y * raio / l));
		}
	}
}
