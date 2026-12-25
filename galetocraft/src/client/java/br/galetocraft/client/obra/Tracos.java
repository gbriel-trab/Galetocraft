package br.galetocraft.client.obra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/** Caixas de cor lisa no mundo: estacas, corda, o vermelho do que atrapalha. Todas as medidas a partir dos olhos de quem vê. */
final class Tracos {
	private final PoseStack.Pose pose;
	private final VertexConsumer v;
	private final Vec3 olhos;

	Tracos(PoseStack.Pose pose, VertexConsumer v, Vec3 olhos) {
		this.pose = pose;
		this.v = v;
		this.olhos = olhos;
	}

	/** Só os lados que se veem: assim a ordem não importa. A sombra é a dos blocos. {@code luz} vai de 0 a 1. */
	void caixa(double x0, double y0, double z0, double x1, double y1, double z1, int cor, float luz) {
		final float ax = (float) (x0 - olhos.x), ay = (float) (y0 - olhos.y), az = (float) (z0 - olhos.z), bx = (float) (x1 - olhos.x), by = (float) (y1 - olhos.y), bz = (float) (z1 - olhos.z);
		if (ay > 0)
			lado(cor, luz * 0.5f, ax, ay, az, bx, ay, az, bx, ay, bz, ax, ay, bz);
		if (by < 0)
			lado(cor, luz, ax, by, az, ax, by, bz, bx, by, bz, bx, by, az);
		if (az > 0)
			lado(cor, luz * 0.8f, ax, ay, az, ax, by, az, bx, by, az, bx, ay, az);
		if (bz < 0)
			lado(cor, luz * 0.8f, ax, ay, bz, bx, ay, bz, bx, by, bz, ax, by, bz);
		if (ax > 0)
			lado(cor, luz * 0.6f, ax, ay, az, ax, ay, bz, ax, by, bz, ax, by, az);
		if (bx < 0)
			lado(cor, luz * 0.6f, bx, ay, az, bx, by, az, bx, by, bz, bx, ay, bz);
	}

	/** Um quadrilátero deitado ou inclinado, visto dos dois lados. */
	void chapa(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int cor) {
		canto(cor, a);
		canto(cor, b);
		canto(cor, c);
		canto(cor, d);
	}

	private void canto(int cor, Vec3 p) {
		v.addVertex(pose, (float) (p.x - olhos.x), (float) (p.y - olhos.y), (float) (p.z - olhos.z)).setColor(cor);
	}

	private void lado(int cor, float luz, float... p) {
		final int c = ARGB.scaleRGB(cor, luz);
		for (int i = 0; i < 12; i += 3)
			v.addVertex(pose, p[i], p[i + 1], p[i + 2]).setColor(c);
	}
}
