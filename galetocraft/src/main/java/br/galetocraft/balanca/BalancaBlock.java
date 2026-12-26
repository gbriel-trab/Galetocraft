package br.galetocraft.balanca;

import java.util.List;
import java.util.Map;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A balança de galeto: o estrado em que ele sobe e, à direita de quem olha, a coluna com o quadrinho e o mostrador. O desenho e a memória
 * ({@link BalancaMemoria}) ficam no estrado; quebrada uma parte, cai inteira e larga um item só. O que se faz nela está em {@link Balanca}.
 *
 * <p>O desenho sai de {@code ferramentas/gerar_balanca.py}.
 */
public final class BalancaBlock extends BlocoDoTerreiro implements EntityBlock {
	public static BalancaBlock BALANCA;
	/** 0 é o estrado, 1 a coluna e 2 o mostrador, em cima dela. */
	public static final IntegerProperty PARTE = IntegerProperty.create("parte", 0, 2);
	/** Em que altura do estrado se pisa, com a balança vazia e com ela no fundo, em blocos. */
	public static final double TAMPO = 6 / 16.0, AFUNDA = 2 / 16.0;
	/** O estrado; a sapata com a coluna e o quadrinho; o resto do quadrinho e o mostrador. */
	private static final List<Map<Direction, VoxelShape>> FORMAS = List.of(Shapes.rotateHorizontal(Shapes.or(box(0, 0, 0, 16, 2, 16), box(2, 2, 2, 14, 5, 14), box(1, 5, 1, 15, 6, 15))),
			Shapes.rotateHorizontal(Shapes.or(box(2, 0, 2, 14, 2, 14), box(5, 2, 6, 11, 16, 10), box(1, 6, 5, 15, 15, 6))),
			Shapes.rotateHorizontal(Shapes.or(box(1.5, 0, 6, 14.5, 13, 10), box(5, 13, 7, 11, 15.5, 9))));

	private BalancaBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(PARTE, 0));
	}

	static void registrar() {
		BALANCA = ModBlocos.registrar("balanca", BalancaBlock::new, propriedades().mapColor(MapColor.TERRACOTTA_RED).sound(SoundType.WOOD), ModBlocos.comDica("balanca"));
		BalancaMemoria.TIPO = ModBlocos.memoria("balanca", BalancaMemoria::new, BALANCA);
	}

	/** O estrado da balança de que esta parte é. */
	public static BlockPos estrado(BlockPos onde, BlockState estado) {
		final int parte = estado.getValue(PARTE);
		return parte == 0 ? onde : onde.relative(estado.getValue(FACING).getClockWise()).below(parte - 1);
	}

	/** O bloco da coluna, para quem tem o estrado aqui e a frente para lá. */
	public static BlockPos coluna(BlockPos estrado, Direction frente) {
		return estrado.relative(frente.getCounterClockWise());
	}

	private static BlockPos parte(BlockPos estrado, Direction frente, int parte) {
		return parte == 0 ? estrado : coluna(estrado, frente).above(parte - 1);
	}

	/** Põe as três partes no mundo. */
	public static void por(Level mundo, BlockPos estrado, Direction frente) {
		for (int i = 0; i < 3; i++) {
			final BlockPos p = parte(estrado, frente, i);
			mundo.setBlock(p, BALANCA.defaultBlockState().setValue(FACING, frente).setValue(PARTE, i).setValue(WATERLOGGED, mundo.getFluidState(p).is(Fluids.WATER)), UPDATE_ALL | UPDATE_KNOWN_SHAPE);
		}
	}

	private static boolean livre(BlockPlaceContext onde, BlockPos p) {
		return onde.getLevel().isInWorldBounds(p) && onde.getLevel().getBlockState(p).canBeReplaced(onde);
	}

	/** O estrado vai onde se clicou, e a coluna ao lado: só entra com lugar para as duas. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext onde) {
		final BlockState estado = super.getStateForPlacement(onde);
		final BlockPos coluna = coluna(onde.getClickedPos(), estado.getValue(FACING));
		return livre(onde, coluna) && livre(onde, coluna.above()) && estado.setValue(PARTE, 1).canSurvive(onde.getLevel(), coluna) ? estado : null;
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		if (!mundo.isClientSide())
			por(mundo, onde, estado.getValue(FACING));
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return estado.getValue(PARTE) == 2 || super.canSurvive(estado, mundo, onde);
	}

	/** Uma parte não fica sem a vizinha. */
	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado, BlockPos doVizinho, BlockState vizinho,
			RandomSource sorte) {
		final Direction frente = estado.getValue(FACING);
		final BlockPos estrado = estrado(onde, estado);
		for (int i = 0; i < 3; i++)
			if (i != estado.getValue(PARTE) && parte(estrado, frente, i).equals(doVizinho) && !(vizinho.is(this) && vizinho.getValue(PARTE) == i && vizinho.getValue(FACING) == frente))
				return Blocks.AIR.defaultBlockState();
		return super.updateShape(estado, mundo, agenda, onde, lado, doVizinho, vizinho, sorte);
	}

	/** O item é do estrado. No criativo nada cai: quem quebra a coluna tira o estrado junto, sem deixar o item. */
	@Override
	public BlockState playerWillDestroy(Level mundo, BlockPos onde, BlockState estado, Player quem) {
		final BlockPos estrado = estrado(onde, estado);
		if (!mundo.isClientSide() && quem.preventsBlockDrops() && !estrado.equals(onde) && mundo.getBlockState(estrado).is(this))
			mundo.setBlock(estrado, mundo.getFluidState(estrado).createLegacyBlock(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
		return super.playerWillDestroy(mundo, onde, estado, quem);
	}

	/** A da vila é de todo mundo: tão dura quanto as outras coisas do largo, e não se leva para casa. */
	@Override
	protected float getDestroyProgress(BlockState estado, Player quem, BlockGetter mundo, BlockPos onde) {
		return super.getDestroyProgress(estado, quem, mundo, onde) * (daVila(mundo.getBlockEntity(estrado(onde, estado))) ? 0.04f : 1);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState estado, LootParams.Builder como) {
		return daVila(como.getOptionalParameter(LootContextParams.BLOCK_ENTITY)) ? List.of() : super.getDrops(estado, como);
	}

	private static boolean daVila(@Nullable BlockEntity e) {
		return e instanceof BalancaMemoria m && m.praca() != null;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState estado, ServerLevel mundo, BlockPos onde, boolean empurrado) {
		super.affectNeighborsAfterRemoval(estado, mundo, onde, empurrado);
		Balanca.tirada(mundo, estrado(onde, estado));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem.isSecondaryUseActive())
			return InteractionResult.PASS;
		if (quem instanceof ServerPlayer p)
			Balanca.clicou(p, estrado(onde, estado));
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(PARTE);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(PARTE)).get(estado.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return estado.getValue(PARTE) == 0 ? new BalancaMemoria(onde, estado) : null;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		return mundo.isClientSide() && tipo == BalancaMemoria.TIPO ? (m, onde, e, memoria) -> ((BalancaMemoria) memoria).estalar() : null;
	}
}
