package br.galetocraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;

/**
 * As faces de um osso já na conta certa. O GeckoLib gira cada cubo três vezes e refaz cada canto a cada quadro; mas o giro do cubo dentro
 * do osso nunca muda, então basta fazê-lo uma vez, quando o modelo é lido. As faces de tamanho zero (as beiradas das penas chatas), que
 * não pintam ponto nenhum, ficam de fora. A imagem é a mesma: só há menos conta.
 */
public final class OssoPronto {
	/** O que o osso do GeckoLib passa a saber fazer ({@code mixin.OssoProntoMixin}). */
	public interface Osso {
		void galetocraft$preparar();
	}

	/** Por face: para onde ela olha (3) e quatro cantos, cada um com o lugar e o ponto da textura (5). */
	private static final int CANTO = 5, FACE = 3 + 4 * CANTO;
	private static final int VIRA_X = 1, VIRA_Y = 2, VIRA_Z = 4;

	private final float[] faces;
	/** Num cubo chato o GeckoLib vira para fora a face que olharia para dentro, eixo por eixo. */
	private final byte[] vira;

	private OssoPronto(float[] faces, byte[] vira) {
		this.faces = faces;
		this.vira = vira;
	}

	public static BakedGeoModel preparar(BakedGeoModel modelo) {
		if (modelo != null)
			for (GeoBone osso : modelo.topLevelBones())
				preparar(osso);
		return modelo;
	}

	private static void preparar(GeoBone osso) {
		if (osso instanceof Osso o)
			o.galetocraft$preparar();
		for (GeoBone filho : osso.children())
			preparar(filho);
	}

	public static OssoPronto de(GeoCube[] cubos) {
		int quantas = 0;
		for (GeoCube c : cubos)
			for (GeoQuad q : c.quads())
				if (q != null && !semTamanho(q))
					quantas++;
		final float[] faces = new float[quantas * FACE];
		final byte[] vira = new byte[quantas];
		final PoseStack pilha = new PoseStack();
		final Vector3f v = new Vector3f();
		int f = 0;
		for (GeoCube c : cubos) {
			pilha.pushPose();
			c.translateToPivotPoint(pilha);
			c.rotate(pilha);
			c.translateAwayFromPivotPoint(pilha);
			final boolean semX = c.size().x == 0, semY = c.size().y == 0, semZ = c.size().z == 0;
			final byte lados = (byte) ((semY || semZ ? VIRA_X : 0) | (semX || semZ ? VIRA_Y : 0) | (semX || semY ? VIRA_Z : 0));
			for (GeoQuad q : c.quads()) {
				if (q == null || semTamanho(q))
					continue;
				int i = f * FACE;
				pilha.last().normal().transform(v.set(q.normalX(), q.normalY(), q.normalZ()));
				faces[i++] = v.x;
				faces[i++] = v.y;
				faces[i++] = v.z;
				for (GeoVertex canto : q.vertices()) {
					pilha.last().pose().transformPosition(v.set(canto.posX(), canto.posY(), canto.posZ()));
					faces[i++] = v.x;
					faces[i++] = v.y;
					faces[i++] = v.z;
					faces[i++] = canto.texU();
					faces[i++] = canto.texV();
				}
				vira[f++] = lados;
			}
			pilha.popPose();
		}
		return new OssoPronto(faces, vira);
	}

	private static boolean semTamanho(GeoQuad q) {
		final GeoVertex[] v = q.vertices();
		return metade(v[0], v[1], v[2]) && metade(v[0], v[2], v[3]);
	}

	/** Estes três cantos estão em linha? Aí a face não tem o que pintar. */
	private static boolean metade(GeoVertex a, GeoVertex b, GeoVertex c) {
		final float bx = b.posX() - a.posX(), by = b.posY() - a.posY(), bz = b.posZ() - a.posZ(), cx = c.posX() - a.posX(), cy = c.posY() - a.posY(), cz = c.posZ() - a.posZ();
		return by * cz - bz * cy == 0 && bz * cx - bx * cz == 0 && bx * cy - by * cx == 0;
	}

	public void desenhar(PoseStack.Pose pose, VertexConsumer tinta, int luz, int overlay, int cor) {
		final Matrix4f m = pose.pose();
		final Matrix3f n = pose.normal();
		final float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
		for (int f = 0, i = 0; f < vira.length; f++) {
			final float ax = faces[i++], ay = faces[i++], az = faces[i++];
			float nx = n.m00() * ax + n.m10() * ay + n.m20() * az, ny = n.m01() * ax + n.m11() * ay + n.m21() * az, nz = n.m02() * ax + n.m12() * ay + n.m22() * az;
			final int v = vira[f];
			if (v != 0) {
				if (nx < 0 && (v & VIRA_X) != 0)
					nx = -nx;
				if (ny < 0 && (v & VIRA_Y) != 0)
					ny = -ny;
				if (nz < 0 && (v & VIRA_Z) != 0)
					nz = -nz;
			}
			for (int k = 0; k < 4; k++, i += CANTO) {
				final float x = faces[i], y = faces[i + 1], z = faces[i + 2];
				tinta.addVertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31, m02 * x + m12 * y + m22 * z + m32, cor, faces[i + 3], faces[i + 4], overlay, luz, nx, ny, nz);
			}
		}
	}

	/** Só para as provas: quantas faces este osso desenha. */
	public int testeFaces() {
		return vira.length;
	}
}
