package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

/**
 * Girar o modelo 3D do galeto arrastando com o mouse (pedido do dono, 21/11: ver por todos os ângulos).
 * Arrastar para os lados gira 360°; para cima/baixo inclina um pouco. O botão ⟲ no canto volta de frente.
 */
final class GiroModelo {
	private static final float INCLINACAO_MAX = 35;
	private float giro, inclinacao;
	private boolean arrastando;
	private int x1, y1, x2, y2, pe;

	/** Desenha o modelo na caixa, o botão ⟲ no canto (com o pé em {@code pe}, que pode ficar abaixo da caixa) e a dica ao passar o mouse. */
	void desenhar(GuiGraphics g, Font font, String especie, int x1, int y1, int x2, int y2, int pe, float ocupacao, int mx, int my,
			List<FormattedCharSequence> dica, int corTinta) {
		this.x1 = x1;
		this.y1 = y1;
		this.x2 = x2;
		this.y2 = y2;
		this.pe = pe;
		TelaBase.modeloGirado(g, especie, x1, y1, x2, y2, giro, inclinacao, ocupacao);
		final boolean sobreBotao = noBotao(mx, my);
		final boolean girado = Math.abs(giro % 360) > 0.5 || Math.abs(inclinacao) > 0.5;
		g.drawString(font, "⟲", x2 - 10, pe - 11, sobreBotao ? 0xFF8A1414 : girado ? corTinta : (corTinta & 0x00FFFFFF) | 0x80000000, false);
		if (sobreBotao)
			dica.add(Textos.t("tela.de_frente").getVisualOrderText());
		else if (dentro(mx, my) && !arrastando)
			dica.add(Textos.t("tela.girar").getVisualOrderText());
	}

	private boolean dentro(double x, double y) {
		return x >= x1 && x < x2 && y >= y1 && y < y2;
	}

	private boolean noBotao(double x, double y) {
		return x >= x2 - 12 && x < x2 && y >= pe - 13 && y < pe;
	}

	/** Clique: no ⟲ volta de frente; no modelo começa a girar. Devolve true se usou o clique. */
	boolean clicar(double x, double y) {
		if (noBotao(x, y)) {
			giro = 0;
			inclinacao = 0;
			return true;
		}
		if (dentro(x, y)) {
			arrastando = true;
			return true;
		}
		return false;
	}

	boolean arrastar(double dx, double dy) {
		if (!arrastando)
			return false;
		giro += (float) dx * 2.0f;
		inclinacao = Math.max(-INCLINACAO_MAX, Math.min(INCLINACAO_MAX, inclinacao - (float) dy * 1.2f));
		return true;
	}

	boolean soltar() {
		final boolean era = arrastando;
		arrastando = false;
		return era;
	}

	/** Para o teste automático. */
	void definir(float giro, float inclinacao) {
		this.giro = giro;
		this.inclinacao = inclinacao;
	}
}
