package br.galetocraft.client;

import br.galetocraft.rinha.GalinhaTorcida;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.world.entity.animal.chicken.Chicken;

/** Desenho da galinha da Torcida: a galinha branca comum, tingida com a cor sorteada pelo servidor. */
public class GalinhaTorcidaRenderer extends ChickenRenderer {
	/** O estado do desenho guarda a cor de tinta. */
	public static class Estado extends ChickenRenderState {
		public int cor = 0xFFFFFFFF;
	}

	public GalinhaTorcidaRenderer(EntityRendererProvider.Context contexto) {
		super(contexto);
	}

	@Override
	public ChickenRenderState createRenderState() {
		return new Estado();
	}

	@Override
	public void extractRenderState(Chicken e, ChickenRenderState s, float tick) {
		super.extractRenderState(e, s, tick);
		if (e instanceof GalinhaTorcida g && s instanceof Estado st)
			st.cor = g.cor();
	}

	@Override
	protected int getModelTint(ChickenRenderState s) {
		return s instanceof Estado st ? st.cor : 0xFFFFFFFF;
	}
}
