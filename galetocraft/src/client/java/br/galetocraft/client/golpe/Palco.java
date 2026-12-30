package br.galetocraft.client.golpe;

import br.galetocraft.dados.Efeitos;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Nos golpes grandes o mundo em volta escurece por um instante, na cor do elemento, e a roda vira um palco. É uma cúpula por trás dos dois:
 * nunca passa na frente dos galetos nem do efeito. Escurece devagar e clareia devagar, para não incomodar quem é sensível.
 */
final class Palco extends Peca {
	private static final int VOLTAS = 24, ANDARES = 8, ACENDE = 9, APAGA = 12;
	/** O máximo que ele tapa do mundo lá atrás. */
	private static final float TAPA = 0.62f;

	private final GaloEntity eu, ele;
	private final int rgb;
	private final float raio;

	private Palco(ClientLevel mundo, GaloEntity eu, GaloEntity ele, int rgb, float raio) {
		super(mundo, null, "neutro", eu.position());
		this.eu = eu;
		this.ele = ele;
		this.rgb = rgb;
		this.raio = raio;
	}

	static void abre(Cena c, String paleta, int dura) {
		final int cor = Efeitos.get().paleta(paleta)[0];
		final double longe = c.eu.position().distanceTo(c.ele.position());
		final Palco p = new Palco(c.mundo, c.eu, c.ele, ARGB.color(255, (cor >> 16 & 255) * 3 / 10, (cor >> 8 & 255) * 3 / 10, (cor & 255) * 3 / 10 + 6), (float) (longe * 0.5 + 4.5 + 1.4 * Math.max(c.corpo(c.eu), c.corpo(c.ele))));
		p.vive(dura + APAGA);
		EfeitosDosGolpes.solta(p);
	}

	@Override
	boolean tapa() {
		return false;
	}

	@Override
	void pinta(Pincel3D b, Vec3 nada) {
		if (b.passada != Pincel3D.Passada.VIDRO)
			return;
		final float t = vida(b.parcial) * vive(), f = Math.min(Mth.clamp(t / ACENDE, 0, 1), Mth.clamp((vive() - t) / APAGA, 0, 1)), quanto = TAPA * f * f * (3 - 2 * f);
		if (quanto < 0.01f)
			return;
		final Vec3 m = eu.getPosition(b.parcial).lerp(ele.getPosition(b.parcial), 0.5).subtract(b.olho);
		final float[][] xyz = new float[2][(VOLTAS + 1) * 3];
		final int[][] cor = new int[2][VOLTAS + 1];
		for (int j = 0; j <= ANDARES; j++) {
			final double alto = Math.PI / 2 * j / ANDARES, h = Math.sin(alto), l = Math.cos(alto);
			final int agora = j % 2;
			for (int i = 0; i <= VOLTAS; i++) {
				final double a = Math.PI * 2 * i / VOLTAS, nx = Math.cos(a) * l, nz = Math.sin(a) * l;
				final double x = m.x + nx * raio, y = m.y + h * raio - 0.3, z = m.z + nz * raio;
				xyz[agora][i * 3] = (float) x;
				xyz[agora][i * 3 + 1] = (float) y;
				xyz[agora][i * 3 + 2] = (float) z;
				// some na beira (onde se olha de raspão) e perto do chão: não se vê onde a cúpula acaba
				final double frente = (x * nx + y * h + z * nz) / Math.max(0.01, Math.sqrt(x * x + y * y + z * z)), beira = Mth.clamp(frente * 1.7, 0, 1), chao = Mth.clamp(j / 2.0, 0, 1);
				cor[agora][i] = (int) (255 * quanto * beira * beira * (3 - 2 * beira) * chao) << 24 | rgb & 0xFFFFFF;
			}
			if (j == 0)
				continue;
			for (int i = 0; i < VOLTAS; i++) {
				final int[] c0 = cor[1 - agora], c1 = cor[agora];
				if (((c0[i] | c0[i + 1] | c1[i] | c1[i + 1]) & 0xFF000000) == 0)
					continue;
				b.faces++;
				canto(b, xyz[1 - agora], c0, i);
				canto(b, xyz[1 - agora], c0, i + 1);
				canto(b, xyz[agora], c1, i + 1);
				canto(b, xyz[agora], c1, i);
			}
		}
	}

	private static void canto(Pincel3D b, float[] p, int[] cor, int i) {
		b.ponto(p[i * 3], p[i * 3 + 1], p[i * 3 + 2], cor[i], 0.5f, 0.5f, 0xF000F0);
	}
}
