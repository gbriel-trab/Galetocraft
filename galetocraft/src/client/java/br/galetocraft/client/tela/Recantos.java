package br.galetocraft.client.tela;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.MutableComponent;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.regiao.Regioes.Pedido;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;

/** O que várias telas dizem dos recantos: o desenho do dom, a frase dele e a de cada pedido. */
final class Recantos {
	private Recantos() {}

	/** O desenho do que a região dá à base: o do trabalho, se é um trabalho. */
	static void dom(GuiGraphics g, Regiao r, int x, int y, int lado) {
		dom(g, r, x, y, lado, -1);
	}

	static void dom(GuiGraphics g, Regiao r, int x, int y, int lado, int cor) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("trabalho/" + (Talento.de(r.dom()) != null ? r.dom() : "dom_" + r.dom())), x, y, lado, lado, cor);
	}

	static MutableComponent fraseDoDom(Regiao r) {
		final Talento t = Talento.de(r.dom());
		return t != null ? Textos.t("recanto.dom.trabalho", t.nome()) : Textos.t("recanto.dom." + r.dom());
	}

	/** "16 de folhas de pinheiro ou podzol" */
	static MutableComponent pedido(Regiao r, Pedido p) {
		return Textos.t("recanto.pedido", p.quantos(), Textos.t("recanto.pedido." + r.id() + "." + p.nome()));
	}
}
