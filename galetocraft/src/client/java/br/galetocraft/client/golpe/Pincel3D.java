package br.galetocraft.client.golpe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Uma passada de desenho dos efeitos: primeiro o que é sólido, depois o que é transparente. Sabe pôr no mundo um modelo de cubinhos ou uma caixa solta. */
final class Pincel3D {
	/** Os tons 6 e 7 deixam ver o que está atrás. */
	private static final float VE_ATRAS = 0.42f;

	private final PoseStack.Pose onde;
	private final VertexConsumer tinta;
	final Vec3 olho;
	final boolean transparente;
	final float parcial;
	private final Vector3f v = new Vector3f();
	private final float[] luz = new float[6];

	Pincel3D(PoseStack.Pose onde, VertexConsumer tinta, Vec3 olho, boolean transparente, float parcial) {
		this.onde = onde;
		this.tinta = tinta;
		this.olho = olho;
		this.transparente = transparente;
		this.parcial = parcial;
	}

	/** A sombra de uma face virada para lá, como nos blocos do jogo. O que brilha sozinho escurece menos. */
	private static float sombra(float nx, float ny, float nz, boolean acesa) {
		final float s = nx * nx * 0.7f + nz * nz * 0.84f + ny * ny * (ny > 0 ? 1 : 0.55f);
		return acesa ? 1 - (1 - s) * 0.6f : s;
	}

	private static int escurece(int rgb, float s, int alfa) {
		return alfa << 24 | Math.min(255, (int) ((rgb >> 16 & 255) * s)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * s)) << 8 | Math.min(255, (int) ((rgb & 255) * s));
	}

	/** @param opaco menos de 1 desenha tudo na passada transparente */
	/** Quantas faces este pincel já desenhou. */
	int faces;

	void modelo(Modelo.Quadro q, int[] paleta, Vec3 p, Quaternionf giro, float tam, boolean acesa, int brilho, float opaco) {
		final boolean todo = opaco < 0.99f;
		final int de = transparente ? todo ? 0 : q.solidas() : 0, ate = transparente ? q.faces() : todo ? 0 : q.solidas();
		if (de >= ate || tam < 0.002f)
			return;
		faces += ate - de;
		for (int f = 0; f < 6; f++) {
			v.set(Modelo.FACES[f][0], Modelo.FACES[f][1], Modelo.FACES[f][2]).rotate(giro);
			luz[f] = sombra(v.x, v.y, v.z, acesa);
		}
		final float x = (float) (p.x - olho.x), y = (float) (p.y - olho.y), z = (float) (p.z - olho.z);
		final float[] c = q.cantos();
		int antes = -1, tinge = 0;
		for (int i = de; i < ate; i++) {
			final int tom = q.tom()[i], chave = tom * 8 + q.face()[i];
			if (chave != antes) {
				antes = chave;
				tinge = escurece(paleta[tom > 5 ? tom - 4 : tom - 1], luz[q.face()[i]], Mth.clamp((int) (255 * opaco * (tom > 5 ? VE_ATRAS : 1)), 0, 255));
			}
			for (int k = i * 12; k < i * 12 + 12; k += 3) {
				v.set(c[k] * tam, c[k + 1] * tam, c[k + 2] * tam).rotate(giro);
				ponto(x + v.x, y + v.y, z + v.z, tinge, brilho);
			}
		}
	}

	/** Uma caixa qualquer: o meio e os três braços (meia largura para cada lado). */
	void caixa(Vec3 meio, Vec3 a, Vec3 b, Vec3 c, int rgb, boolean acesa, int brilho, float opaco) {
		if (opaco < 0.99f != transparente)
			return;
		faces += 6;
		final float x = (float) (meio.x - olho.x), y = (float) (meio.y - olho.y), z = (float) (meio.z - olho.z);
		final Vec3[] e = { a, b, c };
		for (int f = 0; f < 6; f++) {
			final Vec3 n = e[f / 2].scale(f % 2 == 0 ? 1 : -1), u = e[(f / 2 + 1) % 3], w = e[(f / 2 + 2) % 3];
			final double longe = n.length();
			if (longe < 1e-5)
				continue;
			final int tinge = escurece(rgb, sombra((float) (n.x / longe), (float) (n.y / longe), (float) (n.z / longe), acesa), Mth.clamp((int) (255 * opaco), 0, 255));
			for (int k = 0; k < 4; k++) {
				final int q = f % 2 == 0 ? k : 3 - k;
				final double su = q == 1 || q == 2 ? 1 : -1, sw = q >= 2 ? 1 : -1;
				ponto((float) (x + n.x + u.x * su + w.x * sw), (float) (y + n.y + u.y * su + w.y * sw), (float) (z + n.z + u.z * su + w.z * sw), tinge, brilho);
			}
		}
	}

	private void ponto(float x, float y, float z, int argb, int brilho) {
		tinta.addVertex(onde, x, y, z).setColor(argb).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(brilho).setNormal(onde, 0, 1, 0);
	}
}
