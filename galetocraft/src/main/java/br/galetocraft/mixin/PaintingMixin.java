package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import br.galetocraft.captura.QuadrosDasAlas;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** O quadro de uma ala volta igual ao sair da parede; o do Minecraft vira sempre um quadro comum e perderia a pintura. */
@Mixin(Painting.class)
abstract class PaintingMixin {
	@Shadow
	public abstract Holder<PaintingVariant> getVariant();

	@WrapOperation(method = "dropItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/decoration/painting/Painting;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
	private ItemEntity galetocraft$voltaIgual(Painting quadro, ServerLevel mundo, ItemLike comum, Operation<ItemEntity> original) {
		return QuadrosDasAlas.daPintura(getVariant()) == null ? original.call(quadro, mundo, comum)
				: quadro.spawnAtLocation(mundo, QuadrosDasAlas.item(getVariant()));
	}

	@Inject(method = "getPickResult", at = @At("HEAD"), cancellable = true)
	private void galetocraft$botaoDoMeio(CallbackInfoReturnable<ItemStack> volta) {
		if (QuadrosDasAlas.daPintura(getVariant()) != null)
			volta.setReturnValue(QuadrosDasAlas.item(getVariant()));
	}
}
