package br.galetocraft.corrida;

import java.util.List;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A porteira de corrida: no mundo é só a chapa de pisar. O arco de seis blocos em cima dela é desenho
 * ({@code client/corrida/PorteiraRenderer}), sem corpo: ninguém bate no mastro. O número, a cor e a pista estão em {@link Pistas}.
 *
 * <p>O desenho sai de {@code ferramentas/gerar_porteira.py}.
 */
public final class PorteiraBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
	public static PorteiraBlock PORTEIRA;
	public static final IntegerProperty GIRO = BlockStateProperties.ROTATION_16;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final VoxelShape CHAPA = Block.box(1, 0, 1, 15, 1, 15);

	private PorteiraBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(GIRO, 0).setValue(WATERLOGGED, false));
	}

	static void registrar() {
		PORTEIRA = ModBlocos.registrar("porteira_de_corrida", PorteiraBlock::new,
				Properties.of().strength(1, 3).noOcclusion().pushReaction(PushReaction.BLOCK).mapColor(MapColor.WOOD).sound(SoundType.WOOD), ModBlocos.comDica("porteira_de_corrida"));
		PorteiraMemoria.TIPO = ModBlocos.memoria("porteira_de_corrida", PorteiraMemoria::new, PORTEIRA);
	}

	/** Olha para quem a pôs. Longe demais da anterior, colada em outra ou com a pista cheia, ela não entra (e a pessoa fica sabendo por quê). */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext onde) {
		final BlockPos p = onde.getClickedPos();
		final BlockState estado = defaultBlockState().setValue(GIRO, RotationSegment.convertToSegment(onde.getRotation() + 180)).setValue(WATERLOGGED, onde.getLevel().getFluidState(p).is(Fluids.WATER));
		return !estado.canSurvive(onde.getLevel(), p) || onde.getPlayer() instanceof ServerPlayer quem && !Corrida.podePor(quem, p) ? null : estado;
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		if (quem instanceof ServerPlayer p)
			Corrida.posta(p, onde, estado.getValue(GIRO));
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState estado, ServerLevel mundo, BlockPos onde, boolean empurrado) {
		super.affectNeighborsAfterRemoval(estado, mundo, onde, empurrado);
		Corrida.tirada(mundo, onde);
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return BlocoDoTerreiro.chaoFirme(mundo, onde.below());
	}

	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado, BlockPos doVizinho, BlockState vizinho,
			RandomSource sorte) {
		if (estado.getValue(WATERLOGGED))
			agenda.scheduleTick(onde, Fluids.WATER, Fluids.WATER.getTickDelay(mundo));
		return lado == Direction.DOWN && !estado.canSurvive(mundo, onde) ? Blocks.AIR.defaultBlockState() : estado;
	}

	/** Um corante muda a cor do pano. */
	@Override
	protected InteractionResult useItemOn(ItemStack item, BlockState estado, Level mundo, BlockPos onde, Player quem, InteractionHand mao, BlockHitResult mira) {
		if (!(item.getItem() instanceof DyeItem tinta) || !quem.mayBuild())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		final DyeColor cor = tinta.getDyeColor();
		if (!(quem instanceof ServerPlayer p))
			return mundo.getBlockEntity(onde) instanceof PorteiraMemoria m && m.cor() == cor ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.SUCCESS;
		if (!Corrida.pintar(p.level(), onde, cor))
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		item.consume(1, p);
		mundo.playSound(null, onde, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem.isSecondaryUseActive())
			return InteractionResult.PASS;
		if (quem instanceof ServerPlayer p)
			Corrida.clicou(p, onde);
		return InteractionResult.SUCCESS;
	}

	/** As da vila são de todo mundo: custam a sair e não vão para casa com ninguém. */
	@Override
	protected float getDestroyProgress(BlockState estado, Player quem, BlockGetter mundo, BlockPos onde) {
		return super.getDestroyProgress(estado, quem, mundo, onde) * (daVila(mundo.getBlockEntity(onde)) ? 0.02f : 1);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState estado, LootParams.Builder como) {
		return daVila(como.getOptionalParameter(LootContextParams.BLOCK_ENTITY)) ? List.of() : super.getDrops(estado, como);
	}

	private static boolean daVila(@Nullable BlockEntity e) {
		return e instanceof PorteiraMemoria m && m.daVila();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		estados.add(GIRO, WATERLOGGED);
	}

	@Override
	protected FluidState getFluidState(BlockState estado) {
		return estado.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(estado);
	}

	@Override
	protected BlockState rotate(BlockState estado, Rotation giro) {
		return estado.setValue(GIRO, giro.rotate(estado.getValue(GIRO), 16));
	}

	@Override
	protected BlockState mirror(BlockState estado, Mirror espelho) {
		return estado.setValue(GIRO, espelho.mirror(estado.getValue(GIRO), 16));
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return CHAPA;
	}

	/** Todo mundo anda por cima dela. */
	@Override
	protected boolean isPathfindable(BlockState estado, PathComputationType tipo) {
		return tipo == PathComputationType.LAND;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new PorteiraMemoria(onde, estado);
	}
}
