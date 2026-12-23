package br.galetocraft.mixin;

import br.galetocraft.casa.ColoEMontaria;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * O clique no chão que põe o galeto do braço ali. Só depois de o bloco responder que o clique não era com ele: a porta, o baú e
 * a alavanca continuam vindo primeiro.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
	@ModifyReturnValue(method = "useItemOn", at = @At("RETURN"))
	private InteractionResult galetocraft$desceDoBraco(InteractionResult resposta, ServerPlayer jogador, Level mundo, ItemStack item, InteractionHand mao,
			BlockHitResult onde) {
		return !resposta.consumesAction() && ColoEMontaria.clicouNoBloco(jogador, mao, onde) ? InteractionResult.SUCCESS : resposta;
	}
}
