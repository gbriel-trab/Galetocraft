package br.galetocraft.client.vila;

import br.galetocraft.client.tela.AvisoDaVila;
import br.galetocraft.vila.PlacaBlock;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Vilas;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** O povo e os blocos das vilas: corpos, roupas, jeito de andar, bancas e a placa com o nome. */
public final class VilasCliente {
	private VilasCliente() {}

	public static void registrar() {
		PovoRenderer.registrarCorpos();
		EntityRenderers.register(PovoEntity.TIPO, PovoRenderer::new);
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, Vilas.blocos());
		PlacaRenderer.registrar();
		AvisoDaVila.registrar();
	}
}
