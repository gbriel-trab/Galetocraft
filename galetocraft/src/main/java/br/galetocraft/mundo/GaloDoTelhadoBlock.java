package br.galetocraft.mundo;

import java.util.EnumMap;
import java.util.Map;

import br.galetocraft.mundo.GaloDoTelhadoRegras.Apoio;
import br.galetocraft.registro.BlocoAlto;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * O galo de ferro do telhado: um cata-vento que aponta para o lugar mais perto de um Mestre que falta a quem o pôs
 * ({@link GaloDoTelhado}). Fica em cima de telhado, laje, escada, cerca ou muro.
 *
 * <p>O bloco guarda só o pé e a rosa dos ventos; o galo que gira é desenhado à parte (client/mundo/GaloDoTelhadoRenderer).
 */
public final class GaloDoTelhadoBlock extends BlocoAlto implements EntityBlock {
	public static final EnumProperty<Apoio> APOIO = EnumProperty.create("apoio", Apoio.class);

	/** O pé, a haste com a rosa dos ventos, e o meio do galo: o rabo e a seta rodam, então não entram na mira. */
	private static final VoxelShape BAIXO = Shapes.or(box(5, 0, 5, 11, 2, 11), box(7, 2, 7, 9, 12, 9), box(1.5, 7.5, 7, 14.5, 9.5, 9), box(7, 7.5, 1.5, 9, 9.5, 14.5), box(6, 11, 6, 10, 16, 10)),
			CIMA = box(4, 0, 4, 12, 15, 12), HASTE = box(7, 0, 7, 9, 16, 9), HASTE_DE_CIMA = box(7, 0, 7, 9, 13, 9);

	private static final Map<Apoio, Map<DoubleBlockHalf, VoxelShape>> FORMAS = new EnumMap<>(Apoio.class);
	static {
		for (Apoio a : Apoio.values()) {
			final double y = a == Apoio.BAIXO ? -0.5 : 0;
			final VoxelShape baixo = a == Apoio.DEGRAU ? Shapes.or(BAIXO, box(5, -8, 5, 11, -6, 11), box(7, -6, 7, 9, 0, 9)) : BAIXO.move(0, y, 0);
			FORMAS.put(a, Map.of(DoubleBlockHalf.LOWER, baixo, DoubleBlockHalf.UPPER, CIMA.move(0, y, 0)));
		}
	}

	GaloDoTelhadoBlock(Properties propriedades) {
		super(propriedades, BAIXO, CIMA);
		registerDefaultState(defaultBlockState().setValue(APOIO, Apoio.CHEIO));
	}

	/** Leve como lanterna: sai na mão, mas a picareta tira mais depressa. */
	static Properties doMetal() {
		return propriedades();
	}

	private static @Nullable Apoio apoio(LevelReader mundo, BlockPos embaixo) {
		return GaloDoTelhadoRegras.apoio(mundo.getBlockState(embaixo).getShape(mundo, embaixo));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(APOIO);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(APOIO)).get(estado.getValue(HALF));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return estado.getValue(HALF) == DoubleBlockHalf.LOWER ? HASTE : HASTE_DE_CIMA;
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext onde) {
		final BlockState estado = super.getStateForPlacement(onde);
		final Apoio apoio = apoio(onde.getLevel(), onde.getClickedPos().below());
		return estado == null || apoio == null ? null : estado.setValue(APOIO, apoio);
	}

	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return estado.getValue(HALF) == DoubleBlockHalf.LOWER ? apoio(mundo, onde.below()) != null : super.canSurvive(estado, mundo, onde);
	}

	/** Trocaram o que está embaixo por outra coisa que também segura: o pé se ajeita. */
	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado,
			BlockPos posDoVizinho, BlockState vizinho, RandomSource sorte) {
		final BlockState novo = super.updateShape(estado, mundo, agenda, onde, lado, posDoVizinho, vizinho, sorte);
		if (lado != Direction.DOWN || !novo.is(this))
			return novo;
		final Apoio apoio = novo.getValue(HALF) == DoubleBlockHalf.UPPER ? vizinho.getValue(APOIO) : apoio(mundo, posDoVizinho);
		return apoio == null ? novo : novo.setValue(APOIO, apoio);
	}

	// ---- quem é o dono e o toque

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return estado.getValue(HALF) == DoubleBlockHalf.LOWER ? new GaloDoTelhadoMemoria(onde, estado) : null;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		if (tipo != GaloDoTelhado.MEMORIA)
			return null;
		return mundo instanceof ServerLevel s ? (m, onde, e, memoria) -> ((GaloDoTelhadoMemoria) memoria).tick(s)
				: (m, onde, e, memoria) -> ((GaloDoTelhadoMemoria) memoria).tickDeQuemOlha(m);
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (mundo instanceof ServerLevel s && quem instanceof ServerPlayer p && mundo.getBlockEntity(onde) instanceof GaloDoTelhadoMemoria m)
			m.colocado(s, p);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player jogador, BlockHitResult mira) {
		final BlockPos baixo = estado.getValue(HALF) == DoubleBlockHalf.LOWER ? onde : onde.below();
		if (mundo instanceof ServerLevel s && jogador instanceof ServerPlayer p && mundo.getBlockEntity(baixo) instanceof GaloDoTelhadoMemoria m)
			m.tocado(s, p);
		return InteractionResult.SUCCESS;
	}
}
