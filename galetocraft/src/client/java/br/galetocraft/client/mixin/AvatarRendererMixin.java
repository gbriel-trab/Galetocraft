package br.galetocraft.client.mixin;

import br.galetocraft.client.captura.BracoDaPena;
import br.galetocraft.client.casa.GaletoNoColo;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quem o jogador leva debaixo do braço, em quem ele monta e para onde a Pena dele aponta entram no estado do desenho dele. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void galetocraft$colo(Avatar pessoa, AvatarRenderState estado, float parcial, CallbackInfo ci) {
		GaletoNoColo.anotar(pessoa, estado, parcial);
		BracoDaPena.anotar(pessoa, estado, parcial);
	}
}
