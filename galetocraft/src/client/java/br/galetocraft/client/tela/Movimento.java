package br.galetocraft.client.tela;

import java.util.HashMap;
import java.util.Map;

import br.galetocraft.client.Opcoes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * O que se mexe nas telas: a tela que chega, o botão que acende, a barra que enche. Tudo curto (menos de um quarto de segundo) e
 * parando macio. Nada aqui atrasa um clique: o lugar de tocar já é o final desde o primeiro desenho. Nos Ajustes dá para desligar,
 * e aí tudo aparece pronto.
 */
final class Movimento {
	/** Quanto dura cada coisa, em milésimos de segundo. */
	static final int TELA = 200, PAGINA = 150, ACENDE = 110, BARRA = 260;
	/** Quantas penas caem atrás do painel. */
	private static final int PENAS = 9;
	private static final int[] CORES = { 0xFFC23D, 0xE0503C, 0xFFF0D8, 0xC98A3E };

	/** O valor de agora de cada coisa que muda aos poucos, e quando ele foi desenhado. */
	private static final Map<Long, float[]> VALORES = new HashMap<>();
	private static final long INICIO = Util.getMillis();

	private Movimento() {}

	static boolean ligado() {
		return Opcoes.movimento();
	}

	/** Outra tela: o que ficou aceso na de antes não passa para esta. */
	static void limpar() {
		VALORES.clear();
	}

	/** Chega depressa e para macio: 0 no começo, 1 no fim. */
	static float macio(float t) {
		final float falta = 1 - Mth.clamp(t, 0, 1);
		return 1 - falta * falta * falta;
	}

	static float segundos() {
		return (Util.getMillis() - INICIO) / 1000f;
	}

	/** De 0 (apagado) a 1 (aceso): a luz do botão que mora neste lugar. */
	static float luz(int x, int y, int w, int h, boolean acesa) {
		return passo(chave(x, y, w, h, 1), acesa ? 1 : 0, 0, ACENDE);
	}

	/** O quanto a barra deste lugar está cheia agora: ela corre até o valor certo. */
	static float barra(int x, int y, int w, int h, double cheia) {
		final float alvo = (float) Mth.clamp(cheia, 0, 1);
		return passo(chave(x, y, w, h, 2), alvo, alvo, BARRA);
	}

	private static float passo(long chave, float alvo, float comeco, int dura) {
		if (!ligado())
			return alvo;
		final float agora = Util.getMillis() - INICIO;
		if (VALORES.size() > 800) // uma lista que rola deixa muitos lugares para trás
			VALORES.clear();
		final float[] v = VALORES.computeIfAbsent(chave, c -> new float[] { comeco, agora });
		final float anda = Math.min(1, (agora - v[1]) / dura * 2.6f);
		v[0] = Math.abs(alvo - v[0]) < 0.004f ? alvo : v[0] + (alvo - v[0]) * anda;
		v[1] = agora;
		return v[0];
	}

	private static long chave(int x, int y, int w, int h, int qual) {
		return (x & 0xFFFFL) | (y & 0xFFFFL) << 16 | (w & 0xFFFL) << 32 | (h & 0xFFFL) << 44 | (long) qual << 56;
	}

	/** O mouse está apertando o que mora neste lugar? */
	static boolean aperta(int x, int y, int w, int h) {
		final Minecraft mc = Minecraft.getInstance();
		if (!mc.mouseHandler.isLeftPressed())
			return false;
		final double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()), my = mc.mouseHandler.getScaledYPos(mc.getWindow());
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** Umas penas que caem bem devagar atrás de tudo, dançando de um lado para o outro. */
	static void penas(GuiGraphics g, int largura, int altura, float luz) {
		if (!ligado())
			return;
		final float t = segundos();
		for (int i = 0; i < PENAS; i++) {
			final float ritmo = 7 + i * 5 % 6, volta = t * ritmo + i * 97;
			final int y = (int) (volta % (altura + 40)) - 20, queda = (int) (volta / (altura + 40));
			final int lado = Math.floorMod(i * 149 + queda * 83, Math.max(1, largura));
			final int x = lado + Math.round(Mth.sin(t * 0.9f + i * 1.7f) * 14);
			final int alfa = (int) ((60 + i * 31 % 50) * luz);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.peca(Mth.sin(t * 0.9f + i * 1.7f) > 0 ? "pena_1" : "pena_2"), x, y, 9, 9, alfa << 24 | CORES[i % CORES.length]);
		}
	}
}
