package br.galetocraft.registro;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * O que há nos baús do mapa rasgado: oito coisas de oito povos, cada uma vinda de longe. Não têm receita, e em cada uma se pode mexer.
 *
 * <p>Os desenhos saem de {@code ferramentas/gerar_enfeites_do_mapa.py}.
 */
public final class EnfeitesDoMapa {
	public static final Block CATA_VENTO = ModBlocos.registrar("cata_vento", QueSeMexe::new, papel(), ModBlocos.comDica("cata_vento"));
	public static final Block MATRIOSCA = ModBlocos.registrar("matriosca", Matriosca::new, madeira(), ModBlocos.comDica("matriosca"));
	public static final Block BARCO = ModBlocos.registrar("barco_de_papiro", p -> new Barquinho(p, caixa(0, 0, 5, 16, 5, 11)), papel(), ModBlocos.comDica("barco_de_papiro"), PlaceOnWaterBlockItem::new);
	public static final Block MARIONETE = ModBlocos.registrar("marionete", QueSeMexe::new, papel(), ModBlocos.comDica("marionete"));
	public static final Block VASO = ModBlocos.registrar("vaso_dos_galos", Vaso::new, BlocoDoTerreiro.propriedades().strength(1).sound(SoundType.DECORATED_POT), ModBlocos.comDica("vaso_dos_galos"));
	public static final Block FLAUTA = ModBlocos.registrar("flauta_dos_andes", Flauta::new, madeira(), ModBlocos.comDica("flauta_dos_andes"));
	public static final Block CANOA = ModBlocos.registrar("canoa_dupla", p -> new Barquinho(p, caixa(0, 0, 1, 16, 5, 15)), madeira(), ModBlocos.comDica("canoa_dupla"), PlaceOnWaterBlockItem::new);
	public static final Block JARDIM = ModBlocos.registrar("jardim_no_vidro", Jardim::new, BlocoDoTerreiro.propriedades().strength(1).sound(SoundType.GLASS).lightLevel(e -> e.getValue(Jardim.ACESO) ? 11 : 0),
			ModBlocos.comDica("jardim_no_vidro"));

	private EnfeitesDoMapa() {}

	public static void registrar() {
		EnfeiteMemoria.TIPO = ModBlocos.memoria("enfeite_do_mapa", EnfeiteMemoria::new, CATA_VENTO, MARIONETE);
	}

	public static List<Block> todos() {
		return List.of(CATA_VENTO, MATRIOSCA, BARCO, MARIONETE, VASO, FLAUTA, CANOA, JARDIM);
	}

	/** O enfeite com este nome. */
	public static Block de(String id) {
		return todos().stream().filter(b -> b.builtInRegistryHolder().key().identifier().getPath().equals(id)).findFirst().orElseThrow();
	}

	private static BlockBehaviour.Properties madeira() {
		return BlocoDoTerreiro.propriedades().strength(1).sound(SoundType.WOOD);
	}

	private static BlockBehaviour.Properties papel() {
		return BlocoDoTerreiro.propriedades().strength(0.5f).sound(SoundType.BAMBOO);
	}

	private static VoxelShape caixa(double x0, double y0, double z0, double x1, double y1, double z1) {
		return Block.box(x0, y0, z0, x1, y1, z1);
	}

	/** Um enfeite de forma simples, que vira com a frente. */
	private abstract static class Peca extends BlocoDoTerreiro {
		private final Map<Direction, VoxelShape> formas;

		Peca(Properties propriedades, VoxelShape forma) {
			super(propriedades);
			formas = Shapes.rotateHorizontal(forma);
		}

		@Override
		protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
			return formas.get(estado.getValue(FACING));
		}
	}

	/** O cata-vento, que um sopro faz disparar, e a marionete, que dança quando se puxa o fio. O movimento é do cliente. */
	static final class QueSeMexe extends Peca implements EntityBlock {
		QueSeMexe(Properties propriedades) {
			super(propriedades, caixa(3, 0, 3, 13, 16, 13));
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
			return new EnfeiteMemoria(onde, estado);
		}

		@Override
		public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
			return mundo.isClientSide() && this == CATA_VENTO ? (m, onde, e, memoria) -> ((EnfeiteMemoria) memoria).girar() : null;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
			if (mundo instanceof ServerLevel m) {
				m.blockEvent(onde, this, 1, 0);
				if (this == CATA_VENTO)
					m.playSound(null, onde, SoundEvents.PHANTOM_FLAP, SoundSource.BLOCKS, 0.25f, 1.9f);
				else
					for (int i = 0; i < 2; i++)
						m.playSound(null, onde, SoundEvents.NOTE_BLOCK_COW_BELL.value(), SoundSource.BLOCKS, 0.4f, 1.2f + 0.3f * i);
			}
			return InteractionResult.SUCCESS;
		}

		/** Sem isto o Minecraft não avisa ninguém de que mexeram nele. */
		@Override
		protected boolean triggerEvent(BlockState estado, Level mundo, BlockPos onde, int qual, int valor) {
			return mundo.getBlockEntity(onde) instanceof EnfeiteMemoria m && m.triggerEvent(qual, valor);
		}
	}

	/** Uma dentro da outra: cada clique tira mais uma, até as quatro ficarem em fila; mais um, e todas voltam para dentro. */
	static final class Matriosca extends BlocoDoTerreiro {
		static final IntegerProperty QUANTAS = IntegerProperty.create("quantas", 1, 4);
		private static final Map<Direction, VoxelShape> UMA = Shapes.rotateHorizontal(caixa(4, 0, 4, 12, 13, 12)), FILA = Shapes.rotateHorizontal(caixa(0, 0, 3, 16, 13, 13));

		Matriosca(Properties propriedades) {
			super(propriedades);
			registerDefaultState(defaultBlockState().setValue(QUANTAS, 1));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(QUANTAS);
		}

		@Override
		protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
			return (estado.getValue(QUANTAS) == 1 ? UMA : FILA).get(estado.getValue(FACING));
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
			if (!mundo.isClientSide()) {
				final int agora = estado.getValue(QUANTAS) % 4 + 1;
				mundo.setBlockAndUpdate(onde, estado.setValue(QUANTAS, agora));
				mundo.playSound(null, onde, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7f, agora == 1 ? 0.7f : 0.9f + 0.25f * agora);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Um barco de brinquedo: fica em cima da mesa ou da água. */
	static final class Barquinho extends Peca {
		Barquinho(Properties propriedades, VoxelShape forma) {
			super(propriedades, forma);
		}

		@Override
		protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
			return super.canSurvive(estado, mundo, onde) || mundo.getFluidState(onde.below()).is(Fluids.WATER);
		}
	}

	/** O vaso pintado guarda um ramo de trigo. */
	static final class Vaso extends Peca {
		static final BooleanProperty CHEIO = BooleanProperty.create("cheio");

		Vaso(Properties propriedades) {
			super(propriedades, caixa(3, 0, 3, 13, 15, 13));
			registerDefaultState(defaultBlockState().setValue(CHEIO, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(CHEIO);
		}

		@Override
		protected InteractionResult useItemOn(ItemStack pilha, BlockState estado, Level mundo, BlockPos onde, Player quem, InteractionHand mao, BlockHitResult mira) {
			if (!pilha.is(Items.WHEAT) || estado.getValue(CHEIO))
				return InteractionResult.TRY_WITH_EMPTY_HAND;
			if (!mundo.isClientSide()) {
				pilha.consume(1, quem);
				mundo.setBlockAndUpdate(onde, estado.setValue(CHEIO, true));
				mundo.playSound(null, onde, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.8f, 1.1f);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
			if (!estado.getValue(CHEIO))
				return InteractionResult.PASS;
			if (!mundo.isClientSide()) {
				mundo.setBlockAndUpdate(onde, estado.setValue(CHEIO, false));
				quem.getInventory().placeItemBackInInventory(new ItemStack(Items.WHEAT));
				mundo.playSound(null, onde, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.8f, 1);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected List<ItemStack> getDrops(BlockState estado, net.minecraft.world.level.storage.loot.LootParams.Builder saque) {
			final List<ItemStack> l = new java.util.ArrayList<>(super.getDrops(estado, saque));
			if (estado.getValue(CHEIO))
				l.add(new ItemStack(Items.WHEAT));
			return l;
		}
	}

	/** Um sopro toca uma frase curta, de cinco notas da escala; a cada vez, a seguinte. */
	static final class Flauta extends Peca {
		/** A nota que vem agora (0 = calada). */
		static final IntegerProperty NOTA = IntegerProperty.create("nota", 0, 8);
		/** Em meios-tons acima do fá sustenido do bloco de notas; -1 = respira. */
		private static final int[][] FRASES = { { 5, 8, 10, 12, 10, 8, 5, -1 }, { 12, 15, 17, 15, 12, 10, 12, -1 }, { 17, 15, 12, 10, 8, 10, 5, 5 } };
		private static final int[] DURA = { 4, 4, 8, 4, 4, 4, 8, 8 };

		Flauta(Properties propriedades) {
			super(propriedades, caixa(2, 0, 5, 14, 15, 11));
			registerDefaultState(defaultBlockState().setValue(NOTA, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(NOTA);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
			if (!mundo.isClientSide() && estado.getValue(NOTA) == 0) {
				mundo.setBlock(onde, estado.setValue(NOTA, 1), Block.UPDATE_CLIENTS);
				mundo.scheduleTick(onde, this, 1);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
			final int nota = estado.getValue(NOTA);
			if (nota == 0)
				return;
			// a frase muda a cada meio minuto: quem fica ouvindo escuta a música inteira
			final int tom = FRASES[(int) Math.floorMod(mundo.getGameTime() / 600 + onde.hashCode(), FRASES.length)][nota - 1];
			if (tom >= 0) {
				mundo.playSound(null, onde, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 0.8f, (float) Math.pow(2, (tom - 12) / 12.0));
				mundo.sendParticles(ParticleTypes.NOTE, onde.getX() + 0.5, onde.getY() + 1.1, onde.getZ() + 0.5, 0, tom / 24.0, 0, 0, 1);
			}
			mundo.setBlock(onde, estado.setValue(NOTA, nota == 8 ? 0 : nota + 1), Block.UPDATE_CLIENTS);
			if (nota < 8)
				mundo.scheduleTick(onde, this, DURA[nota - 1]);
		}
	}

	/** O jardim dentro do vidro acende sozinho quando anoitece. */
	static final class Jardim extends Peca {
		static final BooleanProperty ACESO = BooleanProperty.create("aceso");

		Jardim(Properties propriedades) {
			super(propriedades, caixa(2, 0, 2, 14, 15, 14));
			registerDefaultState(defaultBlockState().setValue(ACESO, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(ACESO);
		}

		@Override
		protected void onPlace(BlockState estado, Level mundo, BlockPos onde, BlockState antes, boolean empurrado) {
			if (!antes.is(this))
				mundo.scheduleTick(onde, this, 1);
		}

		@Override
		protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
			final boolean noite = ContasDoDia.noite(mundo.getDayTime());
			if (noite != estado.getValue(ACESO))
				mundo.setBlock(onde, estado.setValue(ACESO, noite), Block.UPDATE_CLIENTS);
			mundo.scheduleTick(onde, this, 40);
		}
	}
}
