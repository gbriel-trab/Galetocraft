package br.galetocraft.client.tela;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * Botão de segurar: enche enquanto o mouse fica apertado nele e só vale cheio. Soltar antes, ou sair de cima, esvazia. É a
 * confirmação do que não tem volta, no lugar de perguntar "tem certeza?".
 */
final class Segurar {
	private final int dura;
	private int x, y, w, h, cheio;
	private boolean apertado, pronto;

	/** @param dura quantos ticks para encher (20 = 1 segundo) */
	Segurar(int dura) {
		this.dura = dura;
	}

	/** A placa com o texto e o tanto que já encheu. Desligado, não aceita o clique. */
	void desenhar(GuiGraphics g, Font font, int x, int y, int w, int h, String texto, int mx, int my, float tick, boolean ligado, int cor) {
		this.x = x;
		this.y = y;
		this.w = ligado ? w : 0;
		this.h = h;
		final boolean sobre = dentro(mx, my);
		if (!sobre)
			apertado = false;
		Terreiro.placa(g, x, y, w, h, sobre, ligado);
		final int ate = Math.round((w - 6) * quanto(tick));
		if (ate > 0) {
			g.fill(x + 3, y + 3, x + 3 + ate, y + h - 3, cor);
			g.fill(x + 3, y + 3, x + 3 + ate, y + 4, 0x50FFFFFF);
		}
		final String cabe = LivroAntigo.caber(font, texto, w - 8);
		g.drawString(font, cabe, x + (w - font.width(cabe)) / 2, y + (h - 8) / 2, !ligado ? Terreiro.APAGADO : sobre ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO,
				true);
	}

	/** A mesma, numa tela com {@link Areas}: o mouse e o teclado chegam por ela. Devolve se ela está acesa. */
	boolean desenhar(GuiGraphics g, Font font, Areas toque, String nome, int x, int y, int w, int h, String texto, int mx, int my, float tick, boolean ligado,
			int cor) {
		desenhar(g, font, x, y, w, h, texto, mx, my, tick, ligado, cor);
		return ligado && toque.por(nome, x, y, w, h, mx, my, this);
	}

	/** Quanto já encheu, de 0 a 1. */
	float quanto(float tick) {
		return Math.clamp((cheio + (apertado ? tick : 0)) / dura, 0f, 1f);
	}

	boolean dentro(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	boolean clicar(double mx, double my) {
		apertado = dentro(mx, my);
		return apertado;
	}

	void soltar() {
		apertado = false;
	}

	/** Um tick da tela. Devolve true uma vez, quando acaba de encher. */
	boolean tick() {
		if (!apertado) {
			cheio = Math.max(0, cheio - 3);
			pronto = false;
			return false;
		}
		if (pronto)
			return false;
		if (++cheio % 5 == 1)
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f + 0.8f * cheio / dura, 0.4f));
		pronto = cheio >= dura;
		return pronto;
	}

	void esvaziar() {
		cheio = 0;
		apertado = pronto = false;
	}

	int meioX() {
		return x + w / 2;
	}

	int meioY() {
		return y + h / 2;
	}
}
