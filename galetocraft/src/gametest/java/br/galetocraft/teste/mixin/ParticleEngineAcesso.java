package br.galetocraft.teste.mixin;

import java.util.Map;

import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Só nos testes: as partículas que estão no ar. */
@Mixin(ParticleEngine.class)
public interface ParticleEngineAcesso {
	@Accessor("particles")
	Map<ParticleRenderType, ParticleGroup<?>> galetocraft$noAr();
}
