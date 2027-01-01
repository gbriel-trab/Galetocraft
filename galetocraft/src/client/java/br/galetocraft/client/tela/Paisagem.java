package br.galetocraft.client.tela;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.regiao.Regioes.Regiao;

/** O cartãozinho de uma região, com a paisagem dela: no Atlas, no marco do recanto e nas viagens. */
final class Paisagem {
	static final int L = 54, A = 26;
	/** A paisagem de onde ninguém foi ainda: só o vulto, na cor do papel velho. */
	private static final int SEM_VER = 0xFF6A5238;

	private Paisagem() {}

	/** Só a paisagem, tantas vezes maior. */
	static void desenhar(GuiGraphics g, Regiao r, int x, int y, int vezes, boolean conhecida) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("regiao/" + r.id()), x, y, L * vezes, A * vezes, conhecida ? -1 : SEM_VER);
	}

	/** A paisagem grande e viva, emoldurada; de onde ninguém foi, o vulto do cartãozinho. */
	static void grande(GuiGraphics g, Regiao r, int x, int y, boolean conhecida, int mx, int my) {
		if (conhecida)
			Cenario.lugar(g, r.id(), x, y, L * 2, A * 2, y + A * 2 - 5, mx, my);
		else
			desenhar(g, r, x, y, 2, false);
		Cenario.moldura(g, x, y, L * 2, A * 2);
	}

	/** Com a moldura: a da escolhida é dourada, e a de quem está debaixo do mouse acende. */
	static void cartao(GuiGraphics g, Regiao r, int x, int y, boolean conhecida, boolean escolhida, boolean acesa) {
		g.fill(x, y + 2, x + L + 3, y + A + 4, 0x40000000);
		g.fill(x - 1, y - 1, x + L + 1, y + A + 1, escolhida ? 0xFFFFC23D : acesa ? 0xFFC98A1E : conhecida ? 0xFF3A2410 : 0xFF8A6A42);
		desenhar(g, r, x, y, 1, conhecida);
		if (escolhida)
			g.renderOutline(x - 2, y - 2, L + 4, A + 4, 0xFF7A4A12);
		else if (acesa)
			g.fill(x, y, x + L, y + A, ARGB.color(36, 0xFFF4E0));
	}

	/** O alfinete vermelho de "você está aqui". */
	static void alfinete(GuiGraphics g, int x, int y) {
		g.fill(x + 2, y + 5, x + 3, y + 9, 0xFF3A2410);
		g.fill(x, y + 1, x + 5, y + 5, 0xFF7A1712);
		g.fill(x + 1, y, x + 4, y + 6, 0xFF7A1712);
		g.fill(x + 1, y + 1, x + 4, y + 5, 0xFFE0402E);
		g.fill(x + 1, y + 1, x + 2, y + 3, 0xFFFF9A7A);
	}
}
