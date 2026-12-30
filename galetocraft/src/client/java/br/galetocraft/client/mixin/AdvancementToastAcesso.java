package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.components.toasts.AdvancementToast;

/** De que meta é o aviso. */
@Mixin(AdvancementToast.class)
public interface AdvancementToastAcesso {
	@Accessor("advancement")
	AdvancementHolder galetocraft$meta();
}
