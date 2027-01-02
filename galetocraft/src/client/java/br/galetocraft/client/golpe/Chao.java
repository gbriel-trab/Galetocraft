package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * O terreiro responde à pancada: os blocos de verdade pulam em onda, soltam cacos com a textura deles, e fica uma marca do elemento
 * (queimado, geada, poça, broto, breu) que some sozinha. Tudo é só desenho: nenhum bloco muda.
 */
final class Chao {
	/** O bloco em que se pisa ali e a altura da cara de cima dele. */
	record Piso(BlockPos onde, BlockState bloco, double alto) {}

	private Chao() {}

	/** As toras da jangada em que se luta no mar: o desenho não é bloco, mas responde como se fosse. */
	private static final BlockState TORA = net.minecraft.world.level.block.Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();

	/** O chão perto desta altura, ou o convés da jangada; null se for um buraco, água ou parede. */
	static @Nullable Piso piso(ClientLevel mundo, double x, double y, double z) {
		final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		boolean livre = false;
		for (int k = Mth.floor(y + 1.2); k >= Mth.floor(y) - 3; k--) {
			p.set(Mth.floor(x), k, Mth.floor(z));
			final BlockState b = mundo.getBlockState(p);
			final VoxelShape f = b.getCollisionShape(mundo, p);
			if (f.isEmpty()) {
				if (!b.getFluidState().isEmpty())
					return livre && y > k + 0.95 && y < k + 1.9 ? new Piso(p.immutable(), TORA, k + 1.1) : null;
				livre = true;
				continue;
			}
			return livre ? new Piso(p.immutable(), b, k + f.max(Direction.Axis.Y)) : null;
		}
		return null;
	}

	// ------------------------------------------------------------------ o que o chão faz

	/** Uma onda corre pelo chão: cada bloco pula quando ela passa, os de perto mais alto. */
	static void pula(Cena c, Vec3 meio, double raio, double alto) {
		if (EfeitosDosGolpes.leves())
			raio *= 0.6;
		for (int x = Mth.floor(meio.x - raio); x <= Mth.floor(meio.x + raio); x++)
			for (int z = Mth.floor(meio.z - raio); z <= Mth.floor(meio.z + raio); z++) {
				final double longe = Math.hypot(x + 0.5 - meio.x, z + 0.5 - meio.z);
				if (longe > raio)
					continue;
				final Piso p = piso(c.mundo, x + 0.5, meio.y, z + 0.5);
				if (p == null || p.bloco.getRenderShape() != RenderShape.MODEL || p.bloco.hasBlockEntity() || !p.bloco.isSolidRender())
					continue;
				final double f = 1 - longe / (raio + 0.5);
				EfeitosDosGolpes.solta(new Salto(c.mundo, p, alto * (0.35 + 0.65 * f) * c.sorte(0.75, 1.15), c.sorte(-1, 1)).espera((int) (longe * 1.4)).vive(7 + (int) (3 * f)));
			}
	}

	/** Cacos do próprio chão voam: terra na grama, pedra na pedra. */
	static void cacos(Cena c, Vec3 meio, int n, double raio, double forca) {
		for (int j = c.quantos(n); j > 0; j--) {
			final double a = c.sorte(0, 6.283), r = raio * Math.sqrt(c.rnd.nextDouble());
			final Piso p = piso(c.mundo, meio.x + Math.cos(a) * r, meio.y, meio.z + Math.sin(a) * r);
			if (p == null || p.bloco.getRenderShape() == RenderShape.INVISIBLE)
				continue;
			final double t = c.sorte(0.045, 0.11);
			EfeitosDosGolpes.solta(new Caco(c.mundo, p, new Vec3(meio.x + Math.cos(a) * r, p.alto + t, meio.z + Math.sin(a) * r), c.rnd)).tam(t, t * 0.9).vive(20 + c.rnd.nextInt(14)).beiras(0, 6)
					.anda(new Vec3(Math.cos(a) * c.sorte(0.02, 0.12), c.sorte(0.16, 0.36), Math.sin(a) * c.sorte(0.02, 0.12)).scale(forca)).peso(1.5, 0.97).solida().tomba(c.qualquer(), c.sorte(0, 6), c.sorte(0.2, 0.6));
		}
	}

	/** A poeira tem a cor do chão de onde sai: branca na neve, amarela na areia, cinza na pedra. No capim ela é terra, como já era. */
	static void daCorDoChao(Peca poeira, ClientLevel mundo, Vec3 pes) {
		final Piso p = piso(mundo, pes.x, pes.y, pes.z);
		if (p == null)
			return;
		final MapColor cor = p.bloco.getMapColor(mundo, p.onde);
		if (cor != MapColor.NONE && cor != MapColor.GRASS && cor != MapColor.PLANT && cor != MapColor.DIRT)
			poeira.cores(Soltas.tons(cor.col));
	}

	/** A marca que o golpe deixa. {@code jeito}: a família do elemento. */
	static void marca(Cena c, String jeito, String paleta, Vec3 meio, double raio, int dura) {
		EfeitosDosGolpes.solta(new Marca(c.mundo, jeito, paleta, meio, raio, c.rnd)).calma(c.receita.calmo()).vive(dura);
	}

	/** Uma onda de choque: um anel baixo do elemento que abre pelo chão, com cubinhos sempre do mesmo tamanho. */
	static void onda(Cena c, String paleta, Vec3 meio, double raio, double alto, int dura) {
		EfeitosDosGolpes.solta(new Onda(c.mundo, paleta, meio, raio, alto, c.rnd)).calma(c.receita.calmo()).vive(dura);
	}

	// ------------------------------------------------------------------ as peças

	private static final class Onda extends Peca {
		private final double raio, alto;
		private final float cubo;
		private final int semente;
		private final int crista, corpo;
		private final Long2ObjectOpenHashMap<Double> pisos = new Long2ObjectOpenHashMap<>();

		Onda(ClientLevel mundo, String paleta, Vec3 meio, double raio, double alto, RandomSource s) {
			super(mundo, null, paleta, meio);
			this.raio = raio;
			this.alto = alto;
			this.cubo = (raio > 4 ? 0.14f : 0.1f) * (EfeitosDosGolpes.leves() ? 1.8f : 1);
			this.semente = s.nextInt(1000);
			final String familia = br.galetocraft.dados.Efeitos.get().familia(paleta);
			final boolean escura = familia.equals("escuridao") || familia.equals("veneno");
			this.crista = escura ? 2 : 4;
			this.corpo = escura ? 0 : 2;
		}

		@Override
		boolean tapa() {
			return false;
		}

		private double piso(int bx, int bz, double y) {
			return pisos.computeIfAbsent((long) bx << 32 | bz & 0xFFFFFFFFL, k -> {
				final Piso p = Chao.piso(mundo, bx + 0.5, y, bz + 0.5);
				return p == null ? Double.NaN : p.alto;
			});
		}

		@Override
		void pinta(Pincel3D b, Vec3 p) {
			if (b.passada != Pincel3D.Passada.SOLIDO)
				return;
			// de frente ela é alta e clara; atrás desce em rampa, escurece e se desmancha
			final double t = vida(b.parcial), r = raio * (1 - Math.pow(1 - t, 2.6)), largo = Math.max(cubo * 1.2, (0.12 + 0.05 * raio) * (1 - t * 0.6)), h = alto * Math.min(1, t * 5) * (1 - t * t);
			final int n = (int) Math.ceil((r + largo) / cubo), cx = Mth.floor(p.x / cubo), cz = Mth.floor(p.z / cubo), luz = brilho();
			for (int i = -n; i <= n; i++)
				for (int j = -n; j <= n; j++) {
					final double x = (cx + i) * (double) cubo, z = (cz + j) * (double) cubo, longe = Math.hypot(x + cubo / 2 - p.x, z + cubo / 2 - p.z), s = (longe - r) / largo;
					if (s >= 1 || s <= -2.4)
						continue;
					final float grosso = Modelo.acaso(Math.floorDiv(cx + i, 4), semente, Math.floorDiv(cz + j, 4)), fino = Modelo.acaso(cx + i, semente, cz + j);
					final double f = s > 0 ? 1 - s : 1 + s / 2.4, some = 0.4 * grosso + 0.6 * fino;
					if (some < t * t * 1.15 + (s < 0 ? -s * 0.24 : 0))
						continue;
					final double y = piso(Mth.floor(x + cubo / 2), Mth.floor(z + cubo / 2), p.y);
					if (Double.isNaN(y))
						continue;
					float sobe = Math.max(cubo * 0.25f, Math.round((h * f * f * (0.55 + 0.75 * grosso) + (fino > 0.8 ? cubo : 0) * (s > -0.6 ? 1 : 0)) / cubo * 2) * cubo / 2);
					final float ox = (float) (x - b.olho.x), oy = (float) (y - b.olho.y), oz = (float) (z - b.olho.z);
					sobe = (float) (sobe * Mth.clamp((Math.hypot(ox, oz) - 1.2) / 3.2, 0.12, 1)); // aos pés de quem vê ela passa rasa
					final int tampa = b.tinta(paleta[s > -0.35 + 0.5 * fino ? crista : s > -1.2 + 0.7 * fino ? crista - 1 : crista - 2]), lado = b.tinta(paleta[s > -0.5 && fino > 0.4 ? corpo + 1 : corpo]);
					if (oy + sobe < 0)
						Marca.cara(b, 2, ox, oy, oz, cubo, sobe, Pincel3D.escurece(tampa, 1, 255), luz);
					if (sobe < cubo * 0.4f)
						continue;
					Marca.cara(b, ox + cubo < 0 ? 0 : 1, ox, oy, oz, cubo, sobe, Pincel3D.escurece(lado, 0.86f, 255), luz);
					Marca.cara(b, oz + cubo < 0 ? 4 : 5, ox, oy, oz, cubo, sobe, Pincel3D.escurece(lado, 0.95f, 255), luz);
				}
		}
	}

	/** Os blocos que estão no ar neste quadro, e quanto: a claridade no chão sobe junto com eles. */
	private static final Long2ObjectOpenHashMap<float[]> ERGUIDO = new Long2ObjectOpenHashMap<>();

	static void novoQuadro() {
		ERGUIDO.clear();
	}

	/** O quanto o chão está erguido neste ponto, com a inclinação do bloco. */
	static float erguido(long bloco, float x, float z) {
		final float[] b = ERGUIDO.isEmpty() ? null : ERGUIDO.get(bloco);
		return b == null ? 0 : b[0] + (x - BlockPos.getX(bloco) - 0.5f) * b[1] + Math.abs(b[1]) * 0.13f;
	}

	/** Um bloco do chão que sobe um pouco, balança e volta para o lugar. */
	private static final class Salto extends Peca {
		private final List<BakedQuad> faces = new ArrayList<>();
		private final Piso piso;
		private final double alto, torto;
		private final int luz;

		Salto(ClientLevel mundo, Piso piso, double alto, double torto) {
			super(mundo, null, "neutro", Vec3.atLowerCornerOf(piso.onde));
			this.piso = piso;
			this.alto = alto;
			this.torto = torto;
			this.luz = LevelRenderer.getLightColor(mundo, piso.onde.above());
			for (BlockModelPart parte : Minecraft.getInstance().getBlockRenderer().getBlockModel(piso.bloco).collectParts(RandomSource.create(piso.bloco.getSeed(piso.onde)))) {
				for (Direction d : Direction.values())
					if (d != Direction.DOWN)
						faces.addAll(parte.getQuads(d));
				faces.addAll(parte.getQuads(null));
			}
		}

		@Override
		boolean tapa() {
			return false;
		}

		@Override
		void pinta(Pincel3D b, Vec3 p) {
			if (b.passada != Pincel3D.Passada.BLOCO)
				return;
			final double f = Math.sin(Math.PI * vida(b.parcial)), sobe = alto * f;
			if (sobe < 0.015)
				return;
			final double tomba = torto * 0.16 * f;
			ERGUIDO.put(piso.onde.asLong(), new float[] { (float) sobe, (float) tomba });
			for (BakedQuad q : faces) {
				final Direction d = q.direction();
				final int cor = q.isTinted() ? Minecraft.getInstance().getBlockColors().getColor(piso.bloco, mundo, piso.onde, q.tintIndex()) : 0xFFFFFF;
				final int tinge = Pincel3D.escurece(cor, q.shade() ? Pincel3D.sombra(d.getStepX(), d.getStepY(), d.getStepZ(), false) : 1, 255);
				b.faces++;
				for (int k = 0; k < 4; k++) {
					final Vector3fc v = q.position(k);
					final long uv = q.packedUV(k);
					b.ponto((float) (p.x + v.x() - b.olho.x), (float) (p.y + v.y() + sobe + (v.x() - 0.5) * tomba - b.olho.y), (float) (p.z + v.z() - b.olho.z), tinge,
							Float.intBitsToFloat((int) (uv >> 32)), Float.intBitsToFloat((int) uv), luz);
				}
			}
		}
	}

	/** Um pedaço do chão, com um cantinho da textura do bloco. */
	private static final class Caco extends Peca {
		private final TextureAtlasSprite textura;
		private final float u, v;

		Caco(ClientLevel mundo, Piso piso, Vec3 onde, RandomSource s) {
			super(mundo, null, "neutro", onde);
			textura = Minecraft.getInstance().getBlockRenderer().getBlockModel(piso.bloco).particleIcon();
			u = s.nextInt(4) / 4f;
			v = s.nextInt(4) / 4f;
			apagada();
		}

		@Override
		void pinta(Pincel3D b, Vec3 p) {
			if (b.passada != Pincel3D.Passada.BLOCO)
				return;
			final float t = tamanho(b.parcial) * (float) rente(p, b.olho);
			final Vec3[] e = bracos(b.parcial, t);
			final int brilho = brilho();
			final float u0 = textura.getU(u), u1 = textura.getU(u + 0.25f), v0 = textura.getV(v), v1 = textura.getV(v + 0.25f);
			final Vec3 o = p.subtract(b.olho);
			for (int f = 0; f < 6; f++) {
				final Vec3 n = e[f / 2].scale(f % 2 == 0 ? 1 : -1), w = e[(f / 2 + 1) % 3], h = e[(f / 2 + 2) % 3];
				if (n.dot(o.add(n)) >= 0)
					continue;
				b.faces++;
				final int cor = Pincel3D.escurece(0xFFFFFF, Pincel3D.sombra((float) (n.x / t), (float) (n.y / t), (float) (n.z / t), false), 255);
				for (int k = 0; k < 4; k++) {
					final int q = f % 2 == 0 ? k : 3 - k;
					final double a = q == 1 || q == 2 ? 1 : -1, c = q >= 2 ? 1 : -1;
					b.ponto((float) (o.x + n.x + w.x * a + h.x * c), (float) (o.y + n.y + w.y * a + h.y * c), (float) (o.z + n.z + w.z * a + h.z * c), cor, a > 0 ? u1 : u0, c > 0 ? v1 : v0, brilho);
				}
			}
		}
	}

	/** Uma mancha de cubinhos baixos no chão. Cada um nasce e some na sua hora, e os acesos se apagam antes. */
	private static final class Marca extends Peca {
		private static final float CUBO = 1 / 10f;
		/** De cada cubinho: x, y, z, altura, quando nasce, quando some (de 0 a 1) e o tom (0 a 9). */
		private final List<float[]> cubos = new ArrayList<>();
		private final boolean brilha;

		Marca(ClientLevel mundo, String jeito, String paleta, Vec3 meio, double raio, RandomSource s) {
			super(mundo, null, paleta, meio);
			brilha = !List.of("terra", "planta", "neutro", "agua", "gelo").contains(jeito);
			final float c = EfeitosDosGolpes.leves() ? CUBO * 2 : CUBO;
			final int n = (int) Math.ceil(raio / c), semente = s.nextInt(1000);
			final double vira = s.nextDouble() * 6;
			Piso piso = null;
			for (int i = -n; i <= n; i++)
				for (int j = -n; j <= n; j++) {
					final double x = Math.floor(meio.x / c + i) * c, z = Math.floor(meio.z / c + j) * c, dx = x - meio.x, dz = z - meio.z, r = Math.hypot(dx, dz) / raio;
					if (r > 1)
						continue;
					if (piso == null || piso.onde.getX() != Mth.floor(x + c / 2) || piso.onde.getZ() != Mth.floor(z + c / 2))
						piso = piso(mundo, x + c / 2, meio.y, z + c / 2);
					if (piso == null)
						continue;
					final double a = Math.atan2(dz, dx) + vira;
					final float grosso = Modelo.acaso(Mth.floor(x / c / 3), semente, Mth.floor(z / c / 3)), fino = Modelo.acaso(Mth.floor(x / c), semente + 7, Mth.floor(z / c)), h = 0.6f * grosso + 0.4f * fino;
					final float[] q = tom(jeito, r, a, h, fino, raio > 2.5 ? 2.2 : 1);
					if (q == null)
						continue;
					cubos.add(new float[] { (float) (x - meio.x), (float) (piso.alto - meio.y), (float) (z - meio.z), q[1], (float) (r * 0.12), q[2] * (0.72f + 0.28f * fino), q[0], c });
				}
		}

		/** O que cresce neste ponto da mancha: tom, altura em cubinhos e até quando fica; null se nada. {@code miudo}: numa mancha enorme, os traços continuam finos. */
		private static float @Nullable [] tom(String jeito, double r, double a, float h, float fino, double miudo) {
			final double raios = Math.cos(a * 7 + 3 * Math.sin(a * 3)) * 0.5 + 0.5;
			return switch (jeito) {
				case "fogo" -> h < 0.35 + 0.75 * r * r ? null : fino > 0.86 && r < 0.8 ? new float[] { 3, 0.3f, 0.45f } : fino > 0.72 && r < 0.75 ? new float[] { 2, 0.25f, 0.6f } : new float[] { r < 0.55 ? 0 : 5, 0.12f, 1 };
				case "gelo" -> h < 0.2 + 0.8 * r * r ? null : fino > 0.93 ? new float[] { 4, 2.6f * (float) (1.1 - r), 0.9f } : new float[] { fino > 0.5 ? 4 : 3, 0.2f, 1 };
				case "agua" -> h < 0.15 + 0.85 * r * r ? null : new float[] { r > 0.72 || fino > 0.92 ? 3 : fino > 0.6 ? 2 : 1, 0.12f, 0.9f };
				case "planta" -> h < 0.3 + 0.7 * r * r ? null : fino > 0.94 ? new float[] { 4, 2.2f, 0.85f } : fino > 0.66 ? new float[] { 3, 1.3f * h + 0.3f, 0.95f } : new float[] { 1 + (fino > 0.35 ? 1 : 0), 0.35f, 1 };
				case "terra" -> h < 0.42 + 0.55 * r * r ? null : fino > 0.88 ? new float[] { 3, 1.5f * (float) (1.2 - r), 1 } : new float[] { fino > 0.5 ? 1 : 0, 0.25f, 1 };
				case "eletrico" -> raios < 0.9 + 0.1 * r && r > 0.16 ? null : new float[] { fino > 0.6 ? 4 : fino > 0.3 ? 2 : 1, 0.16f, fino > 0.6 ? 0.35f : 0.75f };
				case "escuridao" -> h < 0.1 + 0.95 * r * r - 0.3 * raios * r ? null : new float[] { fino > 0.95 ? 4 : fino > 0.88 ? 2 : fino > 0.6 ? 1 : 0, 0.14f, 1 };
				case "veneno" -> h < 0.18 + 0.85 * r * r ? null : fino > 0.93 ? new float[] { 3, 1.1f, 0.7f } : new float[] { fino > 0.55 ? 2 : fino > 0.25 ? 1 : 0, 0.18f, 1 };
				case "luz" -> { // um sol riscado no chão: raios que afinam para fora, dois aros e centelhas que apagam primeiro
					final boolean raio = Math.cos(a * 12) > 1 - 0.02 * (1.15 - r) / (r * r * miudo + 0.04) && r > 0.3 && r < (Math.cos(a * 6) > 0 ? 0.94 : 0.76), aro = Math.abs(r - 0.62) < 0.035 / miudo || Math.abs(r - 0.26) < 0.045 / miudo;
					yield !raio && !aro || fino < 0.16 + 0.3 * r ? null : new float[] { fino > 0.86 ? 4 : fino > 0.5 ? 3 : 2, 0.13f, fino > 0.86 ? 0.4f : 0.72f };
				}
				case "ar", "som" -> Math.cos(a * 3 + r * 9) < 0.8 + 0.055 * miudo || h < 0.25 + 0.4 * r || r < 0.12 ? null : new float[] { fino > 0.8 ? 3 : fino > 0.4 ? 2 : 1, 0.12f, fino > 0.8 ? 0.3f : 0.42f };
				default -> h < 0.5 + 0.5 * r * r ? null : new float[] { fino > 0.5 ? 2 : 1, 0.16f, 0.7f };
			};
		}

		@Override
		boolean tapa() {
			return false;
		}

		@Override
		void pinta(Pincel3D b, Vec3 p) {
			if (b.passada != Pincel3D.Passada.SOLIDO)
				return;
			final float v = vida(b.parcial), ox = (float) (p.x - b.olho.x), oy = (float) (p.y - b.olho.y), oz = (float) (p.z - b.olho.z);
			final int luz = brilho();
			for (float[] q : cubos) {
				if (v < q[4] || v > q[5])
					continue;
				final float cresce = Math.min(1, (v - q[4]) * vive() / 3), some = Math.min(1, (q[5] - v) * vive() / 5), c = q[7], alto = Math.max(0.008f, q[3] * c * cresce * some);
				final float x = ox + q[0], y = oy + q[1], z = oz + q[2];
				final boolean aceso = brilha && q[6] >= 2 && q[6] < 5;
				final int cor = b.tinta(paleta[Math.min(paleta.length - 1, (int) q[6])]), lu = aceso ? 0xF000F0 : luz;
				if (y + alto < 0)
					cara(b, 2, x, y, z, c, alto, Pincel3D.escurece(cor, 1, 255), lu);
				if (alto < 0.03f)
					continue;
				cara(b, x + c < 0 ? 0 : 1, x, y, z, c, alto, Pincel3D.escurece(cor, 0.76f, 255), lu);
				cara(b, z + c < 0 ? 4 : 5, x, y, z, c, alto, Pincel3D.escurece(cor, 0.88f, 255), lu);
			}
		}

		private static void cara(Pincel3D b, int face, float x, float y, float z, float c, float h, int cor, int luz) {
			b.faces++;
			final float qx = face == 0 ? x + c : x, qz = face == 4 ? z + c : z;
			for (int k = 0; k < 4; k++) { // os cantos giram para o lado de fora: uma face virada ao contrário sairia escura
				final int n = face % 2 == 0 ? k : 3 - k;
				final boolean a = n == 1 || n == 2, d = n >= 2;
				switch (face) {
					case 2 -> b.ponto(d ? x + c : x, y + h, a ? z + c : z, cor, 0.5f, 0.5f, luz);
					case 0, 1 -> b.ponto(qx, a ? y + h : y, d ? z + c : z, cor, 0.5f, 0.5f, luz);
					default -> b.ponto(a ? x + c : x, d ? y + h : y, qz, cor, 0.5f, 0.5f, luz);
				}
			}
		}
	}
}
