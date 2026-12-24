package br.galetocraft.client.mixin;

import br.galetocraft.client.captura.PedraDaPena;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Anota onde está a pedra da Pena na mão de cada jogador visto de fora: o feixe da captura sai dela. */
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void galetocraft$pedra(ArmedEntityRenderState estado, ItemStackRenderState item, ItemStack pilha, HumanoidArm braco, PoseStack pose, SubmitNodeCollector fila, int luz, CallbackInfo ci) {
		if (estado instanceof AvatarRenderState pessoa)
			PedraDaPena.anotar(pessoa.id, pilha, braco, pose);
	}
}
