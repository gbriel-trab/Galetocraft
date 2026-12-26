package br.galetocraft.desafio;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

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
 * O espantalho que segura a chave da {@link Copa}, no largo de toda cidade: três blocos de largura e três de altura. O desenho e a memória
 * ({@link CopaMemoria}) ficam no do meio; quebrado um, somem todos.
 */
public final class CopaBlock extends BlocoDoTerreiro implements EntityBlock {
	public static CopaBlock COPA;
	/** De baixo para cima e, em cada fila, da direita para a esquerda de quem olha para ele. */
	public static final IntegerProperty PARTE = IntegerProperty.create("parte", 0, 8);
	private static final int MEIO = 4;
	private static final List<Map<Direction, VoxelShape>> FORMAS = List.of(
			formas(box(10, 0, 6, 16, 7, 15), box(4, 10.6, 7, 16, 16, 10.2)), formas(box(0, 0, 6, 16, 7, 15), box(0, 10.6, 7, 16, 16, 10.2)), formas(box(0, 0, 6, 6, 7, 15), box(0, 10.6, 7, 12, 16, 10.2)),
			formas(box(4, 0, 7, 16, 16, 10.2)), formas(box(0, 0, 7, 16, 16, 13.6)), formas(box(0, 0, 7, 12, 16, 10.2)),
			formas(box(2, 0, 10, 16, 4, 14)), formas(box(3, 1.4, 7, 13, 16, 15.4)), formas(box(0, 0, 10, 14, 4, 14)));

	private CopaBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(PARTE, MEIO));
	}

	private static Map<Direction, VoxelShape> formas(VoxelShape... partes) {
		return Shapes.rotateHorizontal(Shapes.or(Shapes.empty(), partes));
	}

	static void registrar() {
		COPA = ModBlocos.registrar("copa_dos_espantalhos", CopaBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.TERRACOTTA_YELLOW).sound(SoundType.WOOD));
		CopaMemoria.TIPO = ModBlocos.memoria("copa_dos_espantalhos", CopaMemoria::new, COPA);
	}

	/** O bloco do meio, a partir de qualquer um dos nove. */
	public static BlockPos meio(BlockPos onde, BlockState estado) {
		final int parte = estado.getValue(PARTE);
		return onde.relative(estado.getValue(FACING).getClockWise(), 1 - parte % 3).above(1 - parte / 3);
	}

	/** Os nove blocos de uma chave com o meio aqui; os três primeiros são os de baixo. */
	public static List<BlockPos> nove(BlockPos meio, Direction frente) {
		return IntStream.range(0, 9).mapToObj(i -> meio.relative(frente.getClockWise(), i % 3 - 1).above(i / 3 - 1)).toList();
	}

	public static void por(ServerLevel mundo, BlockPos meio, Direction frente) {
		final List<BlockPos> onde = nove(meio, frente);
		for (int i = 0; i < 9; i++)
			mundo.setBlock(onde.get(i), COPA.defaultBlockState().setValue(FACING, frente).setValue(PARTE, i), Block.UPDATE_CLIENTS);
	}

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
		return FORMAS.get(estado.getValue(PARTE)).get(estado.getValue(FACING));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer p)
			Copa.abrir(p, meio(onde, estado));
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return estado.getValue(PARTE) == MEIO ? new CopaMemoria(onde, estado) : null;
	}
}
