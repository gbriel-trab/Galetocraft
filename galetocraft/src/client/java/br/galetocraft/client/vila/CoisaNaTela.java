package br.galetocraft.client.vila;

import br.galetocraft.vila.Coisa;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Uma coisa do largo em 3D numa caixa da tela, do maior tamanho que couber, seja ela um berço ou uma carroça.
 *
 * @param giro quantos graus ela virou (0 = a frente para quem olha)
 */
public record CoisaNaTela(Medida medida, float giro, int x0, int y0, int x1, int y1, float scale) implements PictureInPictureRenderState {
	/** De que lado se olha para ela: um pouco de lado e um pouco de cima. */
	public static final float GIRO = 28, INCLINA = 22;
	/** Até onde ela vira para um lado e para o outro sem sair da caixa. */
	private static final float VIRA = 14;
	private static final int CLARO = 15728880;

	/** O desenho dela e o espaço que ele ocupa visto dali, em blocos: o meio e o tamanho. */
	public record Medida(BlockStateModel modelo, Vector3f meio, float cx, float cy, float largura, float altura) {
		public static Medida de(Coisa coisa, boolean feita) {
			final BlockStateModel modelo = Minecraft.getInstance().getBlockRenderer().getBlockModel(coisa.bloco(feita));
			final List<Vector3fc> pontos = new ArrayList<>();
			for (BlockModelPart parte : modelo.collectParts(RandomSource.create(1))) {
				for (Direction d : Direction.values())
					parte.getQuads(d).forEach(q -> juntar(q, pontos));
				parte.getQuads(null).forEach(q -> juntar(q, pontos));
			}
			final Vector3f de = new Vector3f(Float.MAX_VALUE), ate = new Vector3f(-Float.MAX_VALUE);
			for (Vector3fc p : pontos) {
				de.min(p);
				ate.max(p);
			}
			final Vector3f meio = new Vector3f(de).add(ate).mul(0.5f), v = new Vector3f();
			float x0 = Float.MAX_VALUE, y0 = x0, x1 = -x0, y1 = -x0;
			for (float giro : new float[] { GIRO - VIRA, GIRO, GIRO + VIRA }) {
				final Matrix4f vista = new Matrix4f().rotateX(-INCLINA * Mth.DEG_TO_RAD).rotateY(giro * Mth.DEG_TO_RAD);
				for (Vector3fc p : pontos) {
					vista.transformPosition(p.sub(meio, v));
					x0 = Math.min(x0, v.x);
					x1 = Math.max(x1, v.x);
					y0 = Math.min(y0, v.y);
					y1 = Math.max(y1, v.y);
				}
			}
			return new Medida(modelo, meio, (x0 + x1) / 2, (y0 + y1) / 2, x1 - x0, y1 - y0);
		}

		private static void juntar(BakedQuad q, List<Vector3fc> pontos) {
			pontos.addAll(List.of(q.position0(), q.position1(), q.position2(), q.position3()));
		}
	}

	/**
	 * Desenha a coisa nesta caixa.
	 *
	 * @param vira de −1 a 1: quanto ela balança para um lado ou para o outro
	 */
	public static void desenhar(GuiGraphics g, Medida m, float vira, int x0, int y0, int x1, int y1) {
		if (x1 > x0 && y1 > y0)
			g.guiRenderState.submitPicturesInPictureState(
					new CoisaNaTela(m, GIRO + vira * VIRA, x0, y0, x1, y1, Math.min((x1 - x0 - 1) / m.largura, (y1 - y0 - 1) / m.altura)));
	}

	static void registrar() {
		SpecialGuiElementRegistry.register(c -> new Desenho(c.vertexConsumers()));
	}

	@Override
	public @Nullable ScreenRectangle scissorArea() {
		return null;
	}

	@Override
	public @Nullable ScreenRectangle bounds() {
		return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null);
	}

	private static final class Desenho extends PictureInPictureRenderer<CoisaNaTela> {
		private Desenho(MultiBufferSource.BufferSource fila) {
			super(fila);
		}

		@Override
		public Class<CoisaNaTela> getRenderStateClass() {
			return CoisaNaTela.class;
		}

		@Override
		protected String getTextureLabel() {
			return "galetocraft pedido";
		}

		@Override
		protected float getTranslateY(int altura, int escala) {
			return altura / 2f;
		}

		@Override
		protected void renderToTexture(CoisaNaTela c, PoseStack pose) {
			final Minecraft mc = Minecraft.getInstance();
			final Medida m = c.medida;
			mc.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
			pose.mulPose(Axis.ZP.rotationDegrees(180));
			pose.translate(-m.cx, -m.cy, 0);
			pose.mulPose(Axis.XP.rotationDegrees(-INCLINA));
			pose.mulPose(Axis.YP.rotationDegrees(c.giro));
			pose.translate(-m.meio.x, -m.meio.y, -m.meio.z);
			final FeatureRenderDispatcher desenho = mc.gameRenderer.getFeatureRenderDispatcher();
			desenho.getSubmitNodeStorage().submitBlockModel(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), m.modelo, 1, 1, 1, CLARO, OverlayTexture.NO_OVERLAY, 0);
			desenho.renderAllFeatures();
		}
	}
}
