package br.galetocraft.client.tela;

import br.galetocraft.trabalho.companheiro.Alforje;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** O alforje aberto: uma tábua com os espaços do galeto em cima e a mochila da pessoa embaixo. */
public final class TelaAlforje extends AbstractContainerScreen<Alforje.Tela> implements TelaDaCasa {
	private static final int LADO = 18;
	private int ratoX, ratoY;
	private final Areas toque = new Areas(this::sair);

	public TelaAlforje(Alforje.Tela menu, Inventory mochila, Component titulo) {
		super(menu, mochila, titulo);
		imageWidth = 2 * Alforje.Tela.X + Alforje.COLUNAS * LADO;
		imageHeight = menu.daMochila() + 4 * LADO + 4 + Alforje.Tela.X;
	}

	/** O mesmo fundo das outras telas da casa: o mundo macio e escuro atrás da tábua. */
	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {
		renderBlurredBackground(g);
		TelaBase.penumbra(g, width, height, 1);
		renderBg(g, tick, mx, my);
		minecraft.gui.renderDeferredSubtitles();
	}

	@Override
	protected void renderBg(GuiGraphics g, float parte, int mx, int my) {
		toque.comecar();
		ratoX = mx;
		ratoY = my;
		Terreiro.tabua(g, leftPos, topPos, imageWidth, imageHeight, false);
		for (Slot s : menu.slots)
			espaco(g, leftPos + s.x - 1, topPos + s.y - 1);
		Terreiro.faixaTitulo(g, font, leftPos + imageWidth / 2, topPos - 4, title.getString(), Terreiro.PANO_VERDE);
		toque.contorno(g);
	}

	/** O botão de fechar, no mesmo canto das outras telas. */
	private void sair(GuiGraphics g) {
		TelaBase.sair(g, font, toque, width, false, toque.ponteiroX(ratoX), toque.ponteiroY(ratoY), this::onClose);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		return toque.clicar(evento.x(), evento.y(), evento.button()) || super.mouseClicked(evento, duplo);
	}

	@Override
	public void mouseMoved(double mx, double my) {
		toque.mouse();
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		return toque.tecla(evento) || super.keyPressed(evento);
	}

	@Override
	public double[] testeToque(String nome) {
		return toque.meio(nome);
	}

	@Override
	public java.util.Map<String, int[]> testeToques() {
		return toque.todas();
	}

	@Override
	public String testeTeclado() {
		return toque.escolhida();
	}

	@Override
	public void testeIr(String nome) {
		toque.escolher(nome);
	}

	@Override
	public int @org.jspecify.annotations.Nullable [] testeDica() {
		return Terreiro.ondeADica;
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
