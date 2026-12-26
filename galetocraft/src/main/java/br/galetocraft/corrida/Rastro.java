package br.galetocraft.corrida;

import java.io.ByteArrayOutputStream;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Por onde alguém correu, para a sombra correr de novo: um ponto a cada {@link #CADA} passos, contado da largada, em sete bytes (x, y e z em
 * dezesseis avos de bloco e o giro em 256 partes). Uma volta de quarenta segundos dá um quilo e meio.
 */
public final class Rastro {
	/** De quantos em quantos passos um ponto fica anotado: cinco por segundo. */
	public static final int CADA = 4;
	/** Depois de noventa segundos ninguém anota mais: a sombra some ali. */
	public static final int LIMITE = 90 * 20;
	private static final int BYTES = 7;
	/** O tamanho do maior rastro que existe, em bytes. */
	public static final int MAIOR = (LIMITE / CADA + 2) * BYTES;

	private final byte[] pontos;

	public Rastro(byte[] pontos) {
		this.pontos = pontos;
	}

	/** Quem anota, passo a passo. O ponto da largada é o primeiro. */
	public static final class Caneta {
		private final ByteArrayOutputStream folha = new ByteArrayOutputStream(1500);
		private int passos;

		public Caneta(Vec3 longe, float giro) {
			ponto(longe, giro);
		}

		private void ponto(Vec3 longe, float giro) {
			for (double v : new double[] { longe.x, longe.y, longe.z }) {
				final int n = Mth.clamp((int) Math.round(v * 16), Short.MIN_VALUE, Short.MAX_VALUE);
				folha.write(n >> 8);
				folha.write(n);
			}
			folha.write(Math.round(Mth.wrapDegrees(giro) * 256 / 360));
		}

		/** Mais um passo. {@code longe} = quanto ele está da largada. */
		public void passo(Vec3 longe, float giro) {
			if (++passos % CADA == 0 && passos <= LIMITE)
				ponto(longe, giro);
		}

		public byte[] fechar() {
			return folha.toByteArray();
		}
	}

	public int quantos() {
		return pontos.length / BYTES;
	}

	/** Até que passo ele sabe o caminho. */
	public int fim() {
		return Math.max(0, quantos() - 1) * CADA;
	}

	private Vec3 ponto(int i) {
		final int b = Mth.clamp(i, 0, quantos() - 1) * BYTES;
		return new Vec3(numero(b), numero(b + 2), numero(b + 4));
	}

	private double numero(int b) {
		return (short) ((pontos[b] & 255) << 8 | pontos[b + 1] & 255) / 16.0;
	}

	/** Quanto ele estava da largada neste passo (pode ser quebrado), numa curva só entre os pontos. */
	public Vec3 longe(double passo) {
		if (quantos() == 0)
			return Vec3.ZERO;
		final double p = Mth.clamp(passo, 0, fim()) / CADA;
		final int i = Mth.floor(p);
		final float t = (float) (p - i);
		final Vec3 a = ponto(i - 1), b = ponto(i), c = ponto(i + 1), d = ponto(i + 2);
		return new Vec3(curva(t, a.x, b.x, c.x, d.x), curva(t, a.y, b.y, c.y, d.y), curva(t, a.z, b.z, c.z, d.z));
	}

	private static double curva(float t, double a, double b, double c, double d) {
		return b + Mth.catmullrom(t, (float) (a - b), 0, (float) (c - b), (float) (d - b));
	}

	public float giro(double passo) {
		if (quantos() == 0)
			return 0;
		final double p = Mth.clamp(passo, 0, fim()) / CADA;
		final int i = Mth.floor(p);
		return Mth.rotLerp((float) (p - i), grau(i), grau(i + 1));
	}

	/** O mesmo caminho em outro ritmo: com 0,97 ele leva três por cento menos tempo. */
	byte[] noRitmo(double k) {
		final Caneta c = new Caneta(longe(0), giro(0));
		for (int i = 1; i <= Math.round(fim() * k); i++)
			c.passo(longe(i / k), giro(i / k));
		return c.fechar();
	}

	private float grau(int i) {
		return pontos[Mth.clamp(i, 0, quantos() - 1) * BYTES + BYTES - 1] * 360f / 256;
	}
}
