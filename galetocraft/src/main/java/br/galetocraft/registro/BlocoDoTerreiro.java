package br.galetocraft.registro;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * O que os blocos de enfeite do terreiro têm em comum: viram para quem põe, guardam a água do lugar e caem quando tiram o chão.
 *
 * <p>As medidas de cada bloco são escritas com ele <b>virado para o norte</b> (a frente em z = 0), em blocos, a partir do canto de
 * menor x, y e z. {@link #virar} leva um ponto desses para o lado em que o bloco está de verdade.
 */
public abstract class BlocoDoTerreiro extends Block implements SimpleWaterloggedBlock {
	/** Para onde olha a frente do bloco. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	protected BlocoDoTerreiro(BlockBehaviour.Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
	}

	/** Dureza de madeira, não tapa a luz, não é empurrado por pistão e a água corrente não leva. */
	protected static BlockBehaviour.Properties propriedades() {
		return BlockBehaviour.Properties.of().strength(2, 3).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK);
	}

	/** Um ponto medido com o bloco virado para o norte, no lugar em que ele fica com a frente para {@code frente}. */
	public static Vec3 virar(Vec3 ponto, Direction frente) {
		final double x = ponto.x - 0.5, z = ponto.z - 0.5;
		return switch (frente) {
			case EAST -> new Vec3(0.5 - z, ponto.y, 0.5 + x);
			case SOUTH -> new Vec3(0.5 - x, ponto.y, 0.5 - z);
			case WEST -> new Vec3(0.5 + z, ponto.y, 0.5 - x);
			default -> ponto;
		};
	}

	/**
	 * A parte do desenho que segura quem encosta: só a que está dentro do próprio bloco. O que sobra para fora (as varas, os braços)
	 * aparece na mira, mas não prende quem passa ao lado.
	 */
	protected static Map<Direction, VoxelShape> colisao(VoxelShape desenho) {
		return Shapes.rotateHorizontal(Shapes.join(desenho, Shapes.block(), BooleanOp.AND));
	}

	/** Chão que aguenta: face de cima inteira, ou o caminho e a terra arada (que viram terra debaixo do bloco). */
	private static boolean chaoFirme(LevelReader mundo, BlockPos chao) {
		final BlockState estado = mundo.getBlockState(chao);
		return estado.isFaceSturdy(mundo, chao, Direction.UP) || estado.is(Blocks.DIRT_PATH) || estado.is(Blocks.FARMLAND);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		estados.add(FACING, WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext onde) {
		return defaultBlockState().setValue(FACING, onde.getHorizontalDirection().getOpposite())
				.setValue(WATERLOGGED, onde.getLevel().getFluidState(onde.getClickedPos()).is(Fluids.WATER));
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return chaoFirme(mundo, onde.below());
	}

	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado,
			BlockPos posDoVizinho, BlockState vizinho, RandomSource sorte) {
		if (estado.getValue(WATERLOGGED))
			agenda.scheduleTick(onde, Fluids.WATER, Fluids.WATER.getTickDelay(mundo));
		return lado == Direction.DOWN && !estado.canSurvive(mundo, onde) ? Blocks.AIR.defaultBlockState() : estado;
	}

	@Override
	protected FluidState getFluidState(BlockState estado) {
		return estado.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(estado);
	}

	@Override
	protected BlockState rotate(BlockState estado, Rotation giro) {
		return estado.setValue(FACING, giro.rotate(estado.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState estado, Mirror espelho) {
		return estado.rotate(espelho.getRotation(estado.getValue(FACING)));
	}

	/** Os bichos dão a volta em vez de tentar atravessar. */
	@Override
	protected boolean isPathfindable(BlockState estado, PathComputationType tipo) {
		return false;
	}
}
