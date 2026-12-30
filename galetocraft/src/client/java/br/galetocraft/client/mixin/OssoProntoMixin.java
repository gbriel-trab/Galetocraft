package br.galetocraft.client.mixin;

import br.galetocraft.client.OssoPronto;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

/** Os ossos dos nossos modelos desenham as faces que já estão prontas ({@link OssoPronto}). Os dos outros mods ficam como estão. */
@Mixin(value = CuboidGeoBone.class, remap = false)
abstract class OssoProntoMixin implements OssoPronto.Osso {
	@Shadow
	@Final
	public GeoCube[] cubes;
	@Unique
	private OssoPronto galetocraft$pronto;

	@Override
	public void galetocraft$preparar() {
		galetocraft$pronto = OssoPronto.de(cubes);
	}

	@Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
	private void galetocraft$desenhar(RenderPassInfo<?> passada, PoseStack pilha, VertexConsumer tinta, int luz, int overlay, int cor, CallbackInfo ci) {
		if (galetocraft$pronto == null)
			return;
		final GeoBone eu = (GeoBone) (Object) this;
		if (eu.frameSnapshot == null || !eu.frameSnapshot.isHidden())
			galetocraft$pronto.desenhar(pilha.last(), tinta, luz, overlay, cor);
		ci.cancel();
	}
}
