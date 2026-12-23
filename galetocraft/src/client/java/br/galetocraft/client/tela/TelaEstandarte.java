package br.galetocraft.client.tela;

import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.GuiGraphics;

/** Página do Galetário: {@code estandarte.titulo}. */
public class TelaEstandarte extends TelaDoLivro {
	public TelaEstandarte() {
		super(Textos.t("estandarte.titulo"), Marcadores.Orelha.ESTANDARTE);
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		g.drawString(font, title, lv.pe() + 10, lv.py() + 10, LivroAntigo.TINTA_VERMELHA, false);
	}
}
