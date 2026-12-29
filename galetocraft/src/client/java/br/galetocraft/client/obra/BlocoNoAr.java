package br.galetocraft.client.obra;

import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;

/**
 * Um bloco solto no ar: a árvore que tomba, a tábua que voa até a casa. O lado dele que está virado para uma parede ou para o chão pegaria
 * a luz de dentro da pedra, e sairia preto; aqui nenhum lado é mais escuro que o lugar em que o bloco está.
 */
public final class BlocoNoAr extends MovingBlockRenderState {
	@Override
	public int getBrightness(LightLayer luz, BlockPos p) {
		return Math.max(super.getBrightness(luz, p), Math.max(level.getBrightness(luz, blockPos), level.getBrightness(luz, blockPos.above())));
	}
}
