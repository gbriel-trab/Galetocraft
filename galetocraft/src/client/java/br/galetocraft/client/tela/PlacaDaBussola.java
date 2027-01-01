package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.client.itens.BussolaDePluma;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Com a Bússola de Pluma na mão: quem ela achou (a sombra dele, se ainda é um segredo) e a quantos blocos ele está. */
public final class PlacaDaBussola {
	private static final int ALTO = 24, ACIMA = 100;

	private PlacaDaBussola() {}

	public static void registrar() {
		HudElementRegistry.addLast(GaletocraftMod.id("bussola"), PlacaDaBussola::desenhar);
	}

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null || mc.options.hideGui || PularFesta.agora() || !BussolaDePluma.naMao(mc.player))
			return; // no fim da Rinha este lugar é do botão Pular
		final GaloEntity ele = BussolaDePluma.alvo();
		final boolean viu = ele != null && Descobertas.de(mc.player).conhecimento(ele.especie()) != Conhecimento.DESCONHECIDA;
		final String nome = ele == null ? Textos.s("bussola.ninguem") : viu ? ele.dadosEspecie().nome() : Textos.s("bussola.quem"), longe = ele == null ? "" : Textos.s("bussola.blocos", Math.round(ele.distanceTo(mc.player)));
		final int w = 28 + Math.max(mc.font.width(nome), mc.font.width(longe)) + 8, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - ACIMA;
		Terreiro.placa(g, x, y, w, ALTO, false, true);
		if (ele != null)
			TelaBase.figura(g, ele.especie(), x + 4, y + 2, 20, viu ? 0xFFFFFFFF : 0xFF1A0E07);
		g.drawString(mc.font, nome, x + (ele == null ? (w - mc.font.width(nome)) / 2 : 28), y + (longe.isEmpty() ? 8 : 3), Terreiro.TEXTO, true);
		g.drawString(mc.font, longe, x + 28, y + 13, Terreiro.DOURADO, true);
	}
}
