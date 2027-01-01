package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

/**
 * Girar o modelo 3D do galeto arrastando com o mouse (pedido do dono, 21/11: ver por todos os ângulos).
 * Atrás dele fica a paisagem de casa ({@link Cenario}). Arrastar para os lados gira 360°; para cima/baixo inclina um pouco. O botão ⟲ no canto volta de frente.
 */
final class GiroModelo {
	private static final float INCLINACAO_MAX = 35;
	private float giro, inclinacao;
	/** Onde o mouse estava no último passo; null = ninguém está arrastando. */
	private double[] antes;

	/**
	 * Desenha o modelo na caixa, o botão ⟲ no canto (com o pé em {@code pe}, que pode ficar abaixo da caixa) e a dica ao passar o mouse.
	 *
	 * @param lado quanto ele fica para a direita do meio da caixa (negativo = para a esquerda), para sair de trás do que há nos cantos dela
	 */
	void desenhar(GuiGraphics g, Font font, Areas toque, String especie, int x1, int y1, int x2, int y2, int pe, float ocupacao, int lado, int mx, int my,
			List<FormattedCharSequence> dica, int corTinta) {
		if (!toque.puxando("girar"))
			antes = null;
		Cenario.quadro(g, especie, x1, y1, x2 - x1, pe - y1, Cenario.pes(y1, y2, ocupacao), mx, my);
		TelaBase.modeloGirado(g, especie, x1 + Math.max(0, 2 * lado), y1, x2 + Math.min(0, 2 * lado), y2, giro, inclinacao, ocupacao);
		toque.puxavel("girar", x1, y1, x2 - x1, y2 - y1, this::puxar);
		final boolean sobreBotao = toque.por("de_frente", x2 - 12, pe - 13, 12, 13, mx, my, () -> definir(0, 0));
		final boolean girado = Math.abs(giro % 360) > 0.5 || Math.abs(inclinacao) > 0.5;
		if (sobreBotao || girado)
			Cenario.letreiro(g, font, "⟲", x2 - 13, pe - 13, sobreBotao ? Terreiro.DOURADO : corTinta);
		else
			g.drawString(font, "⟲", x2 - 10, pe - 11, (corTinta & 0x00FFFFFF) | 0xA0000000, true);
		if (sobreBotao)
			dica.add(Textos.t("tela.de_frente").getVisualOrderText());
		else if (antes == null && Galinheiro.sobre(mx, my, x1, y1, x2 - x1, y2 - y1))
			dica.add(Textos.t("tela.girar").getVisualOrderText());
	}

	private void puxar(double x, double y) {
		if (antes != null) {
			giro += (float) (x - antes[0]) * 2.0f;
			inclinacao = Math.clamp(inclinacao - (float) (y - antes[1]) * 1.2f, -INCLINACAO_MAX, INCLINACAO_MAX);
		}
		antes = new double[] { x, y };
	}

	void definir(float giro, float inclinacao) {
		this.giro = giro;
		this.inclinacao = inclinacao;
	}
}
