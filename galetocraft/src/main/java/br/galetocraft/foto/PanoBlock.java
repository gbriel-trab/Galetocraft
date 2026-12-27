package br.galetocraft.foto;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.vila.LugarBlock;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * O pano pintado do fotógrafo da praça: três blocos de largura e três de altura, com a terra do povo dali. O desenho e a memória
 * ({@link PanoMemoria}) ficam no do meio; quebrado um, somem todos. O estúdio inteiro, contado do pano para a frente: o tapete em que o
 * galeto posa, dois passos vazios e a {@link MaquinaBlock máquina}.
 */
public final class PanoBlock extends BlocoDoTerreiro implements EntityBlock {
	public static PanoBlock PANO;
	/** De baixo para cima e, em cada fila, da direita para a esquerda de quem olha para ele. */
	public static final IntegerProperty PARTE = IntegerProperty.create("parte", 0, 8);
	private static final int MEIO = 4, DO_TAPETE_A_MAQUINA = 3;
	private static final Map<Direction, VoxelShape> EMBAIXO = Shapes.rotateHorizontal(box(0, 0, 9, 16, 16, 13)), EM_CIMA = Shapes.rotateHorizontal(box(0, 0, 8, 16, 14, 13));

	private PanoBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(PARTE, MEIO));
	}

	static void registrar() {
		PANO = ModBlocos.registrar("pano_pintado", PanoBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.WOOL).sound(SoundType.WOOL));
		PanoMemoria.TIPO = ModBlocos.memoria("pano_pintado", PanoMemoria::new, PANO);
	}

	// ---------------------------------------------------------------- os lugares do estúdio

	/** O bloco do meio, a partir de qualquer um dos nove. */
	static BlockPos meio(BlockPos onde, BlockState estado) {
		final int parte = estado.getValue(PARTE);
		return onde.relative(estado.getValue(FACING).getClockWise(), 1 - parte % 3).above(1 - parte / 3);
	}

	/** Os nove blocos de um pano com o meio aqui; os três primeiros são os de baixo. */
	public static List<BlockPos> nove(BlockPos meio, Direction frente) {
		return IntStream.range(0, 9).mapToObj(i -> meio.relative(frente.getClockWise(), i % 3 - 1).above(i / 3 - 1)).toList();
	}

	/** Onde o galeto posa, na altura dos pés. */
	public static BlockPos tapete(BlockPos meio, Direction frente) {
		return meio.below().relative(frente);
	}

	/** De onde se bate a foto. */
	public static BlockPos maquina(BlockPos tapete, Direction frente) {
		return tapete.relative(frente, DO_TAPETE_A_MAQUINA);
	}

	/** Onde se pisa no estúdio, na altura dos pés: o pano, o tapete, os dois passos vazios, a máquina e quem está atrás dela. */
	public static Stream<BlockPos> chao(BlockPos tapete, Direction frente) {
		return Stream.concat(IntStream.range(0, 12).mapToObj(i -> tapete.relative(frente.getClockWise(), i % 3 - 1).relative(frente, i / 3 - 1)),
				Stream.of(maquina(tapete, frente), maquina(tapete, frente).relative(frente)));
	}

	/** Os dois lugares em que o fotógrafo pode ficar: um basta. */
	public static Stream<BlockPos> postos(BlockPos maquina, Direction frente) {
		return Stream.of(maquina.relative(frente.getClockWise()), maquina.relative(frente.getCounterClockWise()));
	}

	/** O meio do pano a que esta máquina aponta. */
	static BlockPos daMaquina(BlockPos maquina, Direction lente) {
		return maquina.relative(lente, DO_TAPETE_A_MAQUINA + 1).above();
	}

	/** Põe o pano e a máquina, com o galeto posando aqui. Devolve o meio do pano. */
	public static BlockPos por(ServerLevel mundo, BlockPos tapete, Direction frente, String estilo) {
		final BlockPos meio = tapete.relative(frente, -1).above();
		final List<BlockPos> onde = nove(meio, frente);
		for (int i = 0; i < 9; i++)
			mundo.setBlock(onde.get(i), PANO.defaultBlockState().setValue(FACING, frente).setValue(PARTE, i), Block.UPDATE_CLIENTS);
		if (mundo.getBlockEntity(meio) instanceof PanoMemoria m)
			m.pintar(estilo);
		mundo.setBlock(maquina(tapete, frente), MaquinaBlock.MAQUINA.defaultBlockState().setValue(FACING, frente.getOpposite()), Block.UPDATE_CLIENTS);
		return meio;
	}

	// ---------------------------------------------------------------- o bloco

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(PARTE);
	}

	/** Não cai se cavarem embaixo. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return true;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState estado, ServerLevel mundo, BlockPos onde, boolean empurrado) {
		super.affectNeighborsAfterRemoval(estado, mundo, onde, empurrado);
		for (BlockPos p : nove(meio(onde, estado), estado.getValue(FACING)))
			if (mundo.getBlockState(p).is(this))
				mundo.removeBlock(p, false);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return (estado.getValue(PARTE) > 5 ? EM_CIMA : EMBAIXO).get(estado.getValue(FACING));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer p)
			Estudio.clicou(p, meio(onde, estado));
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return estado.getValue(PARTE) == MEIO ? new PanoMemoria(onde, estado) : null;
	}
}
