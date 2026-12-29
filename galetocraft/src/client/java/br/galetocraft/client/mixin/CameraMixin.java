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
import net.minecraft.world.phys.Vec3;

/** Uma tela que mostra o mundo pode afastar a câmera, ou ter a dela. O corpo de quem joga fica no lugar e não aparece, como em primeira pessoa. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private boolean detached;

	@Shadow
	private float getMaxZoom(float quanto) {
		throw new AssertionError();
	}

	@Shadow
	protected abstract void move(float frente, float cima, float lado);

	@Shadow
	protected abstract void setRotation(float giro, float desce);

	@Shadow
	protected abstract void setPosition(Vec3 onde);

	@Inject(method = "setup", at = @At("TAIL"))
	private void galetocraft$recua(Level mundo, Entity quem, boolean deFora, boolean deFrente, float tick, CallbackInfo ci) {
		if (deFora || !(Minecraft.getInstance().screen instanceof MostraOMundo tela))
			return;
		final MostraOMundo.Camara dela = tela.camara(tick);
		if (dela != null) {
			setRotation(dela.giro(), dela.desce());
			setPosition(dela.onde());
			if (dela.deFora())
				detached = true;
			return;
		}
		final float quanto = tela.recuo(tick);
		if (quanto > 0)
			move(-getMaxZoom(quanto), 0, 0);
	}
}
