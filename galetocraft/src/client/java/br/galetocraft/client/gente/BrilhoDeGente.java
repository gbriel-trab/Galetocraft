package br.galetocraft.client.gente;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** O que fica aceso no escuro: brasa, faísca, água-viva. É a folha {@code <pele>_brilho.png}, para quem tem uma. */
public class BrilhoDeGente<E extends EntityRenderState, M extends EntityModel<E>> extends RenderLayer<E, M> {
	private final Function<E, Identifier> pele;
	private final Map<Identifier, Optional<RenderType>> brilhos = new HashMap<>();

	public BrilhoDeGente(RenderLayerParent<E, M> pai, Function<E, Identifier> pele) {
		super(pai);
		this.pele = pele;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector fila, int luz, E e, float giro, float inclina) {
		brilhos.computeIfAbsent(pele.apply(e), p -> {
			final Identifier brilho = p.withPath(c -> c.replace(".png", "_brilho.png"));
			return Minecraft.getInstance().getResourceManager().getResource(brilho).map(r -> RenderTypes.eyes(brilho));
		}).ifPresent(tipo -> fila.order(1).submitModel(getParentModel(), e, pose, tipo, luz, OverlayTexture.NO_OVERLAY, -1, null, e.outlineColor, null));
	}
}
