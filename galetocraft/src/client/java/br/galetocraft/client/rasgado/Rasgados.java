package br.galetocraft.client.rasgado;

import br.galetocraft.client.tela.TelaAchado;
import br.galetocraft.client.tela.TelaMesa;
import br.galetocraft.rasgado.BauBlock;
import br.galetocraft.rasgado.BauMemoria;
import br.galetocraft.registro.EnfeiteMemoria;
import br.galetocraft.registro.EnfeitesDoMapa;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

/** Tudo o que o mapa rasgado liga na inicialização do cliente. */
public final class Rasgados {
	private Rasgados() {}

	public static void registrar() {
		TelaMesa.registrar();
		TelaAchado.registrar();
		XisNaTela.registrar();
		OssoRenderer.registrarModelos();
		BlockEntityRenderers.register(BauMemoria.TIPO, OssoRenderer::bau);
		BlockEntityRenderers.register(EnfeiteMemoria.TIPO, OssoRenderer::enfeite);
		BlockRenderLayerMap.putBlock(BauBlock.BAU, ChunkSectionLayer.CUTOUT);
		EnfeitesDoMapa.todos().forEach(b -> BlockRenderLayerMap.putBlock(b, ChunkSectionLayer.CUTOUT));
	}
}
