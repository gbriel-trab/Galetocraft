package br.galetocraft.client.desafio;

import java.util.EnumMap;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.desafio.Fita;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** O laço de fita amarrado na travessa: nó, duas alças, duas pontas e a etiqueta de papel com o número do degrau. */
final class Laco {
	/** O meio da etiqueta, a partir do nó, em pixels do bloco: para baixo e para a frente (y e z do modelo). */
	static final float ETIQUETA_Y = 5.6f, ETIQUETA_Z = -1.15f;

	private static final Map<Fita, RenderType> PANOS = new EnumMap<>(Fita.class);
	private static ModelPart corpo;

	private Laco() {}

	static void desenhar(Fita fita, PoseStack pose, SubmitNodeCollector fila, int luz) {
		if (corpo == null)
			corpo = montar();
		fila.submitModelPart(corpo, pose, PANOS.computeIfAbsent(fita, f -> RenderTypes.entityCutoutNoCull(GaletocraftMod.id("textures/entity/desafio/fita_" + f.id() + ".png"))),
				luz, OverlayTexture.NO_OVERLAY, null);
	}

	/** Como todo modelo do Minecraft: o y cresce para baixo e a frente é −z. O nó fica em 0 0 0. */
	private static ModelPart montar() {
		final MeshDefinition malha = new MeshDefinition();
		final PartDefinition raiz = malha.getRoot();
		raiz.addOrReplaceChild("no", CubeListBuilder.create().texOffs(0, 0).addBox(-1, -1, -1, 2, 2, 2), PartPose.ZERO);
		raiz.addOrReplaceChild("alca_d", CubeListBuilder.create().texOffs(8, 0).addBox(0, -1.5f, -0.5f, 4, 3, 1), PartPose.offsetAndRotation(0.6f, -0.2f, 0, 0, 0.18f, -0.3f));
		raiz.addOrReplaceChild("alca_e", CubeListBuilder.create().texOffs(18, 0).addBox(-4, -1.5f, -0.5f, 4, 3, 1), PartPose.offsetAndRotation(-0.6f, -0.2f, 0, 0, -0.18f, 0.3f));
		raiz.addOrReplaceChild("ponta_d", CubeListBuilder.create().texOffs(0, 5).addBox(-1, 0, -0.3f, 2, 6, 0.6f), PartPose.offsetAndRotation(0.7f, 0.4f, 0, 0, 0, -0.5f));
		raiz.addOrReplaceChild("ponta_e", CubeListBuilder.create().texOffs(8, 5).addBox(-1, 0, -0.3f, 2, 5, 0.6f), PartPose.offsetAndRotation(-0.7f, 0.4f, 0, 0, 0, 0.5f));
		raiz.addOrReplaceChild("etiqueta", CubeListBuilder.create().texOffs(16, 8).addBox(-2.5f, -2, -0.2f, 5, 4, 0.4f), PartPose.offset(0, ETIQUETA_Y, ETIQUETA_Z + 0.25f));
		return LayerDefinition.create(malha, 32, 16).bakeRoot();
	}
}
