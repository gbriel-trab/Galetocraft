package br.galetocraft.teste.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.teste.Ouvido;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.phys.Vec3;

/** Só nos testes: guarda os sons que o servidor manda ({@link Ouvido}). */
@Mixin(ClientPacketListener.class)
abstract class OuvidoMixin {
	@Inject(method = "handleSoundEvent", at = @At("TAIL"))
	private void galetocraft$ouvir(ClientboundSoundPacket som, CallbackInfo ci) {
		Ouvido.SONS.add(new Ouvido.Som(som.getSound().value().location().getPath(), new Vec3(som.getX(), som.getY(), som.getZ()),
				Minecraft.getInstance().level.getGameTime(), som.getVolume(), som.getPitch()));
	}
}
