package br.galetocraft.client.desafio;

import br.galetocraft.desafio.TacaBlock.Gravado;
import br.galetocraft.desafio.TacaMemoria;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** O nome gravado na chapa da taça e, para quem está com a mira nela, também o do galeto. */
public final class TacaRenderer implements BlockEntityRenderer<TacaMemoria, TacaRenderer.Estado> {
	private static final double PERTO = 10;
	/** O meio da frente da chapa, com a taça olhando para o norte. */
	private static final Vec3 CHAPA = new Vec3(0.5, 0.09375, 0.1655);

	public static final class Estado extends BlockEntityRenderState {
		private Gravado gravado = Gravado.NINGUEM;
		private boolean perto, naMira;
	}

	private final Font font;

	public TacaRenderer(BlockEntityRendererProvider.Context contexto) {
		font = contexto.font();
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(TacaMemoria e, Estado s, float parcial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay rachadura) {
		BlockEntityRenderer.super.extractRenderState(e, s, parcial, camera, rachadura);
		s.gravado = e.gravado();
		s.perto = camera.closerThan(e.getBlockPos().getCenter(), PERTO);
		final Minecraft mc = Minecraft.getInstance();
		s.naMira = mc.screen == null && !mc.options.hideGui && mc.hitResult instanceof BlockHitResult b && b.getBlockPos().equals(e.getBlockPos());
	}

	@Override
	public void submit(Estado e, PoseStack pose, SubmitNodeCollector fila, CameraRenderState camera) {
		if (e.gravado.vazio() || !e.perto)
			return;
		pose.pushPose();
		EscadaRenderer.girar(e, pose);
		pose.translate(CHAPA.x, CHAPA.y, CHAPA.z);
		pose.scale(-1, -1, 1);
		CopaRenderer.linha(font, e, pose, fila, Component.literal(e.gravado.dono()), 0, 0, 0.0095f, 0.46f);
		pose.popPose();
		if (e.naMira)
			fila.submitNameTag(pose, new Vec3(0.5, 1.15, 0.5), 0, Component.literal("★ " + e.gravado.dono() + " · " + e.gravado.galeto()), true, 15728880, 1, camera);
	}
}
