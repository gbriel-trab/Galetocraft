package br.galetocraft.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.client.tela.MostraOMundo;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Uma tela que mostra o mundo pode afastar a câmera. O corpo de quem joga fica no lugar e não aparece, como em primeira pessoa. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private float getMaxZoom(float quanto) {
		throw new AssertionError();
	}

	@Shadow
	protected abstract void move(float frente, float cima, float lado);

	@Inject(method = "setup", at = @At("TAIL"))
	private void galetocraft$recua(Level mundo, Entity quem, boolean deFora, boolean deFrente, float tick, CallbackInfo ci) {
		if (deFora || !(Minecraft.getInstance().screen instanceof MostraOMundo tela))
			return;
		final float quanto = tela.recuo(tick);
		if (quanto > 0)
			move(-getMaxZoom(quanto), 0, 0);
	}
}
