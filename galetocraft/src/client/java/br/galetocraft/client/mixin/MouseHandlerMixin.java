package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.client.obra.Encaixar;
import net.minecraft.client.MouseHandler;

/** Com uma casa por encaixar, a roda do mouse com Shift vira a casa em vez de trocar o item da mão. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void galetocraft$viraACasa(long janela, double lados, double alto, CallbackInfo ci) {
		if (Encaixar.roda(alto != 0 ? alto : lados))
			ci.cancel();
	}
}
