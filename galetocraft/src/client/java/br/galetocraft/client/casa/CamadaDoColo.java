package br.galetocraft.client.casa;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** O galeto debaixo do braço, preso ao corpo do jogador: abaixa quando ele se agacha e deita quando ele nada. */
final class CamadaDoColo extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** Do pescoço (origem do corpo no modelo) até a altura do ombro, em blocos. */
	private static final float OMBRO = 2 / 16f;

	CamadaDoColo(RenderLayerParent<AvatarRenderState, PlayerModel> pessoa) {
		super(pessoa);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector fila, int luz, AvatarRenderState estado, float giro, float inclinacao) {
		final GaletoNoColo.Carga c = GaletoNoColo.carga(estado);
		if (c == null)
			return;
		pose.pushPose();
		getParentModel().root().translateAndRotate(pose);
		getParentModel().body.translateAndRotate(pose);
		pose.translate((c.esquerdo() ? 1 : -1) * c.ficha().lado(), OMBRO - c.ficha().cima(), -c.ficha().frente());
		pose.scale(-1, -1, 1);
		GaletoNoColo.desenhar(c, pose, fila);
		pose.popPose();
	}
}
