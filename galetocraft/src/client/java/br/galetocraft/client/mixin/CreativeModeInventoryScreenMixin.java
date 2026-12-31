package br.galetocraft.client.mixin;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.registro.AbaDoMod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** As orelhas das abas do mod são de madeira, como a janela delas. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin {
	@Shadow
	private static CreativeModeTab selectedTab;

	@WrapOperation(method = "renderTabButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void deMadeira(GuiGraphics g, RenderPipeline tinta, Identifier figura, int x, int y, int w, int h, Operation<Void> original, @Local(argsOnly = true) CreativeModeTab aba) {
		original.call(g, tinta, AbaDoMod.ehDoMod(aba) && aba.column() < 5
				? GaletocraftMod.id("aba/" + (aba.row() == CreativeModeTab.Row.TOP ? "cima" : "baixo") + (aba == selectedTab ? "_aberta_" : "_") + (aba.column() + 1)) : figura, x, y, w, h);
	}
}
