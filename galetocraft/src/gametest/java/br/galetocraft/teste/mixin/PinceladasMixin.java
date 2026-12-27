package br.galetocraft.teste.mixin;

import java.util.List;

import br.galetocraft.teste.Pinceladas;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.ScreenArea;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Só nos testes: conta o que se pinta na interface e quantas vezes o Minecraft confere uma pincelada contra outra. */
@Mixin(GuiRenderState.class)
abstract class PinceladasMixin {
	@Inject(method = "findAppropriateNode", at = @At("HEAD"))
	private void galetocraft$mais(ScreenArea area, CallbackInfoReturnable<Boolean> cir) {
		Pinceladas.mais();
	}

	@Inject(method = "hasIntersection", at = @At("HEAD"))
	private void galetocraft$conferiu(ScreenRectangle onde, @Nullable List<? extends ScreenArea> lista, CallbackInfoReturnable<Boolean> cir) {
		if (lista != null)
			Pinceladas.conferiu(lista.size());
	}

	@Inject(method = "reset", at = @At("HEAD"))
	private void galetocraft$quadro(CallbackInfo ci) {
		Pinceladas.quadro();
	}
}
