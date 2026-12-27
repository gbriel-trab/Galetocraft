package br.galetocraft.client.comercio;

import java.util.EnumMap;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.vila.Oficio;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.jspecify.annotations.Nullable;

/**
 * Quem vende e a banca dela, em 3D no meio de uma tela. De noite, sem a banca: ela aparece na janela, de touca.
 *
 * @param base a altura, em blocos, do pé do retângulo: acima de zero corta as pernas da banca e mostra a pessoa maior
 */
public record Vitrine(PovoRenderer.Estado quem, @Nullable Oficio banca, float base, int x0, int y0, int x1, int y1, float scale) implements PictureInPictureRenderState {
	/** A gente olha um pouco de cima, para ver o que está em cima da banca. */
	public static final float DE_CIMA = 9;
	/** Do meio da pessoa até a beira de lá da banca. */
	private static final float BANCA = -1.32f;
	/** O varal de ervas da banca de raízes fica na altura dos olhos: no retrato ela desce, e o rosto aparece. */
	private static final float RAIZES_DESCE = 0.5f;
	private static final int CLARO = 15728880;

	private static final Map<Oficio, ExtraModelKey<BlockStateModel>> BANCAS = new EnumMap<>(Oficio.class);
	private static final ExtraModelKey<BlockStateModel> TOUCA = chave("touca");

	private static ExtraModelKey<BlockStateModel> chave(String nome) {
		return ExtraModelKey.create(() -> "galetocraft:block/" + nome);
	}

	static void registrar() {
		for (Oficio o : Oficio.values())
			if (o != Oficio.MORADOR)
				BANCAS.put(o, chave("banca/" + o.id()));
		ModelLoadingPlugin.register(c -> {
			BANCAS.forEach((o, k) -> c.addModel(k, SimpleUnbakedExtraModel.blockStateModel(GaletocraftMod.id("block/banca/" + o.id()))));
			c.addModel(TOUCA, SimpleUnbakedExtraModel.blockStateModel(GaletocraftMod.id("block/touca")));
		});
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

	private static final class Desenho extends PictureInPictureRenderer<Vitrine> {
		private Desenho(MultiBufferSource.BufferSource fila) {
			super(fila);
		}

		@Override
		public Class<Vitrine> getRenderStateClass() {
			return Vitrine.class;
		}

		@Override
		protected String getTextureLabel() {
			return "galetocraft loja";
		}

		@Override
		protected void renderToTexture(Vitrine v, PoseStack pose) {
			final Minecraft mc = Minecraft.getInstance();
			mc.gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
			pose.translate(0, v.base, 0);
			pose.mulPose(Axis.ZP.rotationDegrees(180));
			pose.mulPose(Axis.XP.rotationDegrees(-DE_CIMA));
			final FeatureRenderDispatcher desenho = mc.gameRenderer.getFeatureRenderDispatcher();
			final SubmitNodeCollector fila = desenho.getSubmitNodeStorage();
			mc.getEntityRenderDispatcher().submit(v.quem, new CameraRenderState(), 0, 0, 0, pose, fila);
			if (v.banca != null) {
				pose.pushPose();
				pose.translate(-0.5f, v.banca == Oficio.RAIZES ? -RAIZES_DESCE : 0, BANCA);
				modelo(BANCAS.get(v.banca), pose, fila);
				pose.popPose();
			}
			if (v.quem.touca) { // na testa, e vai com a cabeça
				pose.pushPose();
				pose.mulPose(Axis.YP.rotationDegrees(180 - v.quem.bodyRot));
				pose.translate(0, 1.5f, 0);
				pose.mulPose(Axis.YP.rotationDegrees(-v.quem.yRot));
				pose.mulPose(Axis.XP.rotationDegrees(-v.quem.xRot));
				pose.translate(-0.5f, 0.33f, -0.5f);
				modelo(TOUCA, pose, fila);
				pose.popPose();
			}
			desenho.renderAllFeatures();
		}

		private static void modelo(@Nullable ExtraModelKey<BlockStateModel> chave, PoseStack pose, SubmitNodeCollector fila) {
			final BlockStateModel modelo = chave == null ? null : Minecraft.getInstance().getModelManager().getModel(chave);
			if (modelo != null)
				fila.submitBlockModel(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), modelo, 1, 1, 1, CLARO, OverlayTexture.NO_OVERLAY, 0);
		}
	}
}
