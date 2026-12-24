package br.galetocraft.client.mixin;

import br.galetocraft.client.captura.BracoDaPena;
import br.galetocraft.client.casa.GaletoNoColo;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O braço que segura o galeto, as pernas de quem monta num dos grandes e o braço que aponta a Pena. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void galetocraft$colo(AvatarRenderState estado, CallbackInfo ci) {
		GaletoNoColo.posar((PlayerModel) (Object) this, estado);
		BracoDaPena.posar((PlayerModel) (Object) this, estado);
	}
}
