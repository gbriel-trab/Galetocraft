package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import br.galetocraft.registro.BlocoAlto;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Num {@link BlocoAlto} só a metade de baixo guarda coisas. Quando ele nasce com o terreno (o poleiro de uma vila), o Minecraft
 * reserva lugar para as duas e depois reclama, no registro do jogo, da que não veio.
 */
@Mixin(WorldGenRegion.class)
abstract class WorldGenRegionMixin {
	@ModifyExpressionValue(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z", ordinal = 0))
	private boolean galetocraft$soAMetadeDeBaixo(boolean guarda, BlockPos onde, BlockState estado) {
		return guarda && !(estado.getBlock() instanceof BlocoAlto && estado.getValue(BlocoAlto.HALF) == DoubleBlockHalf.UPPER);
	}
}
