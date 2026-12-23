package br.galetocraft.teste.mixin;

import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Só nos testes: o motor de som por trás do gerente. */
@Mixin(SoundManager.class)
public interface SoundManagerAcesso {
	@Accessor("soundEngine")
	SoundEngine galetocraft$motor();
}
