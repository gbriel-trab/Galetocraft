package br.galetocraft.client.itens;

import br.galetocraft.chefe.BauDoChefe;
import br.galetocraft.client.tela.TelaAgrado;
import br.galetocraft.client.tela.TelaBau;
import br.galetocraft.itens.AgradoItem;
import net.minecraft.client.Minecraft;

/** O que os itens fazem no computador de quem joga: as telas de dar e de abrir, a bússola, o paraquedas e a rede. */
public final class ItensCliente {
	private ItensCliente() {}

	public static void registrar() {
		AgradoItem.escolher = mao -> {
			final Minecraft mc = Minecraft.getInstance();
			mc.setScreen(new TelaAgrado(mao, mc.player.getItemInHand(mao)));
		};
		BauDoChefe.abrir = mao -> {
			final Minecraft mc = Minecraft.getInstance();
			mc.setScreen(new TelaBau(mao, mc.player.getItemInHand(mao)));
		};
		BussolaDePluma.registrar();
		ParaquedasAberto.registrar();
		RedeArmada.registrar();
	}
}
