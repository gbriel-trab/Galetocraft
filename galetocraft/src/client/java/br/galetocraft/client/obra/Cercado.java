package br.galetocraft.client.obra;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** Estacas com corda em volta de um terreno, e bandeirinhas de festa penduradas nela: é o que diz, no próprio mundo, onde se trabalha. */
final class Cercado {
	private static final int MADEIRA = 0xFF9A6A3E, PONTA = 0xFFE2C48E, CORDA = 0xFFF0E2C0, CREME = 0xFFFFF0D8;
	/** A que distância da área ficam, a que altura vai a corda, e de quantos em quantos blocos há uma estaca no meio do lado. */
	private static final double FORA = 0.45, CORDA_Y = 0.9;
	private static final int VAO = 8;
	/** Uma bandeirinha a cada tanto de corda, e o tamanho dela. */
	private static final double ENTRE = 0.75, LARGA = 0.17, COMPRIDA = 0.34;

	/** Uma estaca fincada no chão; {@code luz} vai de 0 a 1. */
	record Estaca(double x, double y, double z, float luz) {}

	private Cercado() {}

	/** As estacas em volta desta caixa, uma depois da outra: os quatro cantos e, nos lados compridos, mais algumas no meio. */
	static List<Estaca> estacas(Level mundo, BoundingBox c, boolean noMeio) {
		final List<Estaca> l = new ArrayList<>();
		final double x0 = c.minX() - FORA, z0 = c.minZ() - FORA, x1 = c.maxX() + 1 + FORA, z1 = c.maxZ() + 1 + FORA;
		final double[][] cantos = { { x0, z0 }, { x1, z0 }, { x1, z1 }, { x0, z1 } };
		for (int i = 0; i < 4; i++) {
			final double[] a = cantos[i], b = cantos[(i + 1) % 4];
			final int partes = noMeio ? Math.max(1, (int) Math.round(Math.hypot(b[0] - a[0], b[1] - a[1]) / VAO)) : 1;
			for (int n = 0; n < partes; n++)
				l.add(estaca(mundo, Mth.lerp(n / (double) partes, a[0], b[0]), Mth.lerp(n / (double) partes, a[1], b[1]), c));
		}
		return l;
	}

	private static Estaca estaca(Level mundo, double ax, double az, BoundingBox c) {
		final int x = Mth.floor(ax), z = Mth.floor(az);
		final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		while (p.getY() > c.minY() - 5 && noAlto(mundo.getBlockState(p.below())))
			p.move(0, -1, 0);
		final int y = Mth.clamp(p.getY(), c.minY() - 5, c.maxY() + 9);
		final int luz = LevelRenderer.getLightColor(mundo, new BlockPos(x, y, z));
		final float clara = Math.max(LightTexture.block(luz), Math.max(0, LightTexture.sky(luz) - mundo.getSkyDarken())) / 15f;
		return new Estaca(ax, y, az, 0.25f + 0.75f * clara);
	}

	/** Um tronco no caminho não é chão: a estaca desce até o pé da árvore. */
	private static boolean noAlto(BlockState s) {
		return s.canBeReplaced() || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES);
	}

	static void estacas(Tracos t, List<Estaca> l) {
		for (Estaca a : l) {
			t.caixa(a.x - 0.08, a.y, a.z - 0.08, a.x + 0.08, a.y + 1.05, a.z + 0.08, MADEIRA, a.luz);
			t.caixa(a.x - 0.1, a.y + 1.05, a.z - 0.1, a.x + 0.1, a.y + 1.15, a.z + 0.1, PONTA, a.luz);
		}
	}

	static void cordas(Tracos t, List<Estaca> l) {
		for (int i = 0; i < l.size(); i++)
			corda(t, l.get(i), l.get((i + 1) % l.size()));
	}

	/** Onde a corda passa entre as duas, com a barriga do próprio peso. */
	private static Vec3 naCorda(Estaca a, Estaca b, double k) {
		return new Vec3(Mth.lerp(k, a.x, b.x), Mth.lerp(k, a.y, b.y) + CORDA_Y - 0.9 * k * (1 - k), Mth.lerp(k, a.z, b.z));
	}

	private static void corda(Tracos t, Estaca a, Estaca b) {
		final int pedacos = Math.max(4, (int) Math.hypot(b.x - a.x, b.z - a.z));
		Vec3 antes = null;
		for (int i = 0; i <= pedacos; i++) {
			final Vec3 p = naCorda(a, b, i / (double) pedacos);
			if (antes != null) {
				final Vec3 fio = new Vec3(0, 0.05, 0);
				t.chapa(antes, p, p.add(fio), antes.add(fio), ARGB.scaleRGB(CORDA, Math.min(a.luz, b.luz)));
			}
			antes = p;
		}
	}

	/** As bandeirinhas ao longo da corda, uma da cor e uma clara, balançando com o vento. */
	static void bandeirinhas(Tracos t, List<Estaca> l, int cor, double tempo) {
		int qual = 0;
		for (int i = 0; i < l.size(); i++) {
			final Estaca a = l.get(i), b = l.get((i + 1) % l.size());
			final double comprida = Math.hypot(b.x - a.x, b.z - a.z);
			final int quantas = (int) (comprida / ENTRE);
			final Vec3 ao = new Vec3((b.x - a.x) / comprida, 0, (b.z - a.z) / comprida), fora = new Vec3(ao.z, 0, -ao.x);
			for (int n = 1; n < quantas; n++, qual++) {
				final Vec3 p = naCorda(a, b, n / (double) quantas);
				final double vento = 0.09 * Math.sin(tempo * 0.11 + p.x * 0.9 + p.z * 0.7);
				final Vec3 de = p.subtract(ao.scale(LARGA)), ate = p.add(ao.scale(LARGA)), ponta = p.add(fora.scale(vento)).add(0, -COMPRIDA, 0);
				t.chapa(de, ate, ponta, ponta, ARGB.scaleRGB(qual % 2 == 0 ? cor : CREME, Math.min(a.luz, b.luz)));
			}
		}
	}

	/** Uma bandeira na cor, no alto de cada estaca. */
	static void bandeiras(Tracos t, List<Estaca> l, int cor, double tempo) {
		for (Estaca a : l) {
			final double vento = 0.4 + 0.25 * Math.sin(tempo * 0.07 + a.x + a.z);
			final Vec3 alto = new Vec3(a.x, a.y + 1.12, a.z), baixo = alto.add(0, -0.34, 0), ponta = alto.add(0.5 * Math.cos(vento), -0.17, 0.5 * Math.sin(vento));
			t.chapa(alto, ponta, ponta, baixo, ARGB.scaleRGB(cor, a.luz));
		}
	}
}
