package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import br.galetocraft.client.Opcoes;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;

/**
 * Todo som do mod toca no volume que o jogador escolheu ({@link Opcoes}). A conta entra no fim, na força com que o som sai:
 * assim o volume baixo deixa o canto mais baixo, sem encurtar a distância em que se ouve (no Minecraft, um volume acima de 1
 * só aumenta o alcance).
 */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
	/** Quando o som começa. */
	@ModifyExpressionValue(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
	private float galetocraft$aoComecar(float volume, SoundInstance som) {
		return volume * Opcoes.volume(som.getIdentifier());
	}

	/** Enquanto ele toca: som que anda com alguém e mudança de volume no meio. */
	@ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
	private float galetocraft$enquantoToca(float volume, SoundInstance som) {
		return volume * Opcoes.volume(som.getIdentifier());
	}
}
