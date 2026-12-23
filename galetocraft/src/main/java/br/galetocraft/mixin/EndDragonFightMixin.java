package br.galetocraft.mixin;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.level.dimension.end.EndDragonFight;

/**
 * O Fim sem dragão: como não há quem vencer, o portal de volta já abre (e um portal das ilhas de fora aparece) quando o
 * jogo procuraria o dragão. Sem isso, quem entrasse no Fim ficaria preso lá.
 */
@Mixin(EndDragonFight.class)
abstract class EndDragonFightMixin {
	@Shadow
	private boolean dragonKilled;
	@Shadow
	private boolean previouslyKilled;
	@Shadow
	private UUID dragonUUID;

	@Shadow
	private void spawnExitPortal(boolean aberto) {}

	@Shadow
	private void spawnNewGateway() {}

	/** Mundo antigo com o dragão vivo: ele não existe mais, então o jogo volta a procurá-lo já. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void galetocraft$esqueceODragao(CallbackInfo ci) {
		if (!this.dragonKilled)
			this.dragonUUID = null;
	}

	/** A barra de vida do dragão nunca aparece, nem enquanto a ilha carrega. */
	@ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerBossEvent;setVisible(Z)V"))
	private boolean galetocraft$semBarra(boolean visivel) {
		return false;
	}

	@Inject(method = "findOrCreateDragon", at = @At("HEAD"), cancellable = true)
	private void galetocraft$portalAberto(CallbackInfo ci) {
		this.dragonKilled = true;
		this.previouslyKilled = true;
		this.spawnExitPortal(true);
		this.spawnNewGateway();
		ci.cancel();
	}

	@Inject(method = "tryRespawn", at = @At("HEAD"), cancellable = true)
	private void galetocraft$semVolta(CallbackInfo ci) {
		ci.cancel();
	}
}
