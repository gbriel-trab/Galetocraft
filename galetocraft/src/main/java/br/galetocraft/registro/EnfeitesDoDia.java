package br.galetocraft.registro;

import java.util.List;

import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Os enfeites que os donos das ruínas dão, e que acompanham o dia: o relógio de sol (a sombra gira com a hora), o vitral de cogumelos (acende
 * de noite), o sino de bordo (toca ao amanhecer e ao anoitecer) e a biruta (sente o tempo que vem). Não têm receita. Cada um se olha a cada
 * dois segundos, por tick marcado: assim nada roda enquanto o pedaço do mundo dorme.
 */
public final class EnfeitesDoDia {
	/** De quantos em quantos ticks eles se olham, e quanto dura cada balanço do sino e da biruta na trovoada. */
	private static final int RITMO = 40, BALANCO = 5, TROVOADA = 9;

	public static final Block RELOGIO_DE_SOL = ModBlocos.registrar("relogio_de_sol", RelogioDeSol::new, pedra(), ModBlocos.comDica("relogio_de_sol"));
	public static final Block VITRAL = ModBlocos.registrar("vitral_de_cogumelos", Vitral::new,
			pedra().lightLevel(e -> e.getValue(Vitral.ACESO) && e.getValue(BlocoAlto.HALF) == DoubleBlockHalf.LOWER ? 9 : 0), ModBlocos.comDica("vitral_de_cogumelos"));
	public static final Block SINO = ModBlocos.registrar("sino_de_bordo", SinoDeBordo::new, madeira(), ModBlocos.comDica("sino_de_bordo"));
	public static final Block BIRUTA = ModBlocos.registrar("biruta", Biruta::new, madeira(), ModBlocos.comDica("biruta"));

	private EnfeitesDoDia() {}

	public static void registrar() {}

	public static List<Block> todos() {
		return List.of(RELOGIO_DE_SOL, VITRAL, SINO, BIRUTA);
	}

	private static BlockBehaviour.Properties pedra() {
		return BlocoDoTerreiro.propriedades().sound(SoundType.STONE);
	}

	private static BlockBehaviour.Properties madeira() {
		return BlocoDoTerreiro.propriedades().sound(SoundType.WOOD);
	}

	private static VoxelShape caixa(double x0, double y0, double z0, double x1, double y1, double z1) {
		return Block.box(x0, y0, z0, x1, y1, z1);
	}

	/** Puseram: a primeira olhada é logo. */
	private static void puseram(Level mundo, BlockPos onde, BlockState estado, BlockState antes) {
		if (!antes.is(estado.getBlock()))
			mundo.scheduleTick(onde, estado.getBlock(), 1);
	}

	private static void trocar(ServerLevel mundo, BlockPos onde, BlockState antes, BlockState agora, int daquiA) {
		if (agora != antes) {
			mundo.setBlock(onde, agora, Block.UPDATE_CLIENTS);
			final BlockPos cima = onde.above();
			// o de dois andares muda inteiro
			if (agora.hasProperty(BlocoAlto.HALF) && mundo.getBlockState(cima).is(agora.getBlock()))
				mundo.setBlock(cima, agora.setValue(BlocoAlto.HALF, DoubleBlockHalf.UPPER).setValue(BlocoDoTerreiro.WATERLOGGED, mundo.getBlockState(cima).getValue(BlocoDoTerreiro.WATERLOGGED)),
						Block.UPDATE_CLIENTS);
		}
		mundo.scheduleTick(onde, agora.getBlock(), daquiA);
	}

	private static void dizer(Player quem, Component frase) {
		quem.displayClientMessage(frase.copy().withStyle(ChatFormatting.GOLD), true);
	}

	// ---------------------------------------------------------------- relógio de sol

	static final class RelogioDeSol extends BlocoDoTerreiro {
		/** 0 = sem sombra; das 6 às 18 = 1 a 13. */
		static final IntegerProperty HORA = IntegerProperty.create("hora", 0, 13);

		RelogioDeSol(Properties propriedades) {
			super(propriedades);
			registerDefaultState(defaultBlockState().setValue(HORA, 0));
			forma = Shapes.or(caixa(3, 0, 3, 13, 3, 13), caixa(5.5, 3, 5.5, 10.5, 10, 10.5), caixa(1, 10, 1, 15, 12, 15), caixa(7, 12, 5.5, 9, 18, 10));
		}

		private final VoxelShape forma;

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(HORA);
		}

		@Override
		protected VoxelShape getShape(BlockState estado, net.minecraft.world.level.BlockGetter mundo, BlockPos onde, net.minecraft.world.phys.shapes.CollisionContext quem) {
			return forma;
		}

		@Override
		protected void onPlace(BlockState estado, Level mundo, BlockPos onde, BlockState antes, boolean empurrado) {
			puseram(mundo, onde, estado, antes);
		}

		@Override
		protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
			final int hora = ContasDoDia.sombra(mundo.getDayTime(), mundo.canSeeSky(onde.above()) && !mundo.isRaining());
			trocar(mundo, onde, estado, estado.setValue(HORA, hora == 0 ? 0 : hora - 5), RITMO);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
			if (!mundo.isClientSide())
				dizer(quem, estado.getValue(HORA) == 0 ? Textos.t("enfeite.relogio.sem_sol") : Textos.t("enfeite.relogio.hora", (estado.getValue(HORA) + 5) + ":00"));
			return InteractionResult.SUCCESS;
		}
	}

	// ---------------------------------------------------------------- vitral de cogumelos

	static final class Vitral extends BlocoAlto {
		static final BooleanProperty ACESO = BooleanProperty.create("aceso");

		Vitral(Properties propriedades) {
			super(propriedades, Shapes.or(caixa(0, 0, 6, 16, 16, 10), caixa(1, 0, 3.5, 4, 5, 6), caixa(12.5, 0, 3.5, 15.5, 4, 6)), caixa(0, 0, 6, 16, 16, 10));
			registerDefaultState(defaultBlockState().setValue(ACESO, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(ACESO);
		}

		@Override
		protected void onPlace(BlockState estado, Level mundo, BlockPos onde, BlockState antes, boolean empurrado) {
			if (estado.getValue(HALF) == DoubleBlockHalf.LOWER)
				puseram(mundo, onde, estado, antes);
		}

		@Override
		protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
			if (estado.getValue(HALF) == DoubleBlockHalf.LOWER)
				trocar(mundo, onde, estado, estado.setValue(ACESO, ContasDoDia.noite(mundo.getDayTime())), RITMO);
		}
	}

	// ---------------------------------------------------------------- sino de bordo

	static final class SinoDeBordo extends BlocoDoTerreiro {
		/** Quantos balanços faltam (0 = parado). */
		static final IntegerProperty BALANCA = IntegerProperty.create("balanca", 0, 6);
		/** Já era noite na última olhada? Quando vira, ele toca. */
		static final BooleanProperty NOITE = BooleanProperty.create("noite");

		private static final VoxelShape FORMA = Shapes.or(caixa(1, 0, 4, 15, 3, 12), caixa(1.5, 3, 7, 3.5, 14, 9), caixa(12.5, 3, 7, 14.5, 14, 9), caixa(0, 14, 6.5, 16, 16, 9.5),
				caixa(4.5, 4, 4.5, 11.5, 14, 11.5));
		private final java.util.Map<net.minecraft.core.Direction, VoxelShape> formas = Shapes.rotateHorizontal(FORMA);

		SinoDeBordo(Properties propriedades) {
			super(propriedades);
			registerDefaultState(defaultBlockState().setValue(BALANCA, 0).setValue(NOITE, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(BALANCA, NOITE);
		}

		@Override
		protected VoxelShape getShape(BlockState estado, net.minecraft.world.level.BlockGetter mundo, BlockPos onde, net.minecraft.world.phys.shapes.CollisionContext quem) {
			return formas.get(estado.getValue(FACING));
		}

		/** Quem põe já sabe se é dia ou noite: ele só toca na virada. */
		@Override
		public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext onde) {
			return super.getStateForPlacement(onde).setValue(NOITE, ContasDoDia.noite(onde.getLevel().getDayTime()));
		}

		@Override
		protected void onPlace(BlockState estado, Level mundo, BlockPos onde, BlockState antes, boolean empurrado) {
			puseram(mundo, onde, estado, antes);
		}

		@Override
		protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
			final int balanca = estado.getValue(BALANCA);
			final boolean noite = ContasDoDia.noite(mundo.getDayTime());
			if (balanca == 0 && noite != estado.getValue(NOITE)) {
				tocar(mundo, onde, estado.setValue(NOITE, noite));
				return;
			}
			if (balanca == 3) // a segunda batida, na volta
				bater(mundo, onde);
			trocar(mundo, onde, estado, estado.setValue(BALANCA, Math.max(0, balanca - 1)), balanca > 1 ? BALANCO : RITMO);
		}

		private static void bater(ServerLevel mundo, BlockPos onde) {
			mundo.playSound(null, onde, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1, 1.5F);
		}

		private static void tocar(ServerLevel mundo, BlockPos onde, BlockState estado) {
			bater(mundo, onde);
			trocar(mundo, onde, mundo.getBlockState(onde), estado.setValue(BALANCA, 6), BALANCO);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
			if (mundo instanceof ServerLevel m && estado.getValue(BALANCA) < 3) {
				m.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(onde)); // a próxima olhada passa a ser a do balanço
				tocar(m, onde, estado);
			}
			return InteractionResult.SUCCESS;
		}
	}

	// ---------------------------------------------------------------- biruta

	static final class Biruta extends BlocoAlto {
		/** 0 = murcha, 1 = esticada pela chuva, 2 e 3 = de um lado para o outro na trovoada. */
		static final IntegerProperty VENTO = IntegerProperty.create("vento", 0, 3);

		Biruta(Properties propriedades) {
			super(propriedades, Shapes.or(caixa(5, 0, 5, 11, 2, 11), caixa(7, 2, 7, 9, 16, 9)), Shapes.or(caixa(7, 0, 7, 9, 16, 9), caixa(5, 2, 0, 11, 14, 7)));
			registerDefaultState(defaultBlockState().setValue(VENTO, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
			super.createBlockStateDefinition(estados);
			estados.add(VENTO);
		}

		@Override
		protected void onPlace(BlockState estado, Level mundo, BlockPos onde, BlockState antes, boolean empurrado) {
			if (estado.getValue(HALF) == DoubleBlockHalf.LOWER)
				puseram(mundo, onde, estado, antes);
		}

		@Override
		protected void tick(BlockState estado, ServerLevel mundo, BlockPos onde, RandomSource sorte) {
			if (estado.getValue(HALF) != DoubleBlockHalf.LOWER)
				return;
			final int vento = mundo.isThundering() ? estado.getValue(VENTO) == 2 ? 3 : 2 : mundo.isRaining() ? 1 : 0;
			trocar(mundo, onde, estado, estado.setValue(VENTO, vento), vento > 1 ? TROVOADA : RITMO);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
			if (mundo instanceof ServerLevel m && m.getLevelData() instanceof ServerLevelData d) {
				final ContasDoDia.Previsao p = ContasDoDia.previsao(d.isRaining(), d.isThundering(), d.getClearWeatherTime(), d.getRainTime(), d.getThunderTime());
				dizer(quem, Textos.t("enfeite.biruta." + p.texto(), Mth.clamp(p.minutos(), 1, 999)));
			}
			return InteractionResult.SUCCESS;
		}
	}
}
