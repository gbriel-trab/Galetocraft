package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.GuiaNaTela;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;

/**
 * Nos primeiros minutos, uma coisa por vez: enquanto o guia ensina a lutar e a capturar, o canto da tela é só dele. As metas do mod e as
 * receitas continuam valendo (estão no Galetário e no livro de receitas); só o aviso delas não aparece por cima do cartão.
 */
@Mixin(ToastManager.class)
abstract class ToastManagerMixin {
	@Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
	private void galetocraft$umaCoisaPorVez(Toast aviso, CallbackInfo ci) {
		if (GuiaNaTela.donoDoCanto() && (aviso instanceof RecipeToast
				|| aviso instanceof AdvancementToast a && ((AdvancementToastAcesso) a).galetocraft$meta().id().getNamespace().equals(GaletocraftMod.MOD_ID)))
			ci.cancel();
	}
}
