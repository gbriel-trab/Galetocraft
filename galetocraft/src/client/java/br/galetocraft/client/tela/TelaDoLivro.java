package br.galetocraft.client.tela;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import br.galetocraft.texto.Textos;

/**
 * Um par de páginas do Galetário que é uma tela à parte, aberta por uma orelha do livro: o mesmo livro, com as fitas de cima
 * (que voltam para as abas do {@link TelaGaletario}) e as orelhas da beira. Quem herda só desenha o que vai no papel.
 */
abstract class TelaDoLivro extends TelaBase {
	private final Marcadores.Orelha orelha;
	private final Marcadores marcadores = new Marcadores();

	TelaDoLivro(Component titulo, Marcadores.Orelha orelha) {
		super(titulo);
		this.orelha = orelha;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, Textos.s("especie.livro"));
		paginas(g, lv, mx, my, tick);
		marcadores.desenhar(g, font, lv, this, -1, orelha, TelaGaletario::abrirNaAba, mx, my);
		super.render(g, mouseX, mouseY, tick); // botões e caixas de texto, por cima do papel
		toque.contorno(g);
	}

	/** O que vai nas duas páginas: a da esquerda vai de {@code lv.pe()} a {@code lv.meio()}; a da direita, daí a {@code lv.pd()}. */
	protected abstract void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick);

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		return marcadores.clicar(evento.x(), evento.y()) || super.mouseClicked(evento, duplo);
	}
}
