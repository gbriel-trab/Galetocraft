package br.galetocraft.teste.mixin;

import br.galetocraft.teste.Pinceladas;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Só nos testes: quanto a tela aberta demora para dizer o que pinta. */
@Mixin(Screen.class)
abstract class TempoDaTelaMixin {
	@Inject(method = "renderWithTooltipAndSubtitles", at = @At("HEAD"))
	private void galetocraft$comecou(GuiGraphics g, int x, int y, float tick, CallbackInfo ci) {
		Pinceladas.comecou();
	}

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At("RETURN"))
	private void galetocraft$acabou(GuiGraphics g, int x, int y, float tick, CallbackInfo ci) {
		Pinceladas.acabou();
	}
}
