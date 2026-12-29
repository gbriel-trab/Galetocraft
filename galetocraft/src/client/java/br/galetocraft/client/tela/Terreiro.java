package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Peças do terreiro (identidade da Rinha, 21/11): tábuas de madeira com pregos, placas de madeira para os botões e
 * flâmulas de pano. Usadas pela Rinha, pelo Bando e pela escolha do inicial. Texto sempre em tamanho inteiro.
 */
final class Terreiro {
	static final Identifier TABUA = id("tabua"), TABUA_VERMELHA = id("tabua_vermelha"), PLACA = id("placa"),
			PLACA_SOBRE = id("placa_sobre"), PLACA_OFF = id("placa_off");
	/** As penas do pano ({@link #plumagem}): um ladrilho com duas fileiras desencontradas. */
	private static final Identifier PLUMAGEM = id("plumagem");
	private static final int PENAS_L = 8, PENAS_A = 10;
	/** Letra clara sobre madeira, letra ao passar o mouse, letra apagada e o dourado de destaque. */
	static final int TEXTO = 0xFFFFF0D8, TEXTO_SOBRE = 0xFFFFF4C0, SUAVE = 0xFFE0C8A0, APAGADO = 0xFF8A7058, DOURADO = 0xFFFFC23D;
	static final int PANO_VERDE = 0xFF2F6B3A, PANO_VERMELHO = 0xFF9E2A22, PANO_DOURADO = 0xFF9A6A14, PANO_MARROM = 0xFF5A3A22;
	/** Dica do mouse de madeira escura com filete dourado (no lugar da roxa do jogo): sprites tooltip/terreiro_*. */
	static final Identifier DICA = Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "terreiro");
	/** Quanto a moldura da dica passa do texto, de cada lado. */
	private static final int MOLDURA = 4;
	/** Para o teste automático: onde ficou a dica deste desenho, com a moldura {x, y, largura, altura}; null = nenhuma. */
	static int @Nullable [] ondeADica;
	/** O alto e o pé da linha ou do botão aceso neste desenho: a dica não tapa o que está escrito ali. */
	static int @Nullable [] linha;

	private Terreiro() {}

	/**
	 * Pano de plumagem (07/12, a marca visual do mod: o próprio galo): a cor do pano coberta de penas sobrepostas, como
	 * escamas, cada uma com a borda de baixo mais clara. O desenho fica preso à tela e é discreto para as letras por
	 * cima continuarem nítidas.
	 * <p>
	 * As penas são um ladrilho só, que o jogo repete de uma vez. Pintadas pontinho por pontinho eram 15 mil pinceladas por
	 * quadro na tela dos compadres, e o jogo confere cada pincelada nova com todas as que já deu: a tela travava.
	 */
	static void plumagem(GuiGraphics g, int x, int y, int w, int h, int base) {
		g.fill(x, y, x + w, y + h, base);
		if (w < 6 || h < 5)
			return;
		final int x0 = Math.floorDiv(x, PENAS_L) * PENAS_L, y0 = Math.floorDiv(y, PENAS_A) * PENAS_A;
		g.enableScissor(x, y, x + w, y + h);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, PLUMAGEM, x0, y0, x + w - x0, y + h - y0);
		g.disableScissor();
	}

	/**
	 * Uma pena em pixel art deitada: cálamo fino, vexilo cheio no meio e afinando na ponta, com a haste mais escura e um
	 * entalhe nas barbas. Começa em (x, y) e cresce para a direita ({@code dir} = 1) ou para a esquerda (−1), caindo
	 * {@code queda} px até a ponta.
	 */
	static void pena(GuiGraphics g, int x, int y, int comp, int queda, int dir, int cor, int haste) {
		for (int i = 0; i < comp; i++) {
			final double t = comp == 1 ? 1 : i / (double) (comp - 1);
			final int px = x + dir * i, cy = y + (int) Math.round(queda * t * t);
			int cima = t < 0.18 ? 0 : t > 0.9 ? 0 : t > 0.72 ? 1 : 2;
			final int baixo = t < 0.18 || t > 0.84 ? 0 : 1;
			if (i % 6 == 4 && cima == 2)
				cima = 1; // entalhe: as barbas se separam
			g.fill(px, cy - cima, px + 1, cy + baixo + 1, cor);
			if (t < 0.86)
				g.fill(px, cy, px + 1, cy + 1, haste);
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

	/**
	 * A dica ao lado do mouse, inteira dentro da janela. O jogo só cuida do texto na borda direita (a moldura passava dela)
	 * e não cuida do alto: com o mouse perto do topo, a dica saía da janela. A de uma linha ou de um botão fica fora dele.
	 */
	static void dica(GuiGraphics g, Font font, List<? extends FormattedCharSequence> linhas, int mx, int my) {
		dicaEm(g, font, linhas, ladoDaDica(g, mx, linhas.stream().mapToInt(font::width).max().orElse(0)), foraDaLinha(g, my, linhas.size() * 10));
	}

	/** Em cima da linha acesa ou, sem lugar, embaixo. Quem pede a dica fora da linha já escolheu o lugar. */
	private static int foraDaLinha(GuiGraphics g, int my, int altura) {
		if (linha == null || my < linha[0] || my >= linha[1])
			return my;
		final int cima = linha[0] + 11 - altura - MOLDURA, baixo = linha[1] + 13 + MOLDURA;
		return cima >= 12 + MOLDURA ? cima : baixo - 12 + altura + MOLDURA <= g.guiHeight() ? baixo : my;
	}

	/** A dica num lugar que a tela escolheu, como se o mouse estivesse ali. */
	static void dicaEm(GuiGraphics g, Font font, List<? extends FormattedCharSequence> linhas, int x, int y) {
		final int h = linhas.size() * 10, dy = alturaDaDica(g, y, h);
		g.setTooltipForNextFrame(font, linhas, x, dy, DICA);
		anotarDica(g, x, dy, linhas.stream().mapToInt(font::width).max().orElse(0), h);
	}

	private static int ladoDaDica(GuiGraphics g, int mx, int largura) {
		final int sobra = mx + 12 + largura + MOLDURA - g.guiWidth();
		return sobra > 0 && sobra <= MOLDURA ? mx - sobra : mx;
	}

	/** O jogo guarda 3 pontos embaixo da dica, e nada em cima: a nossa moldura pede 4 dos dois lados. */
	private static int alturaDaDica(GuiGraphics g, int my, int altura) {
		return Math.max(12 + MOLDURA, Math.min(my, 12 + g.guiHeight() - altura - MOLDURA));
	}

	private static void anotarDica(GuiGraphics g, int x, int y, int w, int h) {
		final var onde = DefaultTooltipPositioner.INSTANCE.positionTooltip(g.guiWidth(), g.guiHeight(), x, y, w, h);
		ondeADica = new int[] { onde.x() - MOLDURA, onde.y() - MOLDURA, w + 2 * MOLDURA, h + 2 * MOLDURA };
	}

	/** A mesma dica, com desenho entre as linhas ({@link ClientTooltipComponent}). Quem chama já desenhou todo o resto da tela. */
	static void dicaComDesenho(GuiGraphics g, Font font, List<ClientTooltipComponent> partes, int mx, int my) {
		final int largura = partes.stream().mapToInt(p -> p.getWidth(font)).max().orElse(0), h = partes.stream().mapToInt(p -> p.getHeight(font)).sum();
		final int x = ladoDaDica(g, mx, largura), y = alturaDaDica(g, foraDaLinha(g, my, h), h);
		g.nextStratum();
		g.renderTooltip(font, partes, x, y, DefaultTooltipPositioner.INSTANCE, DICA);
		anotarDica(g, x, y, largura, h);
	}

	/** Botão de placa com o texto centrado. */
	static void botao(GuiGraphics g, Font font, int x, int y, int w, int h, String txt, boolean sobre, boolean ativo) {
		placa(g, x, y, w, h, sobre, ativo);
		if (font.width(txt) > w - 4)
			TelaBase.TESTE_APERTADOS.add(txt + " (" + font.width(txt) + " em " + w + ")");
		g.drawCenteredString(font, txt, x + w / 2, y + (h - 8) / 2, !ativo ? APAGADO : sobre ? TEXTO_SOBRE : TEXTO);
	}

	/** Flâmula de pano com o texto em letra inteira. */
	static void flamula(GuiGraphics g, Font font, int x, int y, int w, int h, int cor, String txt) {
		final int escura = LivroAntigo.misturar(cor, 0xFF000000, 0.4);
		plumagem(g, x, y, w, h, cor);
		g.fill(x, y, x + w, y + 1, LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.fill(x, y, x + 1, y + h, escura);
		g.fill(x + w - 1, y, x + w, y + h, escura);
		g.drawString(font, txt, x + 5, y + (h - 8) / 2, 0xFFFFF0D8, true);
	}

	/** Faixa de pano larga para o título de uma tela, com asas de penas douradas dos dois lados. */
	static void faixaTitulo(GuiGraphics g, Font font, int cx, int y, String txt, int cor) {
		final int w = font.width(txt) + 24, h = 16, x = cx - w / 2;
		final int escura = LivroAntigo.misturar(cor, 0xFF000000, 0.4);
		// asas de penas douradas nos dois lados (07/12): três penas em leque, a de cima mais longa
		final int[][] asa = { { 22, 3, 2 }, { 18, 5, 7 }, { 13, 6, 12 } }; // comprimento, queda, altura
		final int[] cores = { 0xFFFFC23D, 0xFFE8A630, LivroAntigo.misturar(cor, 0xFFFFC23D, 0.35) };
		for (int k = asa.length - 1; k >= 0; k--) {
			pena(g, x + 3, y + asa[k][2], asa[k][0], asa[k][1], -1, cores[k], 0xFF7A4E10);
			pena(g, x + w - 4, y + asa[k][2], asa[k][0], asa[k][1], 1, cores[k], 0xFF7A4E10);
		}
		plumagem(g, x, y, w, h, cor);
		g.fill(x, y, x + w, y + 1, LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.25));
		g.fill(x, y + h - 1, x + w, y + h, escura);
		g.drawString(font, txt, cx - font.width(txt) / 2, y + 4, 0xFFFFF0D8, true);
	}
}
