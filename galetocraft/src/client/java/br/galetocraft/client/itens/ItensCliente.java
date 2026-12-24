package br.galetocraft.client.itens;

import br.galetocraft.client.tela.TelaAgrado;
import br.galetocraft.itens.AgradoItem;
import net.minecraft.client.Minecraft;

/** Agrados: escolher quem do Bando leva o item. */
public final class ItensCliente {
	private ItensCliente() {}

	public static void registrar() {
		AgradoItem.escolher = mao -> {
			final Minecraft mc = Minecraft.getInstance();
			mc.setScreen(new TelaAgrado(mao, mc.player.getItemInHand(mao)));
		};
	}
}
