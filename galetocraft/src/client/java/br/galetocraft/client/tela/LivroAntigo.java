package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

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
		titulo(g, font, x, y, titulo, x + w);

		// páginas de pergaminho e lombada
		final int py = y + 24, ph = h - 31, meio = x + w / 2;
		final int pe = x + 7, pd = x + w - 7;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_pagina"), pe, py, meio - pe, ph);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("livro_pagina"), meio, py, pd - meio, ph);
		lombada(g, meio, py, ph);
		return new Paginas(x, y, w, h, pe, meio, pd, py, ph);
	}

	/** O título gravado na capa do livro que começa em (x, y); não aparece se não couber antes de {@code ate} (onde começam as fitas). */
	static void titulo(GuiGraphics g, Font font, int x, int y, String titulo, int ate) {
		if (x + 28 + font.width(titulo) > ate)
			return;
		g.drawString(font, titulo, x + 28, y + 10, 0xFF2A140A, false);
		g.drawString(font, titulo, x + 28, y + 9, 0xFFE8B850, false);
	}

	/** A altura das fitas do topo, a mesma em toda página de livro. */
	static int alturaDasFitas(int altura) {
		return (altura - Math.min(altura - 12, 240)) / 2 + 2;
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
		// fita de plumagem (07/12): penas sobrepostas, a marca visual do mod
		Terreiro.plumagem(g, x, y, w, comp, cor);
		g.fill(x, y, x + 1, y + comp, escura);
		g.fill(x + w - 1, y, x + w, y + comp, escura);
		for (int k = 0; k < 4; k++) {
			g.fill(x, y + comp + k, x + w / 2 - k - 1, y + comp + k + 1, cor);
			g.fill(x + w / 2 + k + 1, y + comp + k, x + w, y + comp + k + 1, cor);
		}
		g.drawString(font, txt, x + (w - font.width(txt)) / 2, y + comp - 10, ativa ? 0xFFFFF0C8 : 0xFFE6CFA8, true);
	}

	/**
	 * Uma fita de tocar, com a beira direita em {@code ate}: desce um pouco quando acende e mais quando é a da página aberta.
	 * Devolve onde ela começa.
	 *
	 * @param folga quanto a fita é mais larga que o texto
	 */
	static int fita(GuiGraphics g, Font font, Areas toque, String nome, int ate, int y, int folga, int cor, String txt, boolean ativa, int mx, int my,
			Runnable acao) {
		final int w = font.width(txt) + folga, x = ate - w;
		final boolean acesa = toque.por(nome, x, y, w, 20, mx, my, acao);
		toque.folha();
		fita(g, font, x, y, w, ativa ? 17 : acesa ? 15 : 13, cor, txt, ativa || acesa);
		return x;
	}

	/** Filete de enfeite da página: dois traços de tinta e uma pena de escrever deitada no meio (07/12). */
	static void ornamento(GuiGraphics g, int x, int y, int w) {
		final int c = x + w / 2;
		g.fill(x + 4, y, c - 10, y + 1, SEPIA);
		g.fill(c + 10, y, x + w - 4, y + 1, SEPIA);
		Terreiro.pena(g, c - 8, y, 16, 1, 1, SEPIA_CLARA, SEPIA);
	}

	/** "— n —" no pé da página. */
	static void numeroPagina(GuiGraphics g, Font font, int cx, int y, String n) {
		final String s = "— " + n + " —";
		g.drawString(font, s, cx - font.width(s) / 2, y, SEPIA, false);
	}

	/** Um cantinho de papel com o triângulo: vira a folha para trás (-1) ou para a frente (1). */
	static void seta(GuiGraphics g, Areas toque, String nome, int x, int y, int lado, int para, int mx, int my, Runnable acao) {
		final boolean sobre = toque.por(nome, x, y, lado, lado, mx, my, acao);
		toque.folha();
		Terreiro.placa(g, x, y, lado, lado, sobre, true);
		final int m = lado / 2;
		for (int i = 0; i < 4; i++) // um triângulo, sem depender da letra
			g.fill(para < 0 ? x + m - 2 + i : x + m + 1 - i, y + m - i - 1, para < 0 ? x + m - 1 + i : x + m + 2 - i, y + m + i, Terreiro.TEXTO);
	}

	/** Moldura de prancha: fundo levemente mais escuro e filete duplo a tinta. */
	static void prancha(GuiGraphics g, int x, int y, int w, int h, int cor) {
		g.fill(x, y, x + w, y + h, 0x20A0783C);
		g.renderOutline(x, y, w, h, cor);
		g.renderOutline(x + 2, y + 2, w - 4, h - 4, misturar(PERGAMINHO, cor, 0.45));
	}

	/** O símbolo do elemento; o galo do terreiro para quem não tem nenhum. */
	static String simbolo(br.galetocraft.dados.@Nullable Elemento e) {
		final String s = spriteElemento(e);
		return s == null ? "terreiro" : s;
	}

	/** Sprite em pixel art do elemento (null para Neutro, que não tem ícone). */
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
			case GELO -> "gelo";
			case ESCURIDAO -> "escuridao";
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

	/** O texto em até {@code max} linhas. O que não coube vira "…" no fim da última. */
	static List<String> linhas(Font font, FormattedText texto, int largura, int max) {
		final List<String> l = new ArrayList<>(font.getSplitter().splitLines(texto, largura, Style.EMPTY).stream().map(FormattedText::getString).toList());
		if (l.size() <= max)
			return l;
		l.subList(max, l.size()).clear();
		l.set(max - 1, caber(font, l.get(max - 1).replaceFirst("[ .,;:]+$", "") + "…", largura));
		return l;
	}

	/** O texto em duas linhas, cortando entre palavras ou depois de um hífen; null se não couber inteiro. */
	static List<String> emDuas(Font font, String s, int primeira, int segunda) {
		int corte = -1;
		for (int i = 1; i < s.length(); i++)
			if ((s.charAt(i) == ' ' || s.charAt(i - 1) == '-') && font.width(s.substring(0, i)) <= primeira)
				corte = i;
		if (corte < 0)
			return null;
		final String resto = s.substring(corte).trim();
		return font.width(resto) <= segunda ? List.of(s.substring(0, corte), resto) : null;
	}

	/** Mistura duas cores opacas (t = 0 → a, 1 → b). */
	static int misturar(int a, int b, double t) {
		final int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		final int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		final int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | r << 16 | gg << 8 | bb;
	}
}
