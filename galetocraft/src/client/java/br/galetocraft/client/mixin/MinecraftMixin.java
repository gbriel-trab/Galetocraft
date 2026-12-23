package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import br.galetocraft.client.banda.Bandinha;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;

/** A música do Minecraft se cala durante a Rinha, para a bandinha: a que tocava vai sumindo e nenhuma outra começa. */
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
}
