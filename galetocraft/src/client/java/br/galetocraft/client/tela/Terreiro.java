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
	static final int PANO_VERDE = 0xFF2F6B3A, PANO_VERMELHO = 0xFF9E2A22, PANO_DOURADO = 0xFF9A6A14, PANO_MARROM = 0xFF5A3A22;
	/** Dica do mouse de madeira escura com filete dourado (no lugar da roxa do jogo): sprites tooltip/terreiro_*. */
	static final Identifier DICA = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "terreiro");
	/** Bandeirinhas do varal: as cores da festa, sem azul (paleta Terreiro). */
	private static final int[] BANDEIRINHAS = { 0xFFD8402C, 0xFFF2C230, 0xFF3F9A48, 0xFFF08A24, 0xFFE070A8, 0xFF9A5AC8 };

	private Terreiro() {}

	/**
	 * Pano de chita, o tecido florido da festa junina (07/12, visual mais original): a cor do pano com florzinhas de
	 * miolo amarelo e folhinhas. O desenho fica preso à tela, como um tecido de verdade cortado em pedaços, e é
	 * discreto para as letras por cima continuarem nítidas.
	 */
	static void chita(GuiGraphics g, int x, int y, int w, int h, int base) {
		g.fill(x, y, x + w, y + h, base);
		if (w < 6 || h < 6)
			return;
		final int vermelhoBase = (base >> 16) & 255, verdeBase = (base >> 8) & 255;
		// a flor contrasta com o pano: creme no vermelho e no marrom, rosa no verde, vermelha no dourado
		final int petala = verdeBase > vermelhoBase ? 0xFFF0A0B0 : vermelhoBase > 150 && verdeBase > 90 ? 0xFFD8402C : 0xFFF5E2B8;
		final int flor = LivroAntigo.misturar(base, petala, 0.5), miolo = LivroAntigo.misturar(base, 0xFFF2C230, 0.7);
		final int folha = LivroAntigo.misturar(base, 0xFF4FA048, 0.45);
		g.enableScissor(x, y, x + w, y + h);
		// florzinha redonda 3 × 3 (pétalas em cruz, cantos mais suaves, miolo amarelo) e duas folhinhas
		final int canto = LivroAntigo.misturar(base, petala, 0.28);
		final int passo = 11;
		for (int gy = Math.floorDiv(y, passo) * passo - passo; gy < y + h; gy += passo) {
			final int desloca = (Math.floorDiv(gy, passo) & 1) * 5;
			for (int gx = Math.floorDiv(x, passo) * passo - passo + desloca; gx < x + w; gx += passo) {
				g.fill(gx, gy, gx + 3, gy + 3, canto);
				g.fill(gx + 1, gy - 1, gx + 2, gy + 4, flor);
				g.fill(gx - 1, gy + 1, gx + 4, gy + 2, flor);
				g.fill(gx + 1, gy + 1, gx + 2, gy + 2, miolo);
				g.fill(gx + 5, gy + 5, gx + 6, gy + 6, folha);
				g.fill(gx + 6, gy + 6, gx + 8, gy + 7, folha);
			}
		}
		g.disableScissor();
	}

	/**
	 * Varal de bandeirinhas de festa junina entre {@code x1} e {@code x2}: o cordão cai um pouco no meio e as
	 * bandeirinhas (triângulos de 7 × 6 px) penduram nele, uma de cada cor.
	 */
	static void varal(GuiGraphics g, int x1, int x2, int y, int queda) {
		final int w = x2 - x1;
		if (w < 12)
			return;
		int k = 0;
		for (int x = x1; x < x2; x++) {
			final double t = (x - x1) / (double) w;
			final int cy = y + (int) Math.round(queda * 4 * t * (1 - t));
			g.fill(x, cy, x + 1, cy + 1, 0xFF3A2416);
			if ((x - x1) % 10 == 3 && x + 7 < x2) {
				final int cor = BANDEIRINHAS[k++ % BANDEIRINHAS.length];
				final int escura = LivroAntigo.misturar(cor, 0xFF000000, 0.3), clara = LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.3);
				// triângulo de 7 × 6 com a ponta para baixo
				final int[] meia = { 3, 3, 2, 2, 1, 0 };
				for (int r = 0; r < meia.length; r++)
					g.fill(x + 3 - meia[r], cy + 1 + r, x + 4 + meia[r], cy + 2 + r, r == 0 ? clara : r == meia.length - 1 ? escura : cor);
			}
		}
	}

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
		chita(g, x, y, w, h, cor);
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
		chita(g, x, y, w, h, cor);
		g.fill(x, y, x + w, y + 1, LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.drawString(font, txt, cx - font.width(txt) / 2, y + 4, 0xFFFFF0D8, true);
	}
}
