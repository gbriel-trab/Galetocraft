package br.galetocraft.client.vila;

import br.galetocraft.client.tela.AvisoDaVila;
import br.galetocraft.client.tela.TelaConversa;
import br.galetocraft.client.tela.TelaQuadro;
import br.galetocraft.client.vila.passagem.Peca;
import br.galetocraft.client.vila.passagem.TendaRenderer;
import br.galetocraft.client.vila.passagem.ViajanteRenderer;
import br.galetocraft.vila.Aprendizes;
import br.galetocraft.vila.PlacaBlock;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Quadro;
import br.galetocraft.vila.Vilas;
import br.galetocraft.vila.passagem.TendaEntity;
import br.galetocraft.vila.passagem.ViajanteEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** O povo e os blocos das vilas: corpos, roupas, jeito de andar, bancas e a placa com o nome. */
public final class VilasCliente {
	private VilasCliente() {}

	public static void registrar() {
		PovoRenderer.registrarCorpos();
		Peca.registrar();
		EntityRenderers.register(PovoEntity.TIPO, PovoRenderer::new);
		EntityRenderers.<PovoEntity>register(ViajanteEntity.TIPO, ViajanteRenderer::new);
		EntityRenderers.register(TendaEntity.TIPO, TendaRenderer::new);
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, Vilas.blocos());
		PlacaRenderer.registrar();
		AvisoDaVila.registrar();
		CoisaNaTela.registrar();
		ClientPlayNetworking.registerGlobalReceiver(Quadro.Mostra.TIPO, (m, ctx) -> TelaQuadro.receber(m));
		ClientPlayNetworking.registerGlobalReceiver(Aprendizes.Abrir.TIPO, (a, ctx) -> ctx.client().setScreen(TelaConversa.aprendiz(a)));
	}
}
