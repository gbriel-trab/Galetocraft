package br.galetocraft.client.tela;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import br.galetocraft.texto.Textos;
import org.jspecify.annotations.Nullable;

/**
 * Um par de páginas do Galetário que é uma tela à parte, aberta por uma orelha ou pela fita das metas: o mesmo livro, com as fitas de cima
 * (que voltam para as abas do {@link TelaGaletario}) e as orelhas da beira. Quem herda só desenha o que vai no papel.
 */
abstract class TelaDoLivro extends TelaBase {
	private final Marcadores.@Nullable Orelha orelha;

	/** @param orelha a da beira direita que abre esta página; null = é a do álbum, na esquerda, ou uma das metas */
	TelaDoLivro(Component titulo, Marcadores.@Nullable Orelha orelha) {
		super(titulo);
		this.orelha = orelha;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("especie.livro"));
		paginas(g, lv, mx, my, tick);
		Marcadores.desenhar(g, font, toque, lv, this, -1, orelha, TelaGaletario::abrirNaAba, mx, my);
		super.render(g, mouseX, mouseY, tick); // botões e caixas de texto, por cima do papel
		toque.contorno(g);
	}

	/** O que vai nas duas páginas: a da esquerda vai de {@code lv.pe()} a {@code lv.meio()}; a da direita, daí a {@code lv.pd()}. */
	protected abstract void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick);
}
