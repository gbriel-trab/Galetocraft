package br.galetocraft.client.tela;

import br.galetocraft.trabalho.companheiro.Alforje;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** O alforje aberto: uma tábua com os espaços do galeto em cima e a mochila da pessoa embaixo. */
public final class TelaAlforje extends AbstractContainerScreen<Alforje.Tela> {
	private static final int LADO = 18;

	public TelaAlforje(Alforje.Tela menu, Inventory mochila, Component titulo) {
		super(menu, mochila, titulo);
		imageWidth = 2 * Alforje.Tela.X + Alforje.COLUNAS * LADO;
		imageHeight = menu.daMochila() + 4 * LADO + 4 + Alforje.Tela.X;
	}

	@Override
	protected void renderBg(GuiGraphics g, float parte, int mx, int my) {
		Terreiro.tabua(g, leftPos, topPos, imageWidth, imageHeight, false);
		for (Slot s : menu.slots)
			espaco(g, leftPos + s.x - 1, topPos + s.y - 1);
		Terreiro.faixaTitulo(g, font, leftPos + imageWidth / 2, topPos - 4, title.getString(), Terreiro.PANO_VERDE);
	}

	/** Um buraco na madeira: escuro em cima e à esquerda, claro embaixo e à direita. */
	private static void espaco(GuiGraphics g, int x, int y) {
		g.fill(x, y, x + LADO, y + LADO, 0xFF2A180D);
		g.fill(x + 1, y + 1, x + LADO, y + LADO, 0xFFA87848);
		g.fill(x + 1, y + 1, x + LADO - 1, y + LADO - 1, 0xFF54351C);
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, playerInventoryTitle, Alforje.Tela.X, menu.daMochila() - 11, Terreiro.SUAVE, true);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float parte) {
		super.render(g, mx, my, parte);
		renderTooltip(g, mx, my);
	}
}
