package br.galetocraft.client.mapa;

import java.util.Arrays;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;

import br.galetocraft.GaletocraftMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/**
 * O chão do mapa dentro de um contorno convexo (o redondo do mapinha, o papel do mapa grande): o pergaminho por baixo e, por
 * cima, o pedaço de cada {@link Folha} que cai ali. Uma chamada de desenho por folha, sem recorte nem máscara.
 *
 * @param pontos x, y, u, v de cada canto, em pixels a partir do meio do mapa, com o norte em cima
 */
public record Chao(Matrix3x2f pose, TextureSetup textureSetup, float[] pontos, int cor, @Nullable ScreenRectangle scissorArea,
		@Nullable ScreenRectangle bounds) implements GuiElementRenderState {
	private static final Identifier PAPEL = GaletocraftMod.id("textures/gui/mapa/papel.png");
	/** Lado do desenho do papel, em pontos. Ele anda junto com o chão. */
	private static final int LADO_PAPEL = 128;
	private static final int SURGE = 250;

	/**
	 * Desenha o chão desta dimensão. A pose de agora tem de estar no meio do mapa, com 1 unidade = 1 pixel da tela.
	 *
	 * @param contorno x, y de cada canto, no sentido contrário ao do relógio
	 * @param cor      multiplica tudo: a noite e o escuro de quem está debaixo da terra
	 */
	public static void desenhar(GuiGraphics g, float[] contorno, Vista vista, int escala, int cor) {
		final Zoom zoom = vista.zoom();
		final double x = vista.x(), z = vista.z();
		final Caderno caderno = Mapa.caderno();
		// o chão que gira mistura os pixels vizinhos; o parado mostra cada um inteiro
		final FilterMode filtro = vista.giro() == 0 ? FilterMode.NEAREST : FilterMode.LINEAR;
		final Matrix3x2f pose = new Matrix3x2f(g.pose()).rotate(vista.giro());
		final ScreenRectangle corte = g.scissorStack.peek();
		float x0 = contorno[0], x1 = x0, z0 = contorno[1], z1 = z0;
		for (int i = 0; i < contorno.length; i += 2) {
			x0 = Math.min(x0, contorno[i]);
			x1 = Math.max(x1, contorno[i]);
			z0 = Math.min(z0, contorno[i + 1]);
			z1 = Math.max(z1, contorno[i + 1]);
		}
		final ScreenRectangle caixa = new ScreenRectangle(Mth.floor(x0), Mth.floor(z0), Mth.ceil(x1 - x0) + 1, Mth.ceil(z1 - z0) + 1).transformMaxBounds(pose);
		final ScreenRectangle visivel = corte == null ? caixa : corte.intersection(caixa);
		if (visivel == null)
			return;

		final AbstractTexture papel = Minecraft.getInstance().getTextureManager().getTexture(PAPEL);
		final double lp = (double) LADO_PAPEL * escala;
		g.guiRenderState.submitGuiElement(new Chao(pose, TextureSetup.singleTexture(papel.getTextureView(), RenderSystem.getSamplerCache().getRepeat(filtro)),
				comTextura(contorno, -Mth.positiveModulo(x, lp), -Mth.positiveModulo(z, lp), lp), cor, corte, visivel));
		if (caderno == null)
			return;
		final double lado = Folha.LADO * zoom.vezes();
		for (int fx = Mth.floor((x + x0) / lado); fx <= Mth.floor((x + x1) / lado); fx++)
			for (int fz = Mth.floor((z + z0) / lado); fz <= Mth.floor((z + z1) / lado); fz++) {
				final Folha f = caderno.naTela(fx, fz);
				if (f == null)
					continue;
				final float px = (float) (fx * lado - x), pz = (float) (fz * lado - z);
				final float[] pedaco = cortar(contorno, px, pz, (float) (px + lado), (float) (pz + lado));
				if (pedaco.length < 6)
					continue;
				final int forca = (int) Math.min(255, (Util.getMillis() - f.nasceu) * 255 / SURGE);
				g.guiRenderState.submitGuiElement(new Chao(pose, TextureSetup.singleTexture(f.vista(zoom.nivel()),
						RenderSystem.getSamplerCache().getClampToEdge(filtro)),
						comTextura(pedaco, px, pz, lado), forca << 24 | cor & 0xFFFFFF, corte, visivel));
			}
	}

	private static float[] comTextura(float[] contorno, double x, double z, double lado) {
		final float[] p = new float[contorno.length * 2];
		for (int i = 0; i < contorno.length; i += 2) {
			p[2 * i] = contorno[i];
			p[2 * i + 1] = contorno[i + 1];
			p[2 * i + 2] = (float) ((contorno[i] - x) / lado);
			p[2 * i + 3] = (float) ((contorno[i + 1] - z) / lado);
		}
		return p;
	}

	/** O contorno em volta do meio com este raio. */
	public static float[] redondo(float raio) {
		final int lados = 64;
		final float[] c = new float[2 * lados];
		for (int i = 0; i < lados; i++) {
			c[2 * i] = -raio * Mth.sin(Mth.TWO_PI * i / lados);
			c[2 * i + 1] = -raio * Mth.cos(Mth.TWO_PI * i / lados);
		}
		return c;
	}

	/** O que sobra do contorno dentro deste retângulo (vazio se nada sobra), cortando um lado de cada vez. */
	static float[] cortar(float[] contorno, float x0, float z0, float x1, float z1) {
		return lado(lado(lado(lado(contorno, 0, 1, x0), 0, -1, -x1), 1, 1, z0), 1, -1, -z1);
	}

	/** Fica com o que tem {@code sinal * eixo >= ate}. */
	private static float[] lado(float[] c, int eixo, int sinal, float ate) {
		final float[] fica = new float[c.length * 2 + 4];
		int n = 0;
		for (int i = 0; i < c.length; i += 2) {
			final int j = (i + 2) % c.length;
			final float a = sinal * c[i + eixo] - ate, b = sinal * c[j + eixo] - ate;
			if (a >= 0) {
				fica[n++] = c[i];
				fica[n++] = c[i + 1];
			}
			if (a >= 0 != b >= 0) {
				final float t = a / (a - b);
				fica[n++] = c[i] + (c[j] - c[i]) * t;
				fica[n++] = c[i + 1] + (c[j + 1] - c[i + 1]) * t;
			}
		}
		return Arrays.copyOf(fica, n);
	}

	@Override
	public RenderPipeline pipeline() {
		return RenderPipelines.GUI_TEXTURED;
	}

	@Override
	public void buildVertices(VertexConsumer b) {
		final int n = pontos.length / 4;
		for (int i = 1; i < n - 1; i += 2)
			for (int canto = 0; canto < 4; canto++) {
				final int k = canto == 0 ? 0 : Math.min(i + canto - 1, n - 1);
				b.addVertexWith2DPose(pose, pontos[4 * k], pontos[4 * k + 1]).setUv(pontos[4 * k + 2], pontos[4 * k + 3]).setColor(cor);
			}
	}
}
