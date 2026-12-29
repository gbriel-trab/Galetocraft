package br.galetocraft.client.obra;

import br.galetocraft.client.AoSair;
import br.galetocraft.client.tela.EncaixeNaTela;
import br.galetocraft.client.tela.TelaArea;
import br.galetocraft.client.tela.TelaPrancheta;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.base.Postos;
import br.galetocraft.trabalho.obra.Livro;
import br.galetocraft.trabalho.obra.Medicao;
import br.galetocraft.trabalho.obra.ObraNaTela;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

/** A obra e as áreas de trabalho no jogo de quem olha: o que o servidor conta, a casa fantasma, as estacas, os blocos no ar e as casas em 3D nas telas. */
public final class ObraNoCliente {
	private ObraNoCliente() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(ObraNaTela.Estado.TIPO, (e, ctx) -> TelaPrancheta.chegou(ctx.client(), e));
		ClientPlayNetworking.registerGlobalReceiver(ObraNaTela.Resposta.TIPO, (r, ctx) -> Encaixar.respondeu(r));
		ClientPlayNetworking.registerGlobalReceiver(ObraNaTela.Voo.TIPO, (v, ctx) -> VooDosBlocos.lancar(v));
		ClientPlayNetworking.registerGlobalReceiver(Medicao.Mira.TIPO, (m, ctx) -> Medicao.doServidor(m));
		ClientPlayNetworking.registerGlobalReceiver(Livro.Aprendeu.TIPO, (a, ctx) -> EncaixeNaTela.aprendeu(ctx.client(), a));

		// o cliente guarda quais postos há por perto: é o que o servidor já faz para si
		ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((b, mundo) -> {
			if (b instanceof PostoMemoria p)
				Postos.noCliente(p, true);
		});
		ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((b, mundo) -> {
			if (b instanceof PostoMemoria p)
				Postos.noCliente(p, false);
		});

		Encaixar.registrar();
		Demarcar.registrar();
		ClientTickEvents.END_CLIENT_TICK.register(VooDosBlocos::tique);
		ClientTickEvents.END_CLIENT_TICK.register(ObraNoMundo::tique);
		ClientTickEvents.END_CLIENT_TICK.register(AreaNoMundo::tique);
		WorldRenderEvents.BEFORE_ENTITIES.register(VooDosBlocos::desenhar);
		WorldRenderEvents.END_MAIN.register(ObraNoMundo::desenhar);
		WorldRenderEvents.END_MAIN.register(AreaNoMundo::desenhar);
		WorldRenderEvents.END_MAIN.register(Fantasma::desenhar);
		SpecialGuiElementRegistry.register(c -> new CasaNaTela.Desenho(c.vertexConsumers()));
		SpecialGuiElementRegistry.register(c -> new Miniatura.Desenho(c.vertexConsumers()));
		EncaixeNaTela.registrar();
		TelaArea.registrar();
		AoSair.registrar(() -> {
			Postos.esquecerNoCliente();
			Medicao.doServidor(null);
			VooDosBlocos.esquecer();
			ObraNoMundo.esquecer();
			AreaNoMundo.esquecer();
			Casas.esquecer();
		});
	}

	/** Para as cenas de teste. */
	public static int testeEstacas() {
		return ObraNoMundo.testeEstacas();
	}

	public static int testeAreas() {
		return AreaNoMundo.testeMarcas();
	}

	public static int testeSeguir() {
		return ObraNoMundo.testeSeguir();
	}

	public static int testeNoAr() {
		return VooDosBlocos.noAr();
	}

	/** Quanto custa montar esta casa e desenhar a casa fantasma dela, em milésimos de segundo. */
	public static String testeCusto(String planta, String variante) {
		return Malha.testeCusto(planta, variante);
	}
}
