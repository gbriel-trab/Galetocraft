package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * O livro antigo do Galetário (pedido do dono, 21/11): capa de couro com cantoneiras douradas e título gravado,
 * duas páginas de pergaminho com lombada, fitas marcadoras, ornamentos e números de página a tinta. Usado pelo
 * Galetário e pela ficha do galeto, para as duas telas serem o mesmo livro. Texto sempre em tamanho inteiro.
 */
final class LivroAntigo {
	// tinta e papel
	static final int PERGAMINHO = 0xFFF0DFB6, TINTA = 0xFF24140A, TINTA_SUAVE = 0xFF4E321C, TINTA_VERMELHA = 0xFF8A1414,
			TINTA_VERDE = 0xFF22601A, TINTA_AZUL = 0xFF1E4A8A, TINTA_ROSA = 0xFF9A2A6A, SEPIA = 0xFF8A6A44, SEPIA_CLARA = 0xFFB89C70;
	static final int FITA_VERMELHA = 0xFF9E2A22, FITA_VERDE = 0xFF2F6B3A, FITA_DOURADA = 0xFFA8741A;

	/** Geometria do livro aberto: caixa toda, páginas esquerda (pe..meio) e direita (meio..pd), topo e altura das páginas. */
	record Paginas(int x, int y, int w, int h, int pe, int meio, int pd, int py, int ph) {}

	private LivroAntigo() {}

	static Identifier sprite(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "galetario/" + nome);
	}

	/** Desenha o livro aberto centrado na tela e devolve onde ficam as páginas. */
	static Paginas desenhar(GuiGraphics g, Font font, int largura, int altura, String titulo) {
		final int w = Math.min(largura - 16, 380), h = Math.min(altura - 12, 240);
		final int x = (largura - w) / 2, y = (altura - h) / 2;

		// sombra e capa de couro
		g.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x80000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_capa"), x, y, w, h);

		// título gravado na capa (relevo: sombra escura em cima e ouro)
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/galo"), x + 10, y + 5, 14, 14);
		g.drawString(font, titulo, x + 28, y + 10, 0xFF2A140A, false);
		g.drawString(font, titulo, x + 28, y + 9, 0xFFE8B850, false);

		// páginas de pergaminho e lombada
		final int py = y + 24, ph = h - 31, meio = x + w / 2;
		final int pe = x + 7, pd = x + w - 7;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_pagina"), pe, py, meio - pe, ph);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_pagina"), meio, py, pd - meio, ph);
		lombada(g, meio, py, ph);
		return new Paginas(x, y, w, h, pe, meio, pd, py, ph);
	}

	/** Sombra da dobra no meio do livro, mais escura no centro. */
	private static void lombada(GuiGraphics g, int meio, int y, int h) {
		final int[] sombra = { 0x10000000, 0x1C000000, 0x2A000000, 0x3C000000, 0x55000000 };
		for (int i = 0; i < sombra.length; i++) {
			g.fill(meio - sombra.length + i, y + 2, meio - sombra.length + i + 1, y + h - 2, sombra[i]);
			g.fill(meio + sombra.length - 1 - i, y + 2, meio + sombra.length - i, y + h - 2, sombra[i]);
		}
		g.fill(meio, y, meio + 1, y + h, 0xFF8A6A40);
	}

	/** Fita marcadora: tecido colorido com a ponta em "V". */
	static void fita(GuiGraphics g, Font font, int x, int y, int w, int comp, int cor, String txt, boolean ativa) {
		final int escura = misturar(cor, 0xFF000000, 0.35);
		// fita de chita (07/12): o tecido florido da festa junina
		Terreiro.chita(g, x, y, w, comp, cor);
		g.fill(x, y, x + 1, y + comp, escura);
		g.fill(x + w - 1, y, x + w, y + comp, escura);
		for (int k = 0; k < 4; k++) {
			g.fill(x, y + comp + k, x + w / 2 - k - 1, y + comp + k + 1, cor);
			g.fill(x + w / 2 + k + 1, y + comp + k, x + w, y + comp + k + 1, cor);
		}
		g.drawString(font, txt, x + 6, y + comp - 10, ativa ? 0xFFFFF0C8 : 0xFFE6CFA8, true);
	}

	/**
	 * Filete de enfeite da página: um varalzinho de bandeirinhas impresso a tinta (07/12, no lugar do ─── ◆ ───), a
	 * marca da festa de terreiro em todos os livros.
	 */
	static void ornamento(GuiGraphics g, int x, int y, int w) {
		final int[] cores = { TINTA_VERMELHA, TINTA_VERDE, 0xFFA8741A, SEPIA };
		final int x1 = x + 4, x2 = x + w - 4, larg = x2 - x1;
		if (larg < 10)
			return;
		int k = 0;
		for (int px = x1; px < x2; px++) {
			final double t = (px - x1) / (double) larg;
			final int cy = y - 2 + (int) Math.round(2 * 4 * t * (1 - t));
			g.fill(px, cy, px + 1, cy + 1, SEPIA);
			if ((px - x1) % 9 == 4 && px + 4 < x2) {
				final int cor = cores[k++ % cores.length];
				g.fill(px - 2, cy + 1, px + 3, cy + 2, cor);
				g.fill(px - 1, cy + 2, px + 2, cy + 3, cor);
				g.fill(px, cy + 3, px + 1, cy + 4, cor);
			}
		}
	}

	/** "— n —" no pé da página. */
	static void numeroPagina(GuiGraphics g, Font font, int cx, int y, String n) {
		final String s = "— " + n + " —";
		g.drawString(font, s, cx - font.width(s) / 2, y, SEPIA, false);
	}

	/** Moldura de prancha: fundo levemente mais escuro e filete duplo a tinta. */
	static void prancha(GuiGraphics g, int x, int y, int w, int h, int cor) {
		g.fill(x, y, x + w, y + h, 0x20A0783C);
		g.renderOutline(x, y, w, h, cor);
		g.renderOutline(x + 2, y + 2, w - 4, h - 4, misturar(PERGAMINHO, cor, 0.45));
	}

	/** Sprite em pixel art do elemento (null para Neutro e Nexo, que não têm ícone). */
	static String spriteElemento(br.galetocraft.dados.Elemento e) {
		if (e == null)
			return null;
		return switch (e) {
			case FOGO -> "fogo";
			case AGUA -> "agua";
			case PLANTA -> "planta";
			case TERRA -> "terra";
			case AR -> "ar";
			case ELETRICO -> "eletrico";
			default -> null;
		};
	}

	/** Cor do elemento escurecida como tinta, para ler bem no pergaminho (Neutro = tinta suave). */
	static int tinta(br.galetocraft.dados.Elemento e) {
		if (e == null || e == br.galetocraft.dados.Elemento.NEUTRO)
			return TINTA_SUAVE;
		// cores claras (Ar, Elétrico) escurecem mais, para manter o contraste com o papel
		final int c = e.cor;
		final double lum = (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) / 255.0;
		return misturar(0xFF000000 | c, TINTA, Math.min(0.7, 0.3 + Math.max(0, lum - 0.5) * 1.1));
	}

	/** Corta o texto com "…" para caber em {@code largura}. */
	static String caber(Font font, String s, int largura) {
		if (font.width(s) <= largura)
			return s;
		while (s.length() > 1 && font.width(s + "…") > largura)
			s = s.substring(0, s.length() - 1);
		return s.trim() + "…";
	}

	/** Mistura duas cores opacas (t = 0 → a, 1 → b). */
	static int misturar(int a, int b, double t) {
		final int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		final int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		final int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | gg << 8 | bb;
	}
}
