package br.galetocraft.client.desafio;

import br.galetocraft.client.AoSair;
import br.galetocraft.client.tela.TelaCopa;
import br.galetocraft.client.tela.TelaEscada;
import br.galetocraft.client.tela.TelaEspantalho;
import br.galetocraft.desafio.CopaMemoria;
import br.galetocraft.desafio.Escada;
import br.galetocraft.desafio.Espantalhos;
import br.galetocraft.desafio.TacaMemoria;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** O lado do cliente da escada, do espantalho e da Copa: a fita, as placas e as telas que o servidor manda abrir. */
public final class Desafios {
	private Desafios() {}

	public static void registrar() {
		BlockEntityRenderers.register(Escada.MEMORIA, EscadaRenderer::new);
		BlockEntityRenderers.register(Espantalhos.MEMORIA, EspantalhoRenderer::new);
		BlockEntityRenderers.register(CopaMemoria.TIPO, CopaRenderer::new);
		BlockEntityRenderers.register(TacaMemoria.TIPO, TacaRenderer::new);
		TelaCopa.registrar();
		ClientPlayNetworking.registerGlobalReceiver(Escada.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaEscada(pacote));
		});
		ClientPlayNetworking.registerGlobalReceiver(Espantalhos.Abrir.TIPO, (pacote, ctx) -> {
			if (ctx.client().screen instanceof TelaEspantalho t && t.onde().equals(pacote.onde()))
				t.atualizar(pacote);
			else if (ctx.client().screen == null && !pacote.guardou())
				ctx.client().setScreen(new TelaEspantalho(pacote));
		});
		AoSair.registrar(() -> TelaEscada.esquecer());
	}
}
