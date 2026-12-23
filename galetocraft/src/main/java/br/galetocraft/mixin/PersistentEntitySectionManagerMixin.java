package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.galetocraft.mundo.SemBichos;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;

/** A porta por onde toda criatura entra no mundo: bicho do Minecraft criado por fora não passa ({@link SemBichos}). */
@Mixin(PersistentEntitySectionManager.class)
abstract class PersistentEntitySectionManagerMixin {
	@Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z", at = @At("HEAD"), cancellable = true)
	private void galetocraft$soGaletos(EntityAccess entidade, boolean doMundoSalvo, CallbackInfoReturnable<Boolean> volta) {
		if (SemBichos.barrar(entidade))
			volta.setReturnValue(false);
	}
}
