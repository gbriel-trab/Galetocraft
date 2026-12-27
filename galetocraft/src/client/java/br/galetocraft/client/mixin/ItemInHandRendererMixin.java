package br.galetocraft.client.mixin;

import br.galetocraft.client.captura.BracoDaPena;
import br.galetocraft.client.captura.FeixeDaPena;
import br.galetocraft.client.casa.GaletoNoColo;
import br.galetocraft.client.foto.Visor;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Em primeira pessoa, o galeto do braço é desenhado junto das mãos, e a Pena sente o feixe. Com a máquina do fotógrafo no olho, não se veem as mãos. */
@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
	@Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
	private void galetocraft$visor(float parcial, PoseStack pose, SubmitNodeCollector fila, LocalPlayer jogador, int luz, CallbackInfo ci) {
		if (Visor.aberto())
			ci.cancel();
	}

	@Inject(method = "renderHandsWithItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures()V"))
	private void galetocraft$colo(float parcial, PoseStack pose, SubmitNodeCollector fila, LocalPlayer jogador, int luz, CallbackInfo ci) {
		GaletoNoColo.primeiraPessoa(jogador, parcial, pose, fila, luz);
	}

	@Inject(method = "renderHandsWithItems", at = @At("TAIL"))
	private void galetocraft$rubi(float parcial, PoseStack pose, SubmitNodeCollector fila, LocalPlayer jogador, int luz, CallbackInfo ci) {
		FeixeDaPena.pedraNaMinhaMao(jogador);
	}

	@Inject(method = "renderItem", at = @At("HEAD"))
	private void galetocraft$pena(LivingEntity quem, ItemStack pilha, ItemDisplayContext jeito, PoseStack pose, SubmitNodeCollector fila, int luz, CallbackInfo ci) {
		BracoDaPena.naMinhaMao(quem, pilha, jeito, pose);
	}
}
