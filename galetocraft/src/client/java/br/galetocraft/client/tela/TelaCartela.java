package br.galetocraft.client.tela;

import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.GuiGraphics;

/** Página do Galetário: {@code cartela.titulo}. */
public class TelaCartela extends TelaDoLivro {
	public TelaCartela() {
		super(Textos.t("cartela.titulo"), Marcadores.Orelha.CARTELA);
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		g.drawString(font, title, lv.pe() + 10, lv.py() + 10, LivroAntigo.TINTA_VERMELHA, false);
	}
}
