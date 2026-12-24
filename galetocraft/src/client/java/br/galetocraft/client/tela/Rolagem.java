package br.galetocraft.client.tela;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;

/**
 * A lista que não cabe na tela: a roda do mouse, Page Up e Page Down, as setinhas ▲ ▼ que se clicam e a espiga de milho que
 * se puxa. Cada {@link TelaBase} tem uma e lhe entrega o mouse e o teclado; a tela diz o tamanho da lista a cada desenho.
 */
final class Rolagem {
	/** Para duas listas na mesma tela, o que separa as setinhas de uma das da outra. */
	private final String nome;
	private int linha, total, cabe, passo = 1;

	Rolagem() {
		this("");
	}

	Rolagem(String nome) {
		this.nome = nome;
	}

	/** Quantas linhas a lista tem e quantas aparecem de uma vez. Devolve a primeira à vista. */
	int medir(int total, int cabe) {
		this.total = total;
		this.cabe = Math.max(1, cabe);
		ir(linha);
		return linha;
	}

	/** Quantas linhas cada volta da roda anda (de fábrica, uma). */
	void passo(int linhas) {
		passo = linhas;
	}

	/** A primeira linha da última página: 0 = a lista cabe inteira. */
	int ate() {
		return Math.max(0, total - cabe);
	}

	void ir(int linha) {
		this.linha = Math.clamp(linha, 0, ate());
	}

	/** Anda estas linhas; false = já estava na ponta. */
	boolean anda(int linhas) {
		final int antes = linha;
		ir(linha + linhas);
		return linha != antes;
	}

	/** Antes de saber o tamanho da lista nova. */
	void topo() {
		linha = 0;
	}

	boolean roda(double volta) {
		if (ate() == 0)
			return false;
		ir(linha - (int) Math.signum(volta) * passo);
		return true;
	}

	boolean tecla(KeyEvent e) {
		if (ate() == 0 || e.key() != InputConstants.KEY_PAGEUP && e.key() != InputConstants.KEY_PAGEDOWN)
			return false;
		ir(linha + (e.key() == InputConstants.KEY_PAGEDOWN ? cabe : -cabe));
		return true;
	}

	/** As setinhas a tinta, uma em cima e outra embaixo, cada uma só quando há mais para aquele lado. */
	void setas(GuiGraphics g, Font font, Areas toque, int x, int cima, int baixo, int mx, int my) {
		seta(g, font, toque, true, x, cima, mx, my, LivroAntigo.SEPIA, LivroAntigo.TINTA_VERMELHA, false);
		seta(g, font, toque, false, x, baixo, mx, my, LivroAntigo.SEPIA, LivroAntigo.TINTA_VERMELHA, false);
	}

	/** As duas lado a lado sobre a madeira, a de descer com a beira direita em {@code ate}. */
	void setasNaMadeira(GuiGraphics g, Font font, Areas toque, int ate, int y, int mx, int my) {
		seta(g, font, toque, true, ate - 22, y, mx, my, Terreiro.SUAVE, Terreiro.DOURADO, true);
		seta(g, font, toque, false, ate - 8, y, mx, my, Terreiro.SUAVE, Terreiro.DOURADO, true);
	}

	private void seta(GuiGraphics g, Font font, Areas toque, boolean sobe, int x, int y, int mx, int my, int cor, int corAcesa, boolean sombra) {
		if (sobe ? linha == 0 : linha == ate())
			return;
		final String s = sobe ? "▲" : "▼";
		final boolean acesa = toque.por((sobe ? "sobe" : "desce") + nome, x - 3, y - 2, font.width(s) + 6, 12, mx, my, () -> ir(linha + (sobe ? -passo : passo)));
		g.drawString(font, s, x, y, acesa ? corAcesa : cor, sombra);
	}

	/** A espiga no trilho, de 8 pontos de largura: mais curta quanto maior a lista. */
	void espiga(GuiGraphics g, Areas toque, int x, int y, int h) {
		g.fill(x, y, x + 8, y + h, 0x70140A04);
		g.renderOutline(x, y, 8, h, 0x60000000);
		if (ate() == 0)
			return;
		final int a = Math.max(Math.min(26, h / 2), h * cabe / total);
		Galinheiro.sprite(g, "milho", x, y + (h - a) * linha / ate(), 8, a);
		toque.puxavel("milho" + nome, x - 2, y, 12, h, (mx, my) -> ir((int) Math.round((my - y - a / 2.0) / (h - a) * ate())));
	}
}
