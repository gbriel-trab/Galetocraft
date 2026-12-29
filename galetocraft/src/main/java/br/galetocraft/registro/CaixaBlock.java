package br.galetocraft.registro;

import br.galetocraft.captura.Caixas;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * A Caixa de Galetos: um armário-galinheiro com a janelinha acesa. É por ela, e só por ela, que se troca quem anda no Bando e quem fica
 * guardado. Todas abrem as mesmas caixas: pode-se ter uma em cada base.
 *
 * <p>O desenho sai de {@code ferramentas/gerar_curador.py}.
 */
public final class CaixaBlock extends BlocoAlto {
	public static CaixaBlock CAIXA;

	private CaixaBlock(Properties propriedades) {
		super(propriedades, Shapes.or(box(0, 0, 1, 16, 2, 15), box(1, 2, 1, 15, 16, 14)), Shapes.or(box(1, 0, 1, 15, 9, 14), box(0, 8, 0, 16, 13, 16)));
	}

	public static void registrar() {
		CAIXA = ModBlocos.registrar("caixa", CaixaBlock::new, propriedades().mapColor(MapColor.WOOD).sound(SoundType.WOOD).lightLevel(e -> 7), ModBlocos.comDica("caixa"));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem.isSecondaryUseActive())
			return InteractionResult.PASS;
		if (quem instanceof ServerPlayer p && !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p)) {
			mundo.playSound(null, onde, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.6f, 1.2f);
			Caixas.abrir(p, estado.getValue(HALF) == DoubleBlockHalf.LOWER ? onde : onde.below());
		}
		return InteractionResult.SUCCESS;
	}
}
