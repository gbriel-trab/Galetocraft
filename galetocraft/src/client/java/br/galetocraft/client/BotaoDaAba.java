package br.galetocraft.client;

import br.galetocraft.registro.AbaDoMod;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.world.item.ItemStack;

/**
 * O botão com a Pena na tela do modo criativo: abre a aba do mod direto. Sem ele, a aba fica escondida na segunda página, atrás
 * das setinhas.
 */
final class BotaoDaAba extends AbstractButton {
	private static final int LADO = 22;
	private final FabricCreativeInventoryScreen tela;
	private final ItemStack pena = new ItemStack(ModItens.PENA_CAPTURA);

	private BotaoDaAba(FabricCreativeInventoryScreen tela, int x, int y) {
		super(x, y, LADO, LADO, Textos.t("aba"));
		this.tela = tela;
		setTooltip(Tooltip.create(Textos.t("aba")));
	}

	static void registrar() {
		ScreenEvents.AFTER_INIT.register((mc, tela, largura, altura) -> {
			if (tela instanceof CreativeModeInventoryScreen criativo)
				// à esquerda da janela, na altura do título; em tela estreita, encostado na borda
				Screens.getButtons(tela).add(new BotaoDaAba((FabricCreativeInventoryScreen) criativo, Math.max(2, (largura - 195) / 2 - LADO - 3), (altura - 136) / 2 + 4));
		});
	}

	@Override
	public void onPress(InputWithModifiers com) {
		this.tela.setSelectedItemGroup(AbaDoMod.aba());
		setFocused(false);
	}

	@Override
	protected void renderContents(GuiGraphics g, int mx, int my, float tick) {
		renderDefaultSprite(g);
		g.renderItem(this.pena, getX() + 3, getY() + 3);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput saida) {
		defaultButtonNarrationText(saida);
	}
}
