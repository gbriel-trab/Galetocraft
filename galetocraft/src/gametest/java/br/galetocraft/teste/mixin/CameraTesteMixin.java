package br.galetocraft.teste.mixin;

import br.galetocraft.teste.cena.Olhar;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Deixa a cena de teste dar a volta no jogador com a câmera de terceira pessoa, sem virar o jogador. */
@Mixin(Camera.class)
abstract class CameraTesteMixin {
	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float galetocraft$volta(float giro) {
		return giro + Olhar.volta;
	}

	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float galetocraft$altura(float inclinacao) {
		return inclinacao + Olhar.altura;
	}
}
