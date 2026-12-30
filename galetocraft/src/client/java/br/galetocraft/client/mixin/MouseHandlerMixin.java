package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.obra.Demarcar;
import br.galetocraft.client.obra.Encaixar;
import br.galetocraft.client.tela.Escolhendo;
import net.minecraft.client.MouseHandler;

/** Com uma casa por encaixar, a roda do mouse com Shift vira a casa em vez de trocar o item da mão; ao marcar uma área, ela muda o fundo ou a altura; com a máquina do fotógrafo no olho, ela aproxima. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void galetocraft$roda(long janela, double lados, double alto, CallbackInfo ci) {
		if (Encaixar.roda(alto != 0 ? alto : lados) || Demarcar.roda(alto != 0 ? alto : lados) || Visor.roda(alto != 0 ? alto : lados) || Escolhendo.roda(alto))
			ci.cancel();
	}

	/** De perto, a mão anda mais devagar. */
	@ModifyArgs(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void galetocraft$firme(Args quanto) {
		if (!Visor.aberto())
			return;
		quanto.set(0, quanto.<Double>get(0) / Visor.zoom());
		quanto.set(1, quanto.<Double>get(1) / Visor.zoom());
	}
}
