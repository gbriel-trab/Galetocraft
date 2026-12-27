package br.galetocraft.vila;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.jspecify.annotations.Nullable;

/**
 * O ladrilho do galo, no chão de um lugar sem porta: a praça, o pomar, o terreiro. O grande é o do meio da praça, e o desenho
 * dele cobre os oito blocos em volta.
 */
public final class LadrilhoBlock extends LugarBlock {
	static LadrilhoBlock LADRILHO;
	public static final BooleanProperty GRANDE = BooleanProperty.create("grande");

	LadrilhoBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(GRANDE, false));
	}

	static Properties jeito() {
		return daVila(Properties.of()).mapColor(MapColor.STONE).sound(SoundType.STONE).pushReaction(PushReaction.BLOCK);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(GRANDE);
	}

	/** É chão: água não entra nele. */
	@Override
	public boolean canPlaceLiquid(@Nullable LivingEntity quem, BlockGetter mundo, BlockPos onde, BlockState estado, Fluid liquido) {
		return false;
	}
}
