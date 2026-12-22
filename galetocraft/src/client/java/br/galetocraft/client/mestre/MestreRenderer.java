package br.galetocraft.client.mestre;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mestre.MestreEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Desenha o Mestre Elemental com o modelo humano do jogo e a aparência de cada um (textures/entity/mestre/&lt;id&gt;.png). */
public class MestreRenderer extends HumanoidMobRenderer<MestreEntity, MestreRenderer.Estado, HumanoidModel<MestreRenderer.Estado>> {
	public static class Estado extends HumanoidRenderState {
		public String slug = "terreiro";
	}

	public MestreRenderer(EntityRendererProvider.Context contexto) {
		super(contexto, new HumanoidModel<>(contexto.bakeLayer(ModelLayers.PLAYER)), 0.5f);
	}

	@Override
	public Estado createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(MestreEntity mestre, Estado estado, float tick) {
		super.extractRenderState(mestre, estado, tick);
		estado.slug = mestre.slug();
	}

	@Override
	public Identifier getTextureLocation(Estado estado) {
		return GaletocraftMod.id("textures/entity/mestre/" + estado.slug + ".png");
	}
}
