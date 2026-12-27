package br.galetocraft.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Quanto falta para um peixe notar o anzol: com um pescador por perto, falta menos. */
@Mixin(FishingHook.class)
public interface AnzolAcesso {
	@Accessor("timeUntilLured")
	int galetocraft$espera();

	@Accessor("timeUntilLured")
	void galetocraft$espera(int ticks);
}
