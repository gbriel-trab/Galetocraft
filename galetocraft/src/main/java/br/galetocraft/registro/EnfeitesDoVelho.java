package br.galetocraft.registro;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** O que o velho do Fim dá para levar para casa: a roda riscada, que brilha no chão, e o manto de retalhos, que se pendura na parede. Não têm receita. */
public final class EnfeitesDoVelho {
	public static final Block RODA = ModBlocos.registrar("roda_riscada", Riscada::new, solto().sound(SoundType.CALCITE).lightLevel(e -> 6), ModBlocos.comDica("roda_riscada"));
	public static final Block MANTO = ModBlocos.registrar("manto_pendurado", Manto::new, solto().sound(SoundType.WOOL), ModBlocos.comDica("manto_pendurado"));

	private EnfeitesDoVelho() {}

	public static void registrar() {}

	/** Sai na mão, na hora, e ninguém tropeça nele. */
	private static BlockBehaviour.Properties solto() {
		return BlockBehaviour.Properties.of().strength(0.2f).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY);
	}

	/** O desenho passa um bloco para cada lado; quem mira acerta só o do meio. */
	static final class Riscada extends Block {
		private static final VoxelShape FORMA = box(0, 0, 0, 16, 1, 16);

		Riscada(Properties propriedades) {
			super(propriedades);
		}

		@Override
		protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
			return FORMA;
		}

		@Override
		protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
			return mundo.getBlockState(onde.below()).isFaceSturdy(mundo, onde.below(), Direction.UP);
		}

		@Override
		protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado, BlockPos posDoVizinho, BlockState vizinho,
				RandomSource sorte) {
			return lado == Direction.DOWN && !estado.canSurvive(mundo, onde) ? Blocks.AIR.defaultBlockState() : estado;
		}
	}

	/** Fica rente à parede, e o alto dele passa para o bloco de cima. */
	static final class Manto extends Block {
		private static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
		private static final Map<Direction, VoxelShape> FORMA = Shapes.rotateHorizontal(box(0, 6, 13, 16, 16, 16));

		Manto(Properties propriedades) {
			super(propriedades);
			registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			estados.add(FACING);
		}

		@Override
		protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
			return FORMA.get(estado.getValue(FACING));
		}

		/** Na parede em que clicaram ou, clicando no chão, na que estiver à frente de quem põe. */
		@Override
		public @Nullable BlockState getStateForPlacement(BlockPlaceContext onde) {
			for (Direction lado : onde.getNearestLookingDirections()) {
				final BlockState estado = lado.getAxis().isHorizontal() ? defaultBlockState().setValue(FACING, lado.getOpposite()) : null;
				if (estado != null && estado.canSurvive(onde.getLevel(), onde.getClickedPos()))
					return estado;
			}
			return null;
		}

		@Override
		protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
			final Direction frente = estado.getValue(FACING);
			final BlockPos parede = onde.relative(frente.getOpposite());
			return mundo.getBlockState(parede).isFaceSturdy(mundo, parede, frente);
		}

		@Override
		protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado, BlockPos posDoVizinho, BlockState vizinho,
				RandomSource sorte) {
			return lado == estado.getValue(FACING).getOpposite() && !estado.canSurvive(mundo, onde) ? Blocks.AIR.defaultBlockState() : estado;
		}

		@Override
		protected BlockState rotate(BlockState estado, Rotation giro) {
			return estado.setValue(FACING, giro.rotate(estado.getValue(FACING)));
		}

		@Override
		protected BlockState mirror(BlockState estado, Mirror espelho) {
			return estado.rotate(espelho.getRotation(estado.getValue(FACING)));
		}
	}
}
