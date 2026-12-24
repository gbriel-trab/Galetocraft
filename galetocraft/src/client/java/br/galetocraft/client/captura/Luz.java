package br.galetocraft.client.captura;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pinceladas de cor e de luz no mundo, sempre de frente para a câmera e macias nas beiradas. Há dois jeitos de pintar: tinta
 * ({@code RenderTypes.debugQuads}: cobre o que está atrás, aparece até no céu claro) e brilho ({@code RenderTypes.dragonRays}:
 * só clareia). Nenhum dos dois esconde o que vier depois.
 */
final class Luz {
	private final PoseStack.Pose pose;
	private final VertexConsumer v;
	private final Vec3 camera, direita, cima;
	private final boolean brilho;
	private final double chao;

	Luz(PoseStack.Pose pose, VertexConsumer v, Vec3 camera, Quaternionf olhar, boolean brilho) {
		this(pose, v, camera, new Vec3(olhar.transform(new Vector3f(1, 0, 0))), new Vec3(olhar.transform(new Vector3f(0, 1, 0))), brilho, Double.NEGATIVE_INFINITY);
	}

	private Luz(PoseStack.Pose pose, VertexConsumer v, Vec3 camera, Vec3 direita, Vec3 cima, boolean brilho, double chao) {
		this.pose = pose;
		this.v = v;
		this.camera = camera;
		this.direita = direita;
		this.cima = cima;
		this.brilho = brilho;
		this.chao = chao;
	}

	/** A mesma luz em cima deste chão: em vez de ser cortada por ele, ela se apaga antes. */
	Luz sobre(double chao) {
		return new Luz(this.pose, this.v, this.camera, this.direita, this.cima, this.brilho, chao);
	}

	/** A beirada de uma luz, trazida para o chão se ficaria embaixo dele. */
	private Vec3 noChao(Vec3 centro, Vec3 beira) {
		return beira.y >= this.chao || centro.y <= this.chao ? beira : centro.lerp(beira, (centro.y - this.chao) / (centro.y - beira.y));
	}

	/** A cor com esta força, de 0 a 1. */
	static int cor(int rgb, double forca) {
		return Math.round(255 * (float) Math.clamp(forca, 0, 1)) << 24 | rgb & 0xFFFFFF;
	}

	private void ponto(Vec3 p, int cor) {
		this.v.addVertex(this.pose, (float) (p.x - this.camera.x), (float) (p.y - this.camera.y), (float) (p.z - this.camera.z)).setColor(cor);
	}

	/** Quatro cantos em volta, cada um com a sua cor. */
	private void face(Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc, Vec3 d, int cd) {
		if (!this.brilho) {
			ponto(a, ca);
			ponto(b, cb);
			ponto(c, cc);
			ponto(d, cd);
			return;
		}
		triangulo(a, ca, b, cb, c, cc);
		triangulo(a, ca, c, cc, d, cd);
	}

	/** O brilho só desenha a frente de cada triângulo: vão os dois lados. */
	private void triangulo(Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc) {
		ponto(a, ca);
		ponto(b, cb);
		ponto(c, cc);
		ponto(a, ca);
		ponto(c, cc);
		ponto(b, cb);
	}

	/** Uma fita por estes pontos: cheia no meio e transparente nas beiradas. {@code meia}: a meia largura em cada ponto; {@code forca}: de 0 a 1. */
	void fita(Vec3[] pontos, double[] meia, int rgb, double[] forca) {
		Vec3 ladoAntes = null;
		for (int i = 0; i < pontos.length; i++) {
			final Vec3 rumo = pontos[Math.min(i + 1, pontos.length - 1)].subtract(pontos[Math.max(i - 1, 0)]);
			final Vec3 lado = rumo.cross(pontos[i].subtract(this.camera)).normalize().scale(meia[i]);
			if (i > 0) {
				final Vec3 p = pontos[i - 1], q = pontos[i];
				final int cp = cor(rgb, forca[i - 1]), cq = cor(rgb, forca[i]), nada = rgb & 0xFFFFFF;
				face(p.subtract(ladoAntes), nada, p, cp, q, cq, q.subtract(lado), nada);
				face(p, cp, p.add(ladoAntes), nada, q.add(lado), nada, q, cq);
			}
			ladoAntes = lado;
		}
	}

	/** Uma bola de luz: forte no meio, some na beirada. */
	void bola(Vec3 centro, double raio, int rgb, double forca) {
		final int lados = 14, meio = cor(rgb, forca), nada = rgb & 0xFFFFFF;
		for (int i = 0; i < lados; i += 2)
			face(centro, meio, na(centro, raio, i, lados), nada, na(centro, raio, i + 1, lados), nada, na(centro, raio, i + 2, lados), nada);
	}

	private Vec3 na(Vec3 centro, double raio, double i, int lados) {
		final float a = (float) (i * Math.PI * 2 / lados);
		return noChao(centro, centro.add(this.direita.scale(Mth.cos(a) * raio)).add(this.cima.scale(Mth.sin(a) * raio)));
	}

	/** Uma estrela de raios finos, de frente para a câmera. */
	void estrela(Vec3 centro, double raio, int raios, double giro, int rgb, double forca) {
		final int meio = cor(rgb, forca), nada = rgb & 0xFFFFFF;
		for (int i = 0; i < raios; i++) {
			final double a = giro + i * Math.PI * 2 / raios, r = raio * (i % 2 == 0 ? 1 : 0.62);
			final Vec3 rumo = this.direita.scale(Math.cos(a)).add(this.cima.scale(Math.sin(a))), lado = this.direita.scale(-Math.sin(a)).add(this.cima.scale(Math.cos(a))).scale(raio * 0.07);
			final Vec3 ponta = noChao(centro, centro.add(rumo.scale(r))), ombro = centro.lerp(ponta, 0.22);
			face(centro, meio, ombro.add(lado), nada, ponta, nada, ombro.subtract(lado), nada);
		}
	}

	/** Um anel deitado no ar, claro no meio da grossura. */
	void anelDeitado(Vec3 centro, double raio, double meia, int rgb, double forca) {
		anel(centro, new Vec3(1, 0, 0), new Vec3(0, 0, 1), raio, meia, rgb, forca, 1, Double.NEGATIVE_INFINITY);
	}

	/** Um anel em pé, de frente para a câmera; {@code quanto}: a parte da volta, no sentido do relógio, a partir do alto. */
	void anelEmPe(Vec3 centro, double raio, double meia, int rgb, double forca, double quanto) {
		anel(centro, this.cima, this.direita, raio, meia, rgb, forca, quanto, this.chao);
	}

	/** Perto do chão ele vai sumindo, para não acabar num corte. */
	private void anel(Vec3 centro, Vec3 x, Vec3 y, double raio, double meia, int rgb, double forca, double quanto, double chao) {
		final int lados = 32, nada = rgb & 0xFFFFFF;
		for (int i = 0; i < lados; i++) {
			final double a = Math.min(quanto, (double) i / lados) * Math.PI * 2, b = Math.min(quanto, (i + 1.0) / lados) * Math.PI * 2;
			if (a >= b)
				return;
			final Vec3 da = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), db = x.scale(Math.cos(b)).add(y.scale(Math.sin(b)));
			final Vec3 pa = centro.add(da.scale(raio)), pb = centro.add(db.scale(raio));
			final int ca = cor(rgb, forca * Math.clamp((pa.y - chao) / 0.7, 0, 1)), cb = cor(rgb, forca * Math.clamp((pb.y - chao) / 0.7, 0, 1));
			face(centro.add(da.scale(raio - meia)), nada, pa, ca, pb, cb, centro.add(db.scale(raio - meia)), nada);
			face(pa, ca, centro.add(da.scale(raio + meia)), nada, centro.add(db.scale(raio + meia)), nada, pb, cb);
		}
	}
}
