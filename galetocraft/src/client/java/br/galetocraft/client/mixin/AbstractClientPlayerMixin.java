package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.tela.MostraOMundo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

/** Pela máquina do fotógrafo, e numa tela que tem a sua própria câmera, o campo de visão é um só, seja qual for o que a pessoa escolheu nas opções. */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
	private void galetocraft$campo(boolean primeiraPessoa, float efeitos, CallbackInfoReturnable<Float> cir) {
		final Minecraft mc = Minecraft.getInstance();
		if ((Object) this != mc.player)
			return;
		final float campo = Visor.aberto() ? Visor.CAMPO / Visor.zoom() : mc.screen instanceof MostraOMundo t ? t.campo() : 0;
		if (campo > 0)
			cir.setReturnValue(campo / mc.options.fov().get());
	}
}
