package br.galetocraft.client.obra;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import br.galetocraft.client.obra.Casas.Casa;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/**
 * A cara de uma casa num quadradinho: desenhada em 3D uma vez só, de três quartos, e depois uma figura como outra qualquer. Assim a
 * miniatura é sempre a da casa de verdade, sem um desenho a mais no jogo, e uma página cheia delas não pesa.
 *
 * @param casa null = a figura já existe
 * @param pose onde está desenhando quem a pede: um aviso, por exemplo, desliza pela beira da tela
 */
public record Miniatura(String chave, @Nullable Casa casa, int cor, int x0, int y0, int x1, int y1, float scale, Matrix3x2f pose) implements PictureInPictureRenderState {
	private static final float GIRO = 35, DE_CIMA = 28;
	private static final Set<String> PRONTAS = new HashSet<>();
	private static final Map<String, Figura> FIGURAS = new HashMap<>();

	private record Figura(GpuTexture textura, GpuTextureView vista) {
		void soltar() {
			vista.close();
			textura.close();
		}
	}

	/** Desenha a miniatura nesta caixa quadrada, com a cor multiplicada por {@code cor}. Devolve se ela já existe. */
	public static boolean desenhar(GuiGraphics g, String planta, String variante, int x, int y, int lado, int cor) {
		final String chave = planta + "#" + variante + "#" + lado * Minecraft.getInstance().getWindow().getGuiScale();
		final Casa c = PRONTAS.contains(chave) ? null : Casas.pronta(planta, variante);
		if (c == null && !PRONTAS.contains(chave))
			return false;
		g.guiRenderState.submitPicturesInPictureState(new Miniatura(chave, c, cor, x, y, x + lado, y + lado, c == null ? 1 : CasaNaTela.cabe(c.malha, lado, lado, DE_CIMA), new Matrix3x2f(g.pose())));
		return true;
	}

	/** Na linha do jogo, que é também a do desenho. */
	static void esquecer() {
		FIGURAS.values().forEach(Figura::soltar);
		FIGURAS.clear();
		PRONTAS.clear();
	}

	@Override
	public @Nullable ScreenRectangle scissorArea() {
		return null;
	}

	@Override
	public @Nullable ScreenRectangle bounds() {
		return new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformMaxBounds(pose);
	}

	static final class Desenho extends PictureInPictureRenderer<Miniatura> {
		private final CachedOrthoProjectionMatrixBuffer projecao = new CachedOrthoProjectionMatrixBuffer("galetocraft miniatura", -1000, 1000, true);

		Desenho(MultiBufferSource.BufferSource fila) {
			super(fila);
		}

		@Override
		public Class<Miniatura> getRenderStateClass() {
			return Miniatura.class;
		}

		@Override
		protected String getTextureLabel() {
			return "galetocraft miniatura";
		}

		@Override
		public void prepare(Miniatura m, GuiRenderState tela, int escala) {
			if (m.casa != null && !FIGURAS.containsKey(m.chave)) {
				FIGURAS.put(m.chave, pintar(m, (m.x1 - m.x0) * escala, escala));
				PRONTAS.add(m.chave);
			}
			final Figura f = FIGURAS.get(m.chave);
			if (f != null)
				tela.submitBlitToCurrentLayer(new BlitRenderState(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
						TextureSetup.singleTexture(f.vista, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)), m.pose(), m.x0, m.y0, m.x1, m.y1, 0, 1, 1, 0, m.cor, null));
		}

		private Figura pintar(Miniatura m, int lado, int escala) {
			final GpuDevice placa = RenderSystem.getDevice();
			final GpuTexture textura = placa.createTexture(this::getTextureLabel, GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, lado, lado, 1, 1);
			final GpuTextureView vista = placa.createTextureView(textura);
			try (GpuTexture fundura = placa.createTexture(this::getTextureLabel, GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.DEPTH32, lado, lado, 1, 1);
					GpuTextureView daFundura = placa.createTextureView(fundura)) {
				placa.createCommandEncoder().clearColorAndDepthTextures(textura, 0, fundura, 1);
				RenderSystem.setProjectionMatrix(projecao.getBuffer(lado, lado), ProjectionType.ORTHOGRAPHIC);
				RenderSystem.outputColorTextureOverride = vista;
				RenderSystem.outputDepthTextureOverride = daFundura;
				final PoseStack pose = new PoseStack();
				pose.translate(lado / 2f, lado / 2f, 0);
				pose.scale(escala * m.scale, escala * m.scale, -escala * m.scale);
				renderToTexture(m, pose);
				bufferSource.endBatch();
				RenderSystem.outputColorTextureOverride = null;
				RenderSystem.outputDepthTextureOverride = null;
			}
			return new Figura(textura, vista);
		}

		@Override
		protected void renderToTexture(Miniatura m, PoseStack pose) {
			CasaNaTela.casa(m.casa, pose, bufferSource, GIRO, DE_CIMA);
		}

		@Override
		public void close() {
			super.close();
			projecao.close();
		}
	}
}
