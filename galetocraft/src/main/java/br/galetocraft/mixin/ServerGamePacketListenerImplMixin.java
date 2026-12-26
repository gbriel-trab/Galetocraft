package br.galetocraft.mixin;

import br.galetocraft.corrida.Corrida;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O computador de quem monta manda um passo da montaria por tique dele: é por esses passos que a corrida conta o tempo. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleMoveVehicle", at = @At("RETURN"))
	private void galetocraft$passo(ServerboundMoveVehiclePacket passo, CallbackInfo info) {
		Corrida.andou(player);
	}
}
