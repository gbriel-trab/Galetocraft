package br.galetocraft.client.comercio;

import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.comercio.Loja;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** A loja e o Papo na tela. */
public final class ComercioCliente {
	private ComercioCliente() {}

	public static void registrar() {
		Vitrine.registrar();
		ClientPlayNetworking.registerGlobalReceiver(Loja.TIPO, (loja, ctx) -> TelaLoja.receber(loja));
	}
}
