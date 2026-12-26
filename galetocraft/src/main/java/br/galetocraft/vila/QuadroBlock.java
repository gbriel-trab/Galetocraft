package br.galetocraft.vila;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * O quadro de pedidos do largo: três blocos de largura e dois de altura. O desenho e a memória ({@link QuadroMemoria}) ficam no de
 * baixo do meio; quebrado um, somem todos.
 */
public final class QuadroBlock extends BlocoDoTerreiro implements EntityBlock {
	public static QuadroBlock QUADRO;
	/** Da direita para a esquerda de quem olha para ele. */
	public static final IntegerProperty PARTE = IntegerProperty.create("parte", 0, 2);
	public static final BooleanProperty ALTO = BooleanProperty.create("alto");
	private static final Map<Direction, VoxelShape> FORMAS = Shapes.rotateHorizontal(box(0, 0, 5, 16, 16, 12));

	private QuadroBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(PARTE, 1).setValue(ALTO, false));
	}

	static void registrar() {
		QUADRO = ModBlocos.registrar("quadro_de_pedidos", QuadroBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.WOOD).sound(SoundType.WOOD)
				.lightLevel(s -> s.getValue(ALTO) && s.getValue(PARTE) == 1 ? 9 : 0));
		QuadroMemoria.TIPO = ModBlocos.memoria("quadro_de_pedidos", QuadroMemoria::new, QUADRO);
	}

	/** O bloco do meio, embaixo, a partir de qualquer um dos seis. */
	static BlockPos meio(BlockPos onde, BlockState estado) {
		return onde.relative(estado.getValue(FACING).getClockWise(), 1 - estado.getValue(PARTE)).below(estado.getValue(ALTO) ? 1 : 0);
	}

	/** Os seis blocos de um quadro com o meio de baixo aqui. */
	static List<BlockPos> seis(BlockPos meio, Direction frente) {
		return IntStream.range(0, 6).mapToObj(i -> meio.relative(frente.getClockWise(), i % 3 - 1).above(i / 3)).toList();
	}

	static void por(ServerLevel mundo, BlockPos meio, Direction frente) {
		final List<BlockPos> onde = seis(meio, frente);
		for (int i = 0; i < 6; i++)
			mundo.setBlock(onde.get(i), QUADRO.defaultBlockState().setValue(FACING, frente).setValue(PARTE, i % 3).setValue(ALTO, i >= 3), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(PARTE, ALTO);
	}

	/** Não cai se cavarem embaixo. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return true;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState estado, ServerLevel mundo, BlockPos onde, boolean empurrado) {
		super.affectNeighborsAfterRemoval(estado, mundo, onde, empurrado);
		for (BlockPos p : seis(meio(onde, estado), estado.getValue(FACING)))
			if (mundo.getBlockState(p).is(this))
				mundo.removeBlock(p, false);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(FACING));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer p && mundo.getBlockEntity(meio(onde, estado)) instanceof QuadroMemoria q)
			Quadro.abrir(p, q, null);
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return estado.getValue(PARTE) == 1 && !estado.getValue(ALTO) ? new QuadroMemoria(onde, estado) : null;
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		return mundo instanceof ServerLevel && tipo == QuadroMemoria.TIPO ? (m, onde, e, memoria) -> ((QuadroMemoria) memoria).tick((ServerLevel) m) : null;
	}
}
