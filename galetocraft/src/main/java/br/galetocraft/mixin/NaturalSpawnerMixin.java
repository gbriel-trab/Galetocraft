package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.galetocraft.mundo.SemBichos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.NaturalSpawner;

/** As listas próprias das estruturas (fortaleza, monumento...) ainda pedem bichos: responde "nenhum" sem encher o registro de avisos. */
@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
	@Inject(method = "getMobForSpawn", at = @At("HEAD"), cancellable = true)
	private static void galetocraft$soGaletos(ServerLevel mundo, EntityType<?> tipo, CallbackInfoReturnable<Mob> volta) {
		if (SemBichos.bicho(tipo))
			volta.setReturnValue(null);
	}
}
