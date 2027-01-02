package br.galetocraft.client.golpe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Uma passada de desenho dos efeitos: o que é sólido, o que é feito dos blocos do lugar, o que deixa ver atrás e a luz. Sabe pôr no mundo
 * um desenho de cubinhos ou uma caixa solta, e não perde tempo com as faces que estão de costas para quem vê.
 */
final class Pincel3D {
	/** SOLIDO e VIDRO usam a tinta branca; BLOCO, a textura dos blocos; LUZ só soma claridade ao que já está desenhado. */
	enum Passada { SOLIDO, BLOCO, VIDRO, LUZ }

	/** O quanto se vê dos tons transparentes. */
	private static final float VE_ATRAS = 0.42f;

	private final Matrix4f onde;
	/** O desenho já sai no lugar certo e a matriz não faz nada: dá para pular a conta. */
	private final boolean reto;
	private final VertexConsumer tinta;
	final Vec3 olho;
	final Passada passada;
	final boolean transparente;
	final float parcial;
	/** A Rinha acelerada pede que nenhum desenho pisque ({@link EfeitosDosGolpes#calmos}); o de um golpe calmo não pisca nunca. */
	final boolean todosCalmos;
	boolean calmo;
	/** Quantas faces este pincel já desenhou. */
	int faces;
	private final Vector3f v = new Vector3f();
	private final Vector3f[] eixos = { new Vector3f(), new Vector3f(), new Vector3f() };
	private final int[] cores = new int[15];

	Pincel3D(PoseStack.Pose onde, VertexConsumer tinta, Vec3 olho, Passada passada, float parcial) {
		this.onde = onde.pose();
		this.reto = (this.onde.properties() & Matrix4fc.PROPERTY_IDENTITY) != 0;
		this.tinta = tinta;
		this.olho = olho;
		this.passada = passada;
		this.transparente = passada == Passada.VIDRO;
		this.parcial = parcial;
		this.todosCalmos = this.calmo = EfeitosDosGolpes.calmos();
	}

	/** A sombra de uma face virada para lá, como nos blocos do jogo. O que brilha sozinho escurece menos. */
	static float sombra(float nx, float ny, float nz, boolean acesa) {
		final float s = nx * nx * 0.7f + nz * nz * 0.84f + ny * ny * (ny > 0 ? 1 : 0.55f);
		return acesa ? 1 - (1 - s) * 0.6f : s;
	}

	static int escurece(int rgb, float s, int alfa) {
		return alfa << 24 | Math.min(255, (int) ((rgb >> 16 & 255) * s)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * s)) << 8 | Math.min(255, (int) ((rgb & 255) * s));
	}

	/** Um desenho de cubinhos com a cara, o giro e o tamanho que se quiser. Menos de 1 em {@code opaco}: tudo na passada transparente. */
	void modelo(Modelo m, Modelo.Quadro q, int[] paleta, Vec3 p, Quaternionf giro, float tam, float[] forma, boolean acesa, int brilho, float opaco) {
		final boolean todo = opaco < 0.99f;
		if (passada == Passada.BLOCO || passada == Passada.LUZ || tam < 0.002f)
			return;
		final int primeiro = transparente ? todo ? 0 : 6 : 0, ultimo = transparente ? 12 : todo ? 0 : 6;
		if (primeiro >= ultimo || q.de()[primeiro] == q.de()[ultimo])
			return;
		final float cubo = q.cubinho() * tam;
		eixos[0].set(cubo * forma[0], 0, 0).rotate(giro);
		eixos[1].set(0, cubo * forma[1], 0).rotate(giro);
		eixos[2].set(0, 0, cubo * forma[2]).rotate(giro);
		final int[] d = q.medidas();
		final float mx = d[0] / 2f, my = m.chao ? 0 : d[1] / 2f, mz = d[2] / 2f;
		final float ox = (float) (p.x - olho.x) - eixos[0].x * mx - eixos[1].x * my - eixos[2].x * mz;
		final float oy = (float) (p.y - olho.y) - eixos[0].y * mx - eixos[1].y * my - eixos[2].y * mz;
		final float oz = (float) (p.z - olho.z) - eixos[0].z * mx - eixos[1].z * my - eixos[2].z * mz;
		for (int g = primeiro; g < ultimo; g++) {
			final int face = g % 6, ini = q.de()[g], fim = q.de()[g + 1];
			if (ini == fim)
				continue;
			final Vector3f a = eixos[face / 2], u = eixos[(face / 2 + 1) % 3], w = eixos[(face / 2 + 2) % 3];
			final float sinal = face % 2 == 0 ? 1 : -1, longe = a.length();
			if (longe < 1e-6f)
				continue;
			// a face está de frente quando quem vê fica do lado para onde ela olha
			final float base = a.x * ox + a.y * oy + a.z * oz, passo = longe * longe;
			final float luz = sombra(a.x * sinal / longe, a.y * sinal / longe, a.z * sinal / longe, acesa);
			for (int t = 1; t < 15; t++)
				cores[t] = escurece(tinta(paleta, qual(paleta, t)), luz, Mth.clamp((int) (255 * opaco * (t == 6 || t == 7 || t > 12 ? VE_ATRAS : 1)), 0, 255));
			final byte[] f = q.faces();
			for (int i = ini; i < fim; i += 6) {
				final int k = f[i];
				if ((base + k * passo) * sinal >= 0)
					continue;
				faces++;
				final int du = f[i + 1], dv = f[i + 2], lu = f[i + 3], lv = f[i + 4], c = cores[f[i + 5]];
				final float x = ox + a.x * k + u.x * du + w.x * dv, y = oy + a.y * k + u.y * du + w.y * dv, z = oz + a.z * k + u.z * du + w.z * dv;
				final float ux = u.x * lu, uy = u.y * lu, uz = u.z * lu, wx = w.x * lv, wy = w.y * lv, wz = w.z * lv;
				ponto(x, y, z, c, brilho);
				if (sinal > 0)
					ponto(x + ux, y + uy, z + uz, c, brilho);
				else
					ponto(x + wx, y + wy, z + wz, c, brilho);
				ponto(x + ux + wx, y + uy + wy, z + uz + wz, c, brilho);
				if (sinal > 0)
					ponto(x + wx, y + wy, z + wz, c, brilho);
				else
					ponto(x + ux, y + uy, z + uz, c, brilho);
			}
		}
	}

	/** A cor como ela sai deste pincel: com menos brilho, se a peça é calma. Quem não pinta por {@link #modelo} nem {@link #caixa} chama isto. */
	int tinta(int rgb) {
		return calmo ? acalma(rgb) : rgb;
	}

	/** O mesmo com uma cor da paleta, puxando para a cor viva dela no lugar do cinza: a espuma calma fica azul-clara, e a faísca calma, alaranjada. A luz é a mesma de {@link #acalma}. */
	int tinta(int[] paleta, int i) {
		final int rgb = paleta[i], viva = paleta[i < 5 || paleta.length < 8 ? 2 : 7];
		final float luz = luz(rgb), alvo = CALMA + (luz - CALMA) * 0.25f, dela = luz(viva);
		if (!calmo || luz <= CALMA || dela >= alvo || luz - dela < 0.01f)
			return tinta(rgb);
		return ARGB.srgbLerp(0.65f, acalma(rgb), ARGB.srgbLerp((alvo - dela) / (luz - dela), viva, rgb)) & 0xFFFFFF;
	}

	private static float luz(int rgb) {
		return (0.3f * (rgb >> 16 & 255) + 0.59f * (rgb >> 8 & 255) + 0.11f * (rgb & 255)) / 255;
	}

	/** Aproxima a cor de um cinza médio dela mesma: o claro escurece bastante, e o escuro quase não muda. */
	private static int acalma(int rgb) {
		final int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
		final float luz = luz(rgb), s = luz <= CALMA ? 1 : (CALMA + (luz - CALMA) * 0.25f) / luz;
		return (int) (r * s) << 16 | (int) (g * s) << 8 | (int) (b * s);
	}

	private static final float CALMA = 0.45f;

	private static int qual(int[] paleta, int tom) {
		final int t = tom < 6 ? tom - 1 : tom < 8 ? tom - 4 : tom < 13 ? tom - 3 : tom - 6;
		return t < paleta.length ? t : t - 5;
	}

	/** Uma caixa qualquer: o meio e os três braços (meia largura para cada lado). */
	void caixa(Vec3 meio, Vec3 a, Vec3 b, Vec3 c, int rgb, boolean acesa, int brilho, float opaco) {
		if (passada == Passada.BLOCO || passada == Passada.LUZ || opaco < 0.99f != transparente)
			return;
		final float x = (float) (meio.x - olho.x), y = (float) (meio.y - olho.y), z = (float) (meio.z - olho.z);
		final Vec3[] e = { a, b, c };
		for (int f = 0; f < 6; f++) {
			final Vec3 n = e[f / 2].scale(f % 2 == 0 ? 1 : -1), u = e[(f / 2 + 1) % 3], w = e[(f / 2 + 2) % 3];
			final double longe = n.length();
			if (longe < 1e-5)
				continue;
			faces++;
			final int tinge = escurece(tinta(rgb), sombra((float) (n.x / longe), (float) (n.y / longe), (float) (n.z / longe), acesa), Mth.clamp((int) (255 * opaco), 0, 255));
			for (int k = 0; k < 4; k++) {
				final int q = f % 2 == 0 ? k : 3 - k;
				final double su = q == 1 || q == 2 ? 1 : -1, sw = q >= 2 ? 1 : -1;
				ponto((float) (x + n.x + u.x * su + w.x * sw), (float) (y + n.y + u.y * su + w.y * sw), (float) (z + n.z + u.z * su + w.z * sw), tinge, brilho);
			}
		}
	}

	/** Um lado de um cubinho alinhado com o mundo: {@code face} é a direção (+x, −x, +y, −y, +z, −z), {@code c} o tamanho dele. */
	void lado(int face, float x, float y, float z, float c, int argb, int brilho) {
		faces++;
		final float q = face % 2 == 0 ? c : 0;
		// os cantos giram para o lado de fora: uma face virada ao contrário sairia escura
		for (int k = 0; k < 4; k++) {
			final int n = face % 2 == 0 ? k : 3 - k;
			final float a = n == 1 || n == 2 ? c : 0, d = n >= 2 ? c : 0;
			switch (face / 2) {
				case 0 -> ponto(x + q, y + a, z + d, argb, brilho);
				case 1 -> ponto(x + d, y + q, z + a, argb, brilho);
				default -> ponto(x + a, y + d, z + q, argb, brilho);
			}
		}
	}

	/** Uma bola de cubinhos que só soma claridade. */
	void claridade(Modelo m, Modelo.Quadro q, Vec3 p, float tam, int argb) {
		final float c = q.cubinho() * tam;
		final int[] d = q.medidas();
		final float ox = (float) (p.x - olho.x) - c * d[0] / 2, oy = (float) (p.y - olho.y) - c * d[1] / 2, oz = (float) (p.z - olho.z) - c * d[2] / 2;
		final byte[] f = q.faces();
		for (int face = 0; face < 6; face++) {
			final int a = face / 2;
			final float o = a == 0 ? ox : a == 1 ? oy : oz, sinal = face % 2 == 0 ? 1 : -1;
			for (int i = q.de()[face]; i < q.de()[face + 1]; i += 6) {
				if ((o + f[i] * c) * sinal >= 0)
					continue;
				faces++;
				final float k = o + f[i] * c, u0 = (a == 0 ? oy : a == 1 ? oz : ox) + f[i + 1] * c, v0 = (a == 0 ? oz : a == 1 ? ox : oy) + f[i + 2] * c, u1 = u0 + f[i + 3] * c, v1 = v0 + f[i + 4] * c;
				canto(a, k, u0, v0, argb);
				canto(a, k, sinal > 0 ? u1 : u0, sinal > 0 ? v0 : v1, argb);
				canto(a, k, u1, v1, argb);
				canto(a, k, u0, v0, argb);
				canto(a, k, u1, v1, argb);
				canto(a, k, sinal > 0 ? u0 : u1, sinal > 0 ? v1 : v0, argb);
			}
		}
	}

	private void canto(int eixo, float k, float u, float w, int argb) {
		claro(eixo == 0 ? k : eixo == 1 ? w : u, eixo == 0 ? u : eixo == 1 ? k : w, eixo == 0 ? w : eixo == 1 ? u : k, argb);
	}

	/** Um quadrado de claridade deitado no chão. */
	void poca(float x, float y, float z, float c, int argb) {
		if (y >= 0)
			return;
		faces++;
		claro(x, y, z, argb);
		claro(x, y, z + c, argb);
		claro(x + c, y, z + c, argb);
		claro(x, y, z, argb);
		claro(x + c, y, z + c, argb);
		claro(x + c, y, z, argb);
	}

	private void ponto(float x, float y, float z, int argb, int brilho) {
		ponto(x, y, z, argb, 0.5f, 0.5f, brilho);
	}

	/** Um canto de uma face com textura. */
	void ponto(float x, float y, float z, int argb, float tu, float tv, int brilho) {
		if (reto)
			tinta.addVertex(x, y, z, argb, tu, tv, OverlayTexture.NO_OVERLAY, brilho, 0, 1, 0);
		else {
			onde.transformPosition(v.set(x, y, z));
			tinta.addVertex(v.x, v.y, v.z, argb, tu, tv, OverlayTexture.NO_OVERLAY, brilho, 0, 1, 0);
		}
	}

	/** Um canto na passada da luz, que só tem lugar e cor (e três cantos por vez). */
	void claro(float x, float y, float z, int argb) {
		if (reto)
			tinta.addVertex(x, y, z).setColor(argb);
		else {
			onde.transformPosition(v.set(x, y, z));
			tinta.addVertex(v.x, v.y, v.z).setColor(argb);
		}
	}
}
