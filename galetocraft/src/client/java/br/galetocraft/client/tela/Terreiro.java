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
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Peças do terreiro (identidade da Rinha, 21/11): tábuas de madeira com pregos, placas de madeira para os botões e
 * flâmulas de pano. Usadas pela Rinha, pelo Bando e pela escolha do inicial. Texto sempre em tamanho inteiro.
 */
final class Terreiro {
	/** Daqui para cima uma tábua é o painel da tela, com moldura e cantoneiras; menor, é um cartão simples. */
	private static final int PAINEL_L = 110, PAINEL_A = 70;
	/** O quanto a moldura do painel passa da tábua, de cada lado. */
	private static final int FORA = 3;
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

	/** Uma das peças de madeira, latão e pano (ferramentas/gerar_pecas.py). */
	static Identifier peca(String nome) {
		return GaletocraftMod.id("peca/" + nome);
	}

	private static void peca(GuiGraphics g, String nome, int x, int y, int w, int h) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, peca(nome), x, y, w, h);
	}

	private static Identifier id(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "rinha/" + nome);
	}

	static Identifier sprite(String nome) {
		return id(nome);
	}

	/** Tábua de madeira (vermelha = pintada, do adversário). A grande é o painel da tela: moldura de penas entalhadas e cantoneiras de latão. */
	static void tabua(GuiGraphics g, int x, int y, int w, int h, boolean vermelha) {
		final boolean painel = w >= PAINEL_L && h >= PAINEL_A;
		final int f = painel ? FORA : 0;
		sombra(g, x - f, y - f, w + 2 * f, h + 2 * f);
		peca(g, (painel ? "painel" : "cartao") + (vermelha ? "_vermelho" : ""), x - f, y - f, w + 2 * f, h + 2 * f);
	}

	/** A sombra macia de quem está na frente: cai para baixo e some aos poucos. */
	static void sombra(GuiGraphics g, int x, int y, int w, int h) {
		for (int i = 3; i >= 1; i--)
			g.fill(x + 2 - i, y + 4 - i, x + w - 2 + i, y + h + 1 + i, 0x26000000);
	}

	/** O que um botão faz, dito pela cor: o de sempre, o principal da tela (verde) e o que não tem volta (vermelho). */
	enum Tom {
		MADEIRA(""), VERDE("_verde"), VERMELHO("_vermelho");

		private final String nome;

		Tom(String nome) {
			this.nome = nome;
		}
	}

	/** Placa de madeira (botão): normal, acesa (mouse em cima / escolhida) ou apagada. */
	static void placa(GuiGraphics g, int x, int y, int w, int h, boolean acesa, boolean ativa) {
		placa(g, x, y, w, h, acesa, ativa, Tom.MADEIRA);
	}

	/** A luz chega aos poucos, e a placa desce enquanto o mouse a aperta. */
	static void placa(GuiGraphics g, int x, int y, int w, int h, boolean acesa, boolean ativa, Tom tom) {
		if (!ativa) {
			peca(g, "botao_off", x, y, w, h);
			return;
		}
		final float luz = Movimento.luz(x, y, w, h, acesa);
		if (acesa && Movimento.aperta(x, y, w, h)) { // a placa afunda: some a beira de baixo e a luz baixa
			peca(g, "botao" + tom.nome + "_fundo", x, y, w, h);
			return;
		}
		if (luz < 1)
			peca(g, "botao" + tom.nome, x, y, w, h);
		if (luz > 0)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, peca("botao" + tom.nome + "_sobre"), x, y, w, h, luz);
	}

	/** O espaço de um item, 18 por 18: escuro em cima e à esquerda, claro embaixo e à direita. */
	static void espaco(GuiGraphics g, int x, int y) {
		g.fill(x, y, x + 18, y + 18, 0xFF1C0F07);
		g.fill(x + 1, y + 1, x + 18, y + 18, 0xFF8E6438);
		g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF4A2E18);
		g.fill(x + 1, y + 1, x + 17, y + 3, 0x40140A04);
	}

	/** O buraco na madeira onde mora uma coisa: um item, um galeto, um desenho. */
	static void nicho(GuiGraphics g, int x, int y, int w, int h, boolean aceso) {
		peca(g, aceso ? "nicho_sobre" : "nicho", x, y, w, h);
	}

	/** O lugar de um galeto que se escolhe: apagado, claro com o mouse em cima e, escolhido, de borda dourada e por dentro quente. */
	static void vaga(GuiGraphics g, int x, int y, int lado, boolean escolhido, boolean sobre) {
		nicho(g, x, y, lado, lado, escolhido);
		if (escolhido || sobre)
			g.fill(x + 2, y + 2, x + lado - 2, y + lado - 2, escolhido ? 0x50D08A30 : 0x28FFE0A0);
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
		botao(g, font, x, y, w, h, txt, sobre, ativo, Tom.MADEIRA);
	}

	/** A aba de uma tela. A aberta fica acesa, com uma pena dourada de cada lado do nome e o friso embaixo; as outras, um pouco para trás. */
	static void aba(GuiGraphics g, Font font, int x, int y, int w, int h, String txt, boolean aberta, boolean sobre) {
		botao(g, font, x, y, w, h, txt, aberta || sobre, true);
		if (!aberta) {
			if (!sobre)
				g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x38140A04);
			return;
		}
		final int meio = x + w / 2, longe = font.width(txt) / 2 + 12;
		if (longe + 4 < w / 2) {
			pena(g, meio - longe, y + 3);
			pena(g, meio + longe - 8, y + 3);
		}
		g.fill(x + 5, y + h, x + w - 5, y + h + 1, DOURADO);
		for (int i = 0; i < 3; i++) // a pontinha que aponta para a página
			g.fill(meio - 2 + i, y + h + 1 + i, meio + 3 - i, y + h + 2 + i, DOURADO);
	}

	private static void pena(GuiGraphics g, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, peca("pena_1"), x, y, 9, 9, DOURADO);
	}

	static void botao(GuiGraphics g, Font font, int x, int y, int w, int h, String txt, boolean sobre, boolean ativo, Tom tom) {
		placa(g, x, y, w, h, sobre, ativo, tom);
		if (font.width(txt) > w - 4)
			TelaBase.TESTE_APERTADOS.add(txt + " (" + font.width(txt) + " > " + w + ")");
		// a letra fica no meio da face: a beira de baixo da placa não conta
		final int desce = ativo && sobre && Movimento.aperta(x, y, w, h) ? 1 : 0;
		g.drawCenteredString(font, txt, x + w / 2, y + (h - 8) / 2 - (h >= 16 ? 1 : 0) + desce, !ativo ? APAGADO : sobre ? TEXTO_SOBRE : TEXTO);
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

	/** Faixa de pano larga para o título de uma tela, com as pontas dobradas em V e, atrás delas, asas de penas douradas. */
	static void faixaTitulo(GuiGraphics g, Font font, int cx, int y, String txt, int cor) {
		final int w = font.width(txt) + 24, x = cx - w / 2;
		// asas de penas douradas nos dois lados (07/12): três penas em leque, a de cima mais longa
		final int[][] asa = { { 32, 3, 0 }, { 28, 5, 5 }, { 24, 7, 10 } }; // comprimento, queda, altura
		final int[] cores = { 0xFFFFC23D, 0xFFE8A630, LivroAntigo.misturar(cor, 0xFFFFC23D, 0.35) };
		for (int k = asa.length - 1; k >= 0; k--) {
			pena(g, x + 3, y + asa[k][2], asa[k][0], asa[k][1], -1, cores[k], 0xFF7A4E10);
			pena(g, x + w - 4, y + asa[k][2], asa[k][0], asa[k][1], 1, cores[k], 0xFF7A4E10);
		}
		// o pano vem em cinza e toma a cor do título; clareada, porque a pintura dele já tem as sombras
		g.blitSprite(RenderPipelines.GUI_TEXTURED, peca("fita"), x - 14, y - 2, w + 28, 22, LivroAntigo.misturar(cor, 0xFFFFFFFF, 0.14));
		peca(g, "fita_costura", x - 14, y - 2, w + 28, 22);
		g.drawString(font, txt, cx - font.width(txt) / 2, y + 3, 0xFFFFF4E0, true);
	}

	/** Os quatro cantos de ouro de quem está escolhido pelo teclado: respiram devagar. */
	static void cantos(GuiGraphics g, int x, int y, int w, int h) {
		final int f = Movimento.ligado() ? Math.round(0.5f + 0.5f * Mth.sin(Movimento.segundos() * 5)) : 0, c = Math.max(3, Math.min(6, Math.min(w, h) / 3));
		g.renderOutline(x, y, w, h, 0x70FFC23D);
		for (int i = 0; i < 4; i++) {
			final boolean esq = i % 2 == 0, cima = i < 2;
			final int px = esq ? x - 1 - f : x + w + 1 + f, py = cima ? y - 1 - f : y + h + 1 + f;
			g.fill(esq ? px : px - c, cima ? py : py - 2, esq ? px + c : px, cima ? py + 2 : py, 0xFFFFC23D);
			g.fill(esq ? px : px - 2, cima ? py : py - c, esq ? px + 2 : px, cima ? py + c : py, 0xFFFFC23D);
		}
	}

	/** Um canudo de madeira com a cor correndo dentro dele: enche e esvazia aos poucos até o valor certo. */
	static void canudo(GuiGraphics g, int x, int y, int w, int h, double cheia, int cor) {
		peca(g, "canudo", x, y, w, h);
		final int dentro = w - 2, l = Math.round(dentro * Movimento.barra(x, y, w, h, cheia));
		if (l > 0) {
			g.fill(x + 1, y + 1, x + 1 + l, y + h - 1, cor);
			peca(g, "brilho", x + 1, y + 1, l, h - 2);
		}
	}
}
