package br.galetocraft.client.obra;

import br.galetocraft.client.obra.Casas.Casa;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Uma casa em 3D numa caixa da tela, girando: a mesma que os galetos vão levantar.
 *
 * @param giro    quantos graus ela virou (0 = a frente para quem olha)
 * @param inclina quanto se olha de cima, em graus
 */
public record CasaNaTela(Casa casa, float giro, float inclina, int x0, int y0, int x1, int y1, float scale) implements PictureInPictureRenderState {
	private static final int CLARO = 15728880;

	/** Desenha a casa nesta caixa, inteira em qualquer giro. Devolve se ela já estava pronta. */
	public static boolean desenhar(GuiGraphics g, String planta, String variante, float giro, float inclina, int x0, int y0, int x1, int y1) {
		final Casa c = Casas.pronta(planta, variante);
		if (c == null || x1 <= x0 || y1 <= y0)
			return false;
		g.guiRenderState.submitPicturesInPictureState(new CasaNaTela(c, giro, inclina, x0, y0, x1, y1, cabe(c.malha, x1 - x0, y1 - y0, inclina)));
		return true;
	}

	/** Quantos pontos por bloco, para ela caber girando. */
	static float cabe(Malha m, int w, int h, float inclina) {
		final double diagonal = Math.hypot(m.largura, m.fundo), i = inclina * Mth.DEG_TO_RAD;
		return (float) Math.min((w - 2) / diagonal, (h - 2) / (m.altura * Math.cos(i) + diagonal * Math.sin(i)));
	}

	@Override
	public @Nullable ScreenRectangle scissorArea() {
		return null;
	}

	@Override
	public @Nullable ScreenRectangle bounds() {
		return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null);
	}

	/** Com o meio da casa na origem, a frente (o norte dela) para quem olha. */
	static void casa(Casa c, PoseStack pose, MultiBufferSource.BufferSource fila, float giro, float inclina) {
		final Minecraft mc = Minecraft.getInstance();
		pose.mulPose(Axis.ZP.rotationDegrees(180));
		pose.mulPose(Axis.XP.rotationDegrees(-inclina));
		pose.mulPose(Axis.YP.rotationDegrees(giro));
		pose.translate(-c.malha.largura / 2f, -c.malha.altura / 2f, -c.malha.fundo / 2f);
		c.malha.desenhar(pose.last(), fila.getBuffer(RenderTypes.cutoutMovingBlock()), false);
		if (mc.level != null) {
			final FeatureRenderDispatcher desenho = mc.gameRenderer.getFeatureRenderDispatcher();
			for (BlockEntity b : c.aParte(mc))
				aParte(mc.getBlockEntityRenderDispatcher(), b, pose, desenho);
			desenho.renderAllFeatures();
		}
		c.malha.desenhar(pose.last(), fila.getBuffer(RenderTypes.translucentMovingBlock()), true);
	}

	private static <E extends BlockEntity, S extends BlockEntityRenderState> void aParte(BlockEntityRenderDispatcher quem, E b, PoseStack pose, FeatureRenderDispatcher desenho) {
		final var renderer = quem.<E, S>getRenderer(b);
		final S estado = renderer.createRenderState();
		renderer.extractRenderState(b, estado, 0, b.getBlockPos().getCenter(), null);
		estado.lightCoords = CLARO;
		pose.pushPose();
		pose.translate(b.getBlockPos().getX(), b.getBlockPos().getY(), b.getBlockPos().getZ());
		renderer.submit(estado, pose, desenho.getSubmitNodeStorage(), new CameraRenderState());
		pose.popPose();
	}

	static final class Desenho extends PictureInPictureRenderer<CasaNaTela> {
		Desenho(MultiBufferSource.BufferSource fila) {
			super(fila);
		}

		@Override
		public Class<CasaNaTela> getRenderStateClass() {
			return CasaNaTela.class;
		}

		@Override
		protected String getTextureLabel() {
			return "galetocraft casa";
		}

		@Override
		protected float getTranslateY(int altura, int escala) {
			return altura / 2f;
		}

		@Override
		protected void renderToTexture(CasaNaTela c, PoseStack pose) {
			casa(c.casa, pose, bufferSource, c.giro, c.inclina);
		}
	}
}
