package br.galetocraft.client.mixin;

import br.galetocraft.itens.FichaDoItem;
import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Todo item do mod abre a dica com a ficha dele, seja item, bloco ou ovo; quem já tem figura própria fica com ela. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
	@Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
	private void ficha(CallbackInfoReturnable<Optional<TooltipComponent>> volta) {
		if (volta.getReturnValue().isEmpty())
			volta.setReturnValue(Optional.ofNullable(FichaDoItem.de((ItemStack) (Object) this)));
	}
}
