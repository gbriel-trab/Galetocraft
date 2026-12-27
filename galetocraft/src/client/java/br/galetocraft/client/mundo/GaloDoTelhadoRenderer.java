package br.galetocraft.client.mundo;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mundo.GaloDoTelhado;
import br.galetocraft.mundo.GaloDoTelhadoBlock;
import br.galetocraft.mundo.GaloDoTelhadoMemoria;
import br.galetocraft.mundo.GaloDoTelhadoRegras.Apoio;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A parte do galo do telhado que gira: a seta e o galo de chapa. O pé e a rosa dos ventos são o próprio bloco. */
public final class GaloDoTelhadoRenderer implements BlockEntityRenderer<GaloDoTelhadoMemoria, GaloDoTelhadoRenderer.Estado> {
	/** Ele é feito para se ver de longe, contra o céu: some junto com o telhado, não antes. */
	private static final int LONGE = 256;
	private static final Identifier MODELO = GaletocraftMod.id("block/galo_do_telhado_gira");
	private static final ExtraModelKey<BlockStateModel> GIRA = ExtraModelKey.create(MODELO::toString);

	public static final class Estado extends BlockEntityRenderState {
		float angulo;
		boolean baixo;
	}

	public GaloDoTelhadoRenderer(BlockEntityRendererProvider.Context contexto) {}

	public static void registrar() {
		ModelLoadingPlugin.register(c -> c.addModel(GIRA, SimpleUnbakedExtraModel.blockStateModel(MODELO)));
		BlockEntityRenderers.register(GaloDoTelhado.MEMORIA, GaloDoTelhadoRenderer::new);
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(GaloDoTelhadoMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		s.angulo = e.giro().angulo(parcial);
		s.baixo = e.getBlockState().getValue(GaloDoTelhadoBlock.APOIO) == Apoio.BAIXO;
		if (e.getLevel() != null) // a luz de onde o galo está, não a do pé dele
			s.lightCoords = LevelRenderer.getLightColor(e.getLevel(), e.getBlockPos().above());
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		final BlockStateModel modelo = Minecraft.getInstance().getModelManager().getModel(GIRA);
		if (modelo == null)
			return;
		pose.pushPose();
		pose.translate(0.5, e.baixo ? -0.5 : 0, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(-e.angulo));
		pose.translate(-0.5, 0, -0.5);
		fila.submitBlockModel(pose, RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS), modelo, 1, 1, 1, e.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	@Override
	public int getViewDistance() {
		return LONGE;
	}
}
