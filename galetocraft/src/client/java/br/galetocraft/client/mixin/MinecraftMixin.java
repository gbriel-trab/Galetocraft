package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.foto.Visor;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;

/** A música do Minecraft se cala durante a Rinha, para a bandinha: a que tocava vai sumindo e nenhuma outra começa. E com a máquina do fotógrafo no olho, os cliques são dela. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@ModifyReturnValue(method = "getSituationalMusic", at = @At("RETURN"))
	private Music galetocraft$nenhumaComeca(Music musica) {
		return Bandinha.naRinha() ? null : musica;
	}

	@ModifyReturnValue(method = "getMusicVolume", at = @At("RETURN"))
	private float galetocraft$vaiSumindo(float volume) {
		return Bandinha.naRinha() ? 0 : volume;
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void galetocraft$foto(CallbackInfo ci) {
		if (Visor.clicou(true))
			ci.cancel();
	}

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void galetocraft$fotoTambem(CallbackInfoReturnable<Boolean> cir) {
		if (Visor.clicou(false))
			cir.setReturnValue(false);
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void galetocraft$nadaSeQuebra(boolean apertado, CallbackInfo ci) {
		if (Visor.aberto())
			ci.cancel();
	}
}
