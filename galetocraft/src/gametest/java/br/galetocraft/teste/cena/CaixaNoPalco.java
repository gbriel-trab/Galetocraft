package br.galetocraft.teste.cena;

import br.galetocraft.registro.CaixaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionHand;

/** A Caixa de Galetos do lado de quem joga, para as cenas que mexem nela: a tela só abre, e o servidor só obedece, com o bloco por perto. */
@SuppressWarnings("UnstableApiUsage")
public final class CaixaNoPalco {
	private CaixaNoPalco() {}

	/** Põe o bloco ao lado da pessoa, fora do caminho das lutas, (se ainda não está lá) e devolve onde. */
	public static BlockPos por(Palco palco) {
		return palco.noServidor(p -> {
			final BlockPos onde = p.blockPosition().relative(p.getDirection().getClockWise(), 4);
			if (!p.level().getBlockState(onde).is(CaixaBlock.CAIXA)) {
				final BlockState e = CaixaBlock.CAIXA.defaultBlockState().setValue(CaixaBlock.FACING, Direction.NORTH);
				p.level().setBlockAndUpdate(onde, e);
				p.level().setBlockAndUpdate(onde.above(), e.setValue(CaixaBlock.HALF, DoubleBlockHalf.UPPER));
			}
			return onde;
		});
	}

	/** Toca no bloco, como a pessoa faria, e espera a tela. */
	public static void abrir(Palco palco) {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		final BlockPos onde = por(palco);
		palco.fazerNoServidor(p -> p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(onde), Direction.NORTH, onde, false)));
		if (!palco.esperarAte(40, () -> "TelaCaixa".equals(palco.tela())))
			throw new AssertionError("o bloco não abriu a Caixa: " + palco.tela());
	}
}
