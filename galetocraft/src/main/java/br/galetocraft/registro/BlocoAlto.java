package br.galetocraft.registro;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Bloco do terreiro com dois andares, como a porta: só entra com os dois espaços livres, e uma metade não fica sem a outra. O item
 * cai uma vez só, da metade de baixo (a tabela de queda pergunta {@code half=lower}).
 */
public abstract class BlocoAlto extends BlocoDoTerreiro {
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

	private final Map<DoubleBlockHalf, Map<Direction, VoxelShape>> formas;
	private final Map<DoubleBlockHalf, Map<Direction, VoxelShape>> colisoes;

	/** @param baixo e {@code cima}: o desenho de cada metade virado para o norte, cada uma contada do próprio chão */
	protected BlocoAlto(BlockBehaviour.Properties propriedades, VoxelShape baixo, VoxelShape cima) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
		formas = Map.of(DoubleBlockHalf.LOWER, Shapes.rotateHorizontal(baixo), DoubleBlockHalf.UPPER, Shapes.rotateHorizontal(cima));
		colisoes = Map.of(DoubleBlockHalf.LOWER, colisao(baixo), DoubleBlockHalf.UPPER, colisao(cima));
	}

	private boolean outraMetade(BlockState estado, BlockState outro) {
		return outro.is(this) && outro.getValue(HALF) != estado.getValue(HALF);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(HALF);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return formas.get(estado.getValue(HALF)).get(estado.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return colisoes.get(estado.getValue(HALF)).get(estado.getValue(FACING));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext onde) {
		final BlockPos pos = onde.getClickedPos();
		final boolean cabe = pos.getY() < onde.getLevel().getMaxY() && onde.getLevel().getBlockState(pos.above()).canBeReplaced(onde);
		return cabe ? super.getStateForPlacement(onde) : null;
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		final BlockPos cima = onde.above();
		mundo.setBlock(cima, estado.setValue(HALF, DoubleBlockHalf.UPPER).setValue(WATERLOGGED, mundo.getFluidState(cima).is(Fluids.WATER)), UPDATE_ALL);
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return estado.getValue(HALF) == DoubleBlockHalf.LOWER ? super.canSurvive(estado, mundo, onde) : outraMetade(estado, mundo.getBlockState(onde.below()));
	}

	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado,
			BlockPos posDoVizinho, BlockState vizinho, RandomSource sorte) {
		if (lado == estado.getValue(HALF).getDirectionToOther() && !outraMetade(estado, vizinho))
			return Blocks.AIR.defaultBlockState();
		return super.updateShape(estado, mundo, agenda, onde, lado, posDoVizinho, vizinho, sorte);
	}

	/** No criativo nada cai: quem quebra a metade de cima leva a de baixo junto, sem deixar o item. */
	@Override
	public BlockState playerWillDestroy(Level mundo, BlockPos onde, BlockState estado, Player quem) {
		final BlockPos baixo = onde.below();
		if (!mundo.isClientSide() && quem.preventsBlockDrops() && estado.getValue(HALF) == DoubleBlockHalf.UPPER && outraMetade(estado, mundo.getBlockState(baixo)))
			mundo.setBlock(baixo, mundo.getFluidState(baixo).createLegacyBlock(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
		return super.playerWillDestroy(mundo, onde, estado, quem);
	}
}
