package br.galetocraft.trabalho.base;

import java.util.Map;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.registro.BlocoDoTerreiro;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
import org.jspecify.annotations.Nullable;

/** O bloco de um posto da base. O trabalho inteiro mora na memória dele ({@link PostoMemoria}); aqui ficam o desenho e o clique. */
public class PostoBlock extends BlocoDoTerreiro implements EntityBlock {
	/** O desenho que muda aos poucos: a pedra inteira que vai se gastando, a muda que vira árvore, o cocho que enche. */
	public static final IntegerProperty FASE = IntegerProperty.create("fase", 0, 3);
	/** Trabalhando agora: a brasa acesa, a faísca, a água correndo. */
	public static final BooleanProperty ACESO = BooleanProperty.create("aceso");

	private final Map<Direction, VoxelShape> forma, colisao;
	private final FabricBlockEntityTypeBuilder.Factory<?> memoria;

	PostoBlock(Properties propriedades, VoxelShape desenho, FabricBlockEntityTypeBuilder.Factory<?> memoria) {
		super(propriedades);
		this.forma = Shapes.rotateHorizontal(desenho);
		this.colisao = colisao(desenho);
		this.memoria = memoria;
	}

	static Properties madeira(SoundType som) {
		return propriedades().sound(som).mapColor(MapColor.WOOD);
	}

	/** Um posto que muda de desenho aos poucos. */
	static final class ComFase extends PostoBlock {
		ComFase(Properties propriedades, VoxelShape desenho, FabricBlockEntityTypeBuilder.Factory<?> memoria) {
			super(propriedades, desenho, memoria);
			registerDefaultState(defaultBlockState().setValue(FASE, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(FASE);
		}
	}

	/** Um posto que se acende quando há alguém trabalhando nele. O dínamo aceso também dá sinal de redstone. */
	static final class ComLuz extends PostoBlock {
		ComLuz(Properties propriedades, VoxelShape desenho, FabricBlockEntityTypeBuilder.Factory<?> memoria) {
			super(propriedades, desenho, memoria);
			registerDefaultState(defaultBlockState().setValue(ACESO, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(ACESO);
		}

		@Override
		protected boolean isSignalSource(BlockState estado) {
			return this == PostosDaBase.DINAMO;
		}

		@Override
		protected int getSignal(BlockState estado, BlockGetter mundo, BlockPos onde, Direction lado) {
			return this == PostosDaBase.DINAMO && estado.getValue(ACESO) ? 15 : 0;
		}
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return forma.get(estado.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return colisao.get(estado.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return memoria.create(onde, estado);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
		return mundo.isClientSide() ? null : (m, onde, s, b) -> {
			if (b instanceof PostoMemoria p)
				p.tick((ServerLevel) m);
		};
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		super.setPlacedBy(mundo, onde, estado, quem, item);
		if (mundo.isClientSide() || !(quem instanceof Player jogador))
			return;
		if (mundo.getBlockEntity(onde) instanceof PostoMemoria p) {
			p.tomarPosse(jogador);
			if (p instanceof Estaca e && jogador instanceof ServerPlayer s)
				e.abrir(s); // fincou: já diz o que se faz aqui
		} else if (mundo.getBlockEntity(onde) instanceof Cocho c)
			c.tomarPosse(jogador);
		Turma.notar((ServerLevel) mundo, jogador.getUUID(), onde);
	}

	/** Clicar com a amostra na mão num posto que ainda não tem nenhuma já diz o que se quer dele; no cocho, serve a comida. */
	@Override
	protected InteractionResult useItemOn(ItemStack item, BlockState estado, Level mundo, BlockPos onde, Player jogador, InteractionHand mao, BlockHitResult alvo) {
		final BlockEntity b = mundo.getBlockEntity(onde);
		final boolean amostra = b instanceof PostoComCaixa p && p.amostra().isEmpty() && p.serveDeAmostra(item);
		if (!amostra && !(b instanceof Cocho c && c.entra(item)))
			return super.useItemOn(item, estado, mundo, onde, jogador, mao, alvo);
		if (mundo.isClientSide())
			return InteractionResult.SUCCESS;
		if (amostra)
			((PostoComCaixa) b).lugarDaAmostra().setItem(0, item.consumeAndReturn(1, jogador));
		else
			((Cocho) b).servir(item);
		mundo.playSound(null, onde, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult alvo) {
		if (!(quem instanceof ServerPlayer jogador) || !(mundo.getBlockEntity(onde) instanceof MenuProvider tela))
			return InteractionResult.SUCCESS;
		// posto por comando, sem dono: é de quem mexer primeiro
		if (tela instanceof PostoMemoria p && p.dono() == null)
			p.tomarPosse(jogador);
		else if (tela instanceof Cocho c && c.dono() == null)
			c.tomarPosse(jogador);
		// com um galeto no braço, o clique apresenta o posto a ele
		if (ColoEMontaria.noBraco(jogador) && tela instanceof PostoMemoria posto && Turma.apresentar(jogador, posto, ColoEMontaria.quemEstaFora(jogador)))
			return InteractionResult.SUCCESS;
		if (tela instanceof PostoDaBase posto)
			posto.abrir(jogador);
		else
			jogador.openMenu(tela);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState estado) {
		return true;
	}

	/** O comparador mede quanto há dentro, como num baú. */
	@Override
	protected int getAnalogOutputSignal(BlockState estado, Level mundo, BlockPos onde, Direction lado) {
		return mundo.getBlockEntity(onde) instanceof Container c ? AbstractContainerMenu.getRedstoneSignalFromContainer(c) : 0;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState estado, ServerLevel mundo, BlockPos onde, boolean mexido) {
		super.affectNeighborsAfterRemoval(estado, mundo, onde, mexido);
		mundo.updateNeighbourForOutputSignal(onde, this);
	}
}
