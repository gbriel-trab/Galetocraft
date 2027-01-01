package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.client.tela.TelaBase;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** As telas do mod chegam deslizando: o desenho inteiro anda um pouquinho, e o lugar de clicar já é o final. */
@Mixin(Screen.class)
abstract class ScreenMixin {
	private static final String DESENHO = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V";

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = DESENHO))
	private void galetocraft$chega(GuiGraphics g, int mx, int my, float tick, CallbackInfo ci) {
		if ((Object) this instanceof TelaBase tela)
			tela.chegando(g);
	}

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = DESENHO, shift = At.Shift.AFTER))
	private void galetocraft$chegou(GuiGraphics g, int mx, int my, float tick, CallbackInfo ci) {
		if ((Object) this instanceof TelaBase tela)
			tela.chegou(g);
	}
}
