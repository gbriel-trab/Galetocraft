package br.galetocraft.client.mestre;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import br.galetocraft.mestre.CadeiraBlock;
import br.galetocraft.mestre.MestreEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;

/** O Mestre que vai à Noite dos Mestres leva a cadeira dele nas costas, com o encosto junto do corpo. */
final class CadeiraNasCostas extends RenderLayer<MestreRenderer.Estado, MestreRenderer.Modelo> {
	private static final float TAMANHO = 0.72f;

	CadeiraNasCostas(RenderLayerParent<MestreRenderer.Estado, MestreRenderer.Modelo> pai) {
		super(pai);
	}

	static boolean leva(MestreEntity m) {
		return m.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof BlockItem b && b.getBlock() instanceof CadeiraBlock;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector fila, int luz, MestreRenderer.Estado e, float giro, float inclina) {
		final CadeiraBlock cadeira = e.comCadeira ? CadeiraBlock.cadeiras().get(e.slug) : null;
		if (cadeira == null)
			return;
		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		// no corpo, o eixo y desce e as costas ficam em +z
		pose.translate(0, 0.78f, 0.14f);
		pose.scale(TAMANHO, -TAMANHO, TAMANHO);
		pose.mulPose(Axis.XP.rotationDegrees(-6));
		pose.translate(-0.5f, 0, 0);
		fila.submitBlock(pose, cadeira.defaultBlockState().setValue(CadeiraBlock.FACING, Direction.SOUTH), luz, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}
}
