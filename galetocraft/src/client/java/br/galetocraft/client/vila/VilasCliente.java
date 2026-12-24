package br.galetocraft.client.vila;

import br.galetocraft.vila.PovoEntity;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** O povo das vilas: corpos, roupas e jeito de andar. */
public final class VilasCliente {
	private VilasCliente() {}

	public static void registrar() {
		PovoRenderer.registrarCorpos();
		EntityRenderers.register(PovoEntity.TIPO, PovoRenderer::new);
	}
}
