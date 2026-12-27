package br.galetocraft.teste.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Só nos testes: a força com que um som sai, já com as escolhas do jogador, e se há placa de som. */
@Mixin(SoundEngine.class)
public interface SoundEngineAcesso {
	@Invoker("calculateVolume")
	float galetocraft$volume(SoundInstance som);

	@Accessor("loaded")
	boolean galetocraft$ligado();
}
