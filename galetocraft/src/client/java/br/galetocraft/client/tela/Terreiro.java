package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Peças do terreiro (identidade da Rinha, 21/11): tábuas de madeira com pregos, placas de madeira para os botões e
 * flâmulas de pano. Usadas pela Rinha, pelo Bando e pela escolha do inicial. Texto sempre em tamanho inteiro.
 */
final class Terreiro {
	static final Identifier TABUA = id("tabua"), TABUA_VERMELHA = id("tabua_vermelha"), PLACA = id("placa"),
			PLACA_SOBRE = id("placa_sobre"), PLACA_OFF = id("placa_off");
	/** Letra clara sobre madeira, letra ao passar o mouse, letra apagada e o dourado de destaque. */
	static final int TEXTO = 0xFFFFF0D8, TEXTO_SOBRE = 0xFFFFF4C0, SUAVE = 0xFFE0C8A0, APAGADO = 0xFF8A7058, DOURADO = 0xFFFFC23D;
	static final int PANO_VERDE = 0xFF2F6B3A, PANO_VERMELHO = 0xFF9E2A22, PANO_DOURADO = 0xFF9A6A14;

	private Terreiro() {}

	private static Identifier id(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + nome);
	}

	static Identifier sprite(String nome) {
		return id(nome);
	}

	/** Tábua de madeira com pregos nos cantos (vermelha = pintada, do adversário). */
	static void tabua(GuiGraphics g, int x, int y, int w, int h, boolean vermelha) {
		g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x70000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, vermelha ? TABUA_VERMELHA : TABUA, x, y, w, h);
	}

	/** Placa de madeira (botão): normal, acesa (mouse em cima / escolhida) ou apagada. */
	static void placa(GuiGraphics g, int x, int y, int w, int h, boolean acesa, boolean ativa) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, !ativa ? PLACA_OFF : acesa ? PLACA_SOBRE : PLACA, x, y, w, h);
	}

	/** Botão de placa com o texto centrado. */
	static void botao(GuiGraphics g, Font font, int x, int y, int w, int h, String txt, boolean sobre, boolean ativo) {
		placa(g, x, y, w, h, sobre, ativo);
		g.drawCenteredString(font, txt, x + w / 2, y + (h - 8) / 2, !ativo ? APAGADO : sobre ? TEXTO_SOBRE : TEXTO);
	}

	/** Flâmula de pano com o texto em letra inteira. */
	static void flamula(GuiGraphics g, Font font, int x, int y, int w, int h, int cor, String txt) {
		final int escura = LivroAntigo.misturar(cor, 0xFF000000, 0.4);
		g.fill(x, y, x + w, y + h, cor);
		g.fill(x, y, x + w, y + 1, LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.fill(x, y, x + 1, y + h, escura);
		g.fill(x + w - 1, y, x + w, y + h, escura);
		g.drawString(font, txt, x + 5, y + (h - 8) / 2, 0xFFFFF0D8, true);
	}

	/** Faixa de pano larga para o título de uma tela, com as pontas recortadas em "V". */
	static void faixaTitulo(GuiGraphics g, Font font, int cx, int y, String txt, int cor) {
		final int w = font.width(txt) + 24, h = 16, x = cx - w / 2;
		final int escura = LivroAntigo.misturar(cor, 0xFF000000, 0.4);
		// pontas atrás, um pouco abaixo, com o recorte em "V" na ponta de fora
		for (int k = 0; k < h; k++) {
			final int v = (h / 2 - Math.abs(k - h / 2)) / 2;
			g.fill(x - 12 + v, y + 3 + k, x + 4, y + 4 + k, escura);
			g.fill(x + w - 4, y + 3 + k, x + w + 12 - v, y + 4 + k, escura);
		}
		g.fill(x, y, x + w, y + h, cor);
		g.fill(x, y, x + w, y + 1, LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.drawString(font, txt, cx - font.width(txt) / 2, y + 4, 0xFFFFF0D8, true);
	}
}
