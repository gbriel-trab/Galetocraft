package br.galetocraft.client.obra;

import java.util.List;
import java.util.function.IntPredicate;

import br.galetocraft.trabalho.obra.Maquete;
import br.galetocraft.trabalho.obra.Planta;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Uma casa pronta para desenhar: os quadradinhos que se veem, já com a cor e a sombra de cada canto, bloco por bloco. Fazer isto custa
 * alguns milésimos de segundo e é feito uma vez só, fora da linha do jogo; repetir a cada quadro não custa quase nada.
 *
 * <p>O que o Minecraft desenha à parte (baú, cama, estandarte, vaso) não está aqui: na tela, {@link CasaNaTela} põe por cima.
 */
final class Malha {
	/** Quantos números por canto (x, y, z, u, v), e a luz de quem se vê sempre claro. */
	private static final int NUMEROS = 5, CLARO = 15728880;

	final int largura, altura, fundo;
	/** O quadradinho em que cada lugar começa, na ordem de {@link Planta#lugar}; o último é o total. */
	private final int[] comeca;
	private final float[] cantos;
	private final int[] cores;
	/** Para onde cada quadradinho olha: x, y, z. */
	private final float[] lados;
	/** Os lugares que deixam ver através: vidro colorido, água. */
	private final boolean[] transparente;

	private Malha(int largura, int altura, int fundo, int[] comeca, float[] cantos, int[] cores, float[] lados, boolean[] transparente) {
		this.largura = largura;
		this.altura = altura;
		this.fundo = fundo;
		this.comeca = comeca;
		this.cantos = cantos;
		this.cores = cores;
		this.lados = lados;
		this.transparente = transparente;
	}

	int quadradinhos() {
		return lados.length / 3;
	}

	/** Um mundo de mentira com a cor do capim e das folhas daqui, todo na claridade. */
	static final class Mesa extends Maquete {
		private final Biome bioma;

		Mesa(int largura, int altura, int fundo, Biome bioma) {
			super(largura, altura, fundo);
			this.bioma = bioma;
		}

		@Override
		public int getBlockTint(BlockPos p, ColorResolver cor) {
			return cor.getColor(bioma, p.getX(), p.getZ());
		}

		@Override
		public int getBrightness(LightLayer camada, BlockPos p) {
			return camada == LightLayer.SKY ? 15 : 0;
		}
	}

	static Malha de(Planta p, Biome bioma) {
		final Mesa m = new Mesa(p.largura(), p.altura(), p.fundo(), bioma);
		for (int i = 0; i < p.lugares(); i++)
			if (p.estado(i) != null) {
				final BlockPos onde = p.onde(i);
				m.por(onde.getX(), onde.getY(), onde.getZ(), p.estado(i));
			}
		return de(m, p.largura(), p.altura(), p.fundo());
	}

	static Malha de(Mesa m, int largura, int altura, int fundo) {
		final BlockRenderDispatcher blocos = Minecraft.getInstance().getBlockRenderer();
		final Coletor c = new Coletor();
		final int[] comeca = new int[largura * altura * fundo + 1];
		final boolean[] transparente = new boolean[largura * altura * fundo];
		final PoseStack pose = new PoseStack();
		final RandomSource acaso = RandomSource.create();
		final BlockPos.MutableBlockPos onde = new BlockPos.MutableBlockPos();
		int i = 0;
		for (int y = 0; y < altura; y++)
			for (int z = 0; z < fundo; z++)
				for (int x = 0; x < largura; x++, i++) {
					comeca[i] = c.quadradinhos();
					final BlockState s = m.getBlockState(onde.set(x, y, z));
					if (s.isAir())
						continue;
					if (s.getRenderShape() == RenderShape.MODEL) {
						acaso.setSeed(s.getSeed(onde));
						final List<BlockModelPart> partes = blocos.getBlockModel(s).collectParts(acaso);
						pose.pushPose();
						pose.translate(x, y, z);
						c.canto(0, 0, 0);
						blocos.getModelRenderer().tesselateBlock(m, partes, s, onde, pose, c, true, OverlayTexture.NO_OVERLAY);
						pose.popPose();
						transparente[i] = ItemBlockRenderTypes.getChunkRenderType(s) == ChunkSectionLayer.TRANSLUCENT;
					}
					if (!s.getFluidState().isEmpty()) { // o líquido se desenha a partir do canto do pedaço de 16
						c.canto(x & ~15, y & ~15, z & ~15);
						blocos.renderLiquid(onde, m, c, s, s.getFluidState());
						transparente[i] |= s.getRenderShape() != RenderShape.MODEL;
					}
				}
		comeca[i] = c.quadradinhos();
		return new Malha(largura, altura, fundo, comeca, c.cantos.toFloatArray(), c.cores.toIntArray(), c.lados.toFloatArray(), transparente);
	}

	/** Guarda o que o Minecraft desenharia, quatro cantos por quadradinho. */
	private static final class Coletor implements VertexConsumer {
		private final FloatArrayList cantos = new FloatArrayList(), lados = new FloatArrayList();
		private final IntArrayList cores = new IntArrayList();
		private float dx, dy, dz;

		void canto(float x, float y, float z) {
			dx = x;
			dy = y;
			dz = z;
		}

		int quadradinhos() {
			return cores.size() / 4;
		}

		@Override
		public void addVertex(float x, float y, float z, int cor, float u, float v, int marca, int luz, float nx, float ny, float nz) {
			addVertex(x, y, z);
			setColor(cor);
			setUv(u, v);
			setNormal(nx, ny, nz);
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			cantos.add(x + dx);
			cantos.add(y + dy);
			cantos.add(z + dz);
			return this;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			return setColor(ARGB.color(a, r, g, b));
		}

		@Override
		public VertexConsumer setColor(int cor) {
			cores.add(cor);
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			cantos.add(u);
			cantos.add(v);
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			if (cores.size() % 4 == 1) { // o lado é um por quadradinho: o do primeiro canto
				lados.add(x);
				lados.add(y);
				lados.add(z);
			}
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float w) {
			return this;
		}
	}

	/** A mesma casa virada, como {@link br.galetocraft.trabalho.obra.Encaixe#onde} a vira. */
	Malha virada(Rotation giro) {
		if (giro == Rotation.NONE)
			return this;
		final boolean deLado = giro != Rotation.CLOCKWISE_180;
		final int l = deLado ? fundo : largura, f = deLado ? largura : fundo;
		final float[] c = cantos.clone(), n = lados.clone();
		final int[] cor = cores.clone();
		for (int i = 0; i < c.length; i += NUMEROS) {
			final float x = cantos[i], z = cantos[i + 2];
			c[i] = switch (giro) {
				case CLOCKWISE_90 -> fundo - z;
				case CLOCKWISE_180 -> largura - x;
				default -> z;
			};
			c[i + 2] = switch (giro) {
				case CLOCKWISE_90 -> x;
				case CLOCKWISE_180 -> fundo - z;
				default -> largura - x;
			};
		}
		for (int i = 0; i < n.length; i += 3) {
			final float x = lados[i], z = lados[i + 2];
			n[i] = giro == Rotation.CLOCKWISE_90 ? -z : giro == Rotation.CLOCKWISE_180 ? -x : z;
			n[i + 2] = giro == Rotation.CLOCKWISE_90 ? x : giro == Rotation.CLOCKWISE_180 ? -z : -x;
			if (deLado && Math.abs(lados[i + 1]) < 0.5f) // o norte e o sul são mais claros que o leste e o oeste
				for (int k = 0; k < 4; k++)
					cor[i / 3 * 4 + k] = ARGB.scaleRGB(cor[i / 3 * 4 + k], Math.abs(x) > Math.abs(z) ? 0.8f / 0.6f : 0.6f / 0.8f);
		}
		// os quadradinhos mudam de lugar na conta: cada lugar da casa virada aponta para os do lugar de onde ele veio
		final int[] de = new int[largura * altura * fundo + 1];
		final float[] c2 = new float[c.length], n2 = new float[n.length];
		final int[] cor2 = new int[cor.length];
		final boolean[] t2 = new boolean[transparente.length];
		int q = 0, i = 0;
		for (int y = 0; y < altura; y++)
			for (int z = 0; z < f; z++)
				for (int x = 0; x < l; x++, i++) {
					final int vx = giro == Rotation.CLOCKWISE_90 ? z : giro == Rotation.CLOCKWISE_180 ? largura - 1 - x : largura - 1 - z;
					final int vz = giro == Rotation.CLOCKWISE_90 ? fundo - 1 - x : giro == Rotation.CLOCKWISE_180 ? fundo - 1 - z : x;
					final int veio = (y * fundo + vz) * largura + vx, quantos = comeca[veio + 1] - comeca[veio];
					de[i] = q;
					t2[i] = transparente[veio];
					System.arraycopy(c, comeca[veio] * 4 * NUMEROS, c2, q * 4 * NUMEROS, quantos * 4 * NUMEROS);
					System.arraycopy(n, comeca[veio] * 3, n2, q * 3, quantos * 3);
					System.arraycopy(cor, comeca[veio] * 4, cor2, q * 4, quantos * 4);
					q += quantos;
				}
		de[i] = q;
		return new Malha(l, altura, f, de, c2, cor2, n2, t2);
	}

	/** Desenha tudo, na ordem em que está: para uma tela, onde a profundidade decide. */
	void desenhar(PoseStack.Pose pose, VertexConsumer v, boolean transparentes) {
		for (int i = 0; i < transparente.length; i++)
			if (transparente[i] == transparentes)
				for (int q = comeca[i]; q < comeca[i + 1]; q++)
					quadradinho(pose, v, q, 0, 0, 0, -1);
	}

	/**
	 * Desenha de perto para longe, só o que olha para quem vê: assim, meio transparente, aparece a casa por fora, e não um amontoado de
	 * paredes umas atrás das outras.
	 *
	 * @param dx     onde fica o canto da casa, a partir dos olhos de quem vê (idem y e z)
	 * @param cor    o que multiplica a cor de cada canto
	 * @param mostra quais lugares aparecem
	 */
	void deFora(PoseStack.Pose pose, VertexConsumer v, float dx, float dy, float dz, int cor, IntPredicate mostra) {
		final int[] xs = dePerto(largura, -dx), ys = dePerto(altura, -dy), zs = dePerto(fundo, -dz);
		for (int y : ys)
			for (int z : zs)
				for (int x : xs) {
					final int i = (y * fundo + z) * largura + x;
					if (comeca[i] == comeca[i + 1] || !mostra.test(i))
						continue;
					for (int q = comeca[i]; q < comeca[i + 1]; q++) {
						final int c = q * 4 * NUMEROS;
						if (lados[q * 3] * (cantos[c] + dx) + lados[q * 3 + 1] * (cantos[c + 1] + dy) + lados[q * 3 + 2] * (cantos[c + 2] + dz) < 0)
							quadradinho(pose, v, q, dx, dy, dz, cor);
					}
				}
	}

	/** Os números de 0 a {@code n} - 1, do mais perto de {@code olho} para o mais longe. */
	private static int[] dePerto(int n, float olho) {
		final int[] l = new int[n];
		final int meio = Mth.clamp(Mth.floor(olho), 0, n - 1);
		int k = 0;
		l[k++] = meio;
		for (int d = 1; k < n; d++) {
			if (meio - d >= 0)
				l[k++] = meio - d;
			if (meio + d < n)
				l[k++] = meio + d;
		}
		return l;
	}

	private void quadradinho(PoseStack.Pose pose, VertexConsumer v, int q, float dx, float dy, float dz, int cor) {
		for (int k = 0; k < 4; k++) {
			final int c = (q * 4 + k) * NUMEROS;
			v.addVertex(pose, cantos[c] + dx, cantos[c + 1] + dy, cantos[c + 2] + dz).setColor(cor == -1 ? cores[q * 4 + k] : ARGB.multiply(cores[q * 4 + k], cor))
					.setUv(cantos[c + 3], cantos[c + 4]).setLight(CLARO).setNormal(pose, lados[q * 3], lados[q * 3 + 1], lados[q * 3 + 2]);
		}
	}

	/** Para a cena de teste: quantos milésimos de segundo leva montar, virar e desenhar esta casa. */
	static String testeCusto(String planta, String variante) {
		final Minecraft mc = Minecraft.getInstance();
		final Planta p = br.galetocraft.trabalho.obra.Plantas.ler(planta, variante);
		final Biome bioma = mc.level.getBiome(mc.player.blockPosition()).value();
		Malha m = null;
		final long a = System.nanoTime();
		for (int i = 0; i < 10; i++)
			m = de(p, bioma);
		final long b = System.nanoTime();
		Malha v = null;
		for (int i = 0; i < 10; i++)
			v = m.virada(Rotation.CLOCKWISE_90);
		final long c = System.nanoTime();
		final Coletor nada = new Coletor();
		int quantos = 0;
		for (int i = 0; i < 50; i++) {
			nada.cantos.clear();
			nada.cores.clear();
			nada.lados.clear();
			v.deFora(new PoseStack().last(), nada, 3, -4, 6, -1, k -> true);
			quantos = nada.quadradinhos();
		}
		final long d = System.nanoTime();
		return String.format(java.util.Locale.ROOT, "montar %.1f ms, virar %.2f ms, desenhar %.2f ms; %d quadradinhos, %d de frente", (b - a) / 10e6, (c - b) / 10e6, (d - c) / 50e6, m.quadradinhos(), quantos);
	}
}
