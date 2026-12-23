package br.galetocraft.mixin;

import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.galetocraft.mundo.SemBichos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;

/** Bicho do Minecraft se comporta como um tipo de criatura desligado ({@link SemBichos}). */
@Mixin(EntityType.class)
abstract class EntityTypeMixin {
	@Inject(method = "create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;",
			at = @At("HEAD"), cancellable = true)
	private void galetocraft$soGaletos(Level mundo, EntitySpawnReason motivo, CallbackInfoReturnable<Entity> volta) {
		if (SemBichos.bicho((EntityType<?>) (Object) this))
			volta.setReturnValue(null);
	}

	@Inject(method = "create(Lnet/minecraft/world/level/storage/ValueInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnReason;)Ljava/util/Optional;",
			at = @At("HEAD"), cancellable = true)
	private static void galetocraft$despedida(ValueInput salvo, Level mundo, EntitySpawnReason motivo, CallbackInfoReturnable<Optional<Entity>> volta) {
		if (EntityType.by(salvo).filter(SemBichos::bicho).isEmpty())
			return;
		if (motivo == EntitySpawnReason.LOAD)
			SemBichos.despedir(salvo, mundo);
		volta.setReturnValue(Optional.empty());
	}
}
