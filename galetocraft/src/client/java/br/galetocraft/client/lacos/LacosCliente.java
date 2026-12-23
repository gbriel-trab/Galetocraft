package br.galetocraft.client.lacos;

import br.galetocraft.client.tela.MeusRedutos;
import br.galetocraft.lacos.Redutos;
import br.galetocraft.lacos.Troca;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** O que os laços ouvem do servidor: os redutos do jogador e a troca. Saiu do mundo, esquece tudo. */
public final class LacosCliente {
	private LacosCliente() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Redutos.Meus.TIPO, (p, ctx) -> MeusRedutos.receber(p));
		ClientPlayNetworking.registerGlobalReceiver(Troca.Estado.TIPO, (p, ctx) -> TrocaNoAr.receber(p));
		ClientTickEvents.END_CLIENT_TICK.register(MeusRedutos::tick);
		ClientTickEvents.END_CLIENT_TICK.register(TrocaNoAr::tick);
		TrocaNoAr.registrar();
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> {
			MeusRedutos.esquecer();
			TrocaNoAr.esquecer();
		});
	}
}
