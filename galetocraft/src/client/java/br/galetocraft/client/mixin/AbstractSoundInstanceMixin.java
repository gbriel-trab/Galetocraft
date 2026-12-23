package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.galetocraft.client.Opcoes;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.resources.Identifier;

/** Todo som do mod toca no volume que o jogador escolheu ({@link Opcoes}). */
@Mixin(AbstractSoundInstance.class)
abstract class AbstractSoundInstanceMixin {
	@Shadow
	@Final
	protected Identifier identifier;

	@Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
	private void galetocraft$volumeDoJogador(CallbackInfoReturnable<Float> volta) {
		final float parte = Opcoes.volume(this.identifier);
		if (parte != 1)
			volta.setReturnValue(volta.getReturnValueF() * parte);
	}
}
