package br.galetocraft.client.tela;

import br.galetocraft.itens.ItemDeRinha;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A marmita ou o adereço que um galeto leva, numa medalha redonda: a mesma ao lado do nome na Rinha, na ficha e na escolha. */
final class Medalha {
	static final int LADO = 20;
	private static final int R = LADO / 2, CONTORNO = 0xFF1A0E07, FUNDO = 0xFF3A2416;

	private Medalha() {}

	/** Centrada em (cx, cy). Apagada = já fez a sua parte. Sem item, só o aro vazio. */
	static void desenhar(GuiGraphics g, @Nullable ItemDeRinha item, float cx, float cy, float escala, boolean acesa) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(escala, escala);
		disco(g, R, CONTORNO);
		disco(g, R - 1, acesa && item != null ? 0xFFE8A630 : 0xFF7A6450);
		disco(g, R - 2, FUNDO);
		if (item != null)
			g.renderItem(new ItemStack(item.item()), -8, -8);
		if (!acesa)
			disco(g, R - 2, 0xB0281A10);
		g.pose().popMatrix();
	}

	/** Um clarão redondo que abre e some, para quando ele age ou chega. {@code t} vai de 0 a 1. */
	static void clarao(GuiGraphics g, float cx, float cy, float t) {
		if (t < 0 || t >= 1)
			return;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		disco(g, R + Math.round(8 * t), (int) (150 * (1 - t)) << 24 | 0xFFE07A);
		g.pose().popMatrix();
	}

	private static void disco(GuiGraphics g, int r, int cor) {
		for (int i = -r; i < r; i++) {
			final int m = (int) Math.round(Math.sqrt(r * r - (i + 0.5) * (i + 0.5)));
			g.fill(-m, i, m, i + 1, cor);
		}
	}
}
