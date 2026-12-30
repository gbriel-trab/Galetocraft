package br.galetocraft.client.tela;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/** As três páginas de um galeto, com as mesmas fitas no mesmo canto: de uma se vai direto às outras, e o Voltar sai das três de uma vez. */
enum PaginaDoGaleto {
	FICHA("ficha", "acao.ficha", LivroAntigo.FITA_VERMELHA),
	GOLPES("golpes", "tela.golpes", LivroAntigo.FITA_VERDE),
	/** Só para quem saiu de um ovo. */
	LINHAGEM("linhagem", "linhagem.fita", 0xFF2E5C8A);

	private final String nome, texto;
	private final int cor;

	PaginaDoGaleto(String nome, String texto, int cor) {
		this.nome = nome;
		this.texto = texto;
		this.cor = cor;
	}

	private Screen abrir(@Nullable Screen pai, Guardado ele) {
		return switch (this) {
			case FICHA -> new TelaGaleto(pai, ele);
			case GOLPES -> new TelaGolpes(pai, ele);
			case LINHAGEM -> new TelaLinhagem(pai, ele);
		};
	}

	/** As fitas, da direita para a esquerda a partir de {@code ate}. Devolve onde a seguinte pode acabar. */
	int fitas(GuiGraphics g, Font font, Areas toque, @Nullable Screen pai, Guardado ele, int ate, int y, int mx, int my) {
		int x = ate;
		for (PaginaDoGaleto p : new PaginaDoGaleto[] { LINHAGEM, GOLPES, FICHA })
			if (p != LINHAGEM || ele.linhagem().doNinho())
				x = LivroAntigo.fita(g, font, toque, p.nome, x, y, 12, p.cor, Textos.s(p.texto), p == this, mx, my, () -> {
					if (p != this)
						Minecraft.getInstance().setScreen(p.abrir(pai, ele));
				}) - 4;
		return x;
	}
}
