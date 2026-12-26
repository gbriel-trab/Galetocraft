package br.galetocraft.evento;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.vila.DadosDaVila;
import br.galetocraft.vila.LugarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * O caixote em que se canta no {@link Canto}, guardado num canto do largo de toda vila, com o pano do povo dela. Na tábua da frente fica o
 * nome do último campeão ({@link PalcoMemoria}); no dia do concurso ele também aparece no meio do largo ({@link Concurso}).
 */
public final class PalcoBlock extends BlocoDoTerreiro implements EntityBlock {
	public static PalcoBlock PALCO;
	/** De quem é o pano: um dos estilos de vila. */
	public static final Property<String> POVO = new Estilo();
	/** A altura do tampo, onde o galeto pisa. */
	public static final double ALTO = 8.5 / 16;
	private static final Map<Direction, VoxelShape> FORMA = Shapes.rotateHorizontal(Shapes.or(box(1, 0, 1, 15, 8, 15), box(1, 1, 0, 15, 7, 1), box(0, 7.5, 0, 16, 8.5, 16)));

	/** Os estilos de vila que existem: a lista vem dos dados, então povo novo entra sozinho. */
	private static final class Estilo extends Property<String> {
		private final List<String> todos = DadosDaVila.estilos().stream().sorted().toList();

		private Estilo() {
			super("povo", String.class);
		}

		@Override
		public List<String> getPossibleValues() {
			return todos;
		}

		@Override
		public String getName(String valor) {
			return valor;
		}

		@Override
		public Optional<String> getValue(String nome) {
			return todos.contains(nome) ? Optional.of(nome) : Optional.empty();
		}

		@Override
		public int getInternalIndex(String valor) {
			return todos.indexOf(valor);
		}
	}

	private PalcoBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(POVO, "fazenda"));
	}

	static void registrar() {
		PALCO = ModBlocos.registrar("palco", PalcoBlock::new, LugarBlock.daVila(propriedades()).mapColor(MapColor.WOOD).sound(SoundType.WOOD));
		PalcoMemoria.TIPO = ModBlocos.memoria("palco", PalcoMemoria::new, PALCO);
	}

	/** O palco deste estilo de vila, virado para este lado. */
	public static BlockState de(String estilo, Direction frente) {
		return PALCO.defaultBlockState().setValue(FACING, frente).setValue(POVO, POVO.getValue(estilo).orElse("fazenda"));
	}

	/** De que estilo de vila é o palco que está ali. */
	static String estilo(BlockGetter mundo, BlockPos onde) {
		return mundo.getBlockState(onde).getOptionalValue(POVO).orElse("fazenda");
	}

	/** Põe o palco de um largo. */
	public static void por(ServerLevel mundo, BlockPos onde, Direction frente, String estilo, BlockPos praca) {
		mundo.setBlock(onde, de(estilo, frente), Block.UPDATE_ALL);
		if (mundo.getBlockEntity(onde) instanceof PalcoMemoria m)
			m.nasceu(praca);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		super.createBlockStateDefinition(estados);
		estados.add(POVO);
	}

	/** Não cai se cavarem embaixo. */
	@Override
	protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos onde) {
		return true;
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMA.get(estado.getValue(FACING));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player quem, BlockHitResult mira) {
		if (quem instanceof ServerPlayer p)
			Canto.clicou(p, onde);
		return InteractionResult.SUCCESS;
	}

	/** No dia do concurso, notas sobem dele: é assim que se acha onde se inscrever. */
	@Override
	public void animateTick(BlockState estado, Level mundo, BlockPos onde, RandomSource sorte) {
		if (sorte.nextInt(3) == 0 && mundo.getBlockEntity(onde) instanceof PalcoMemoria m && m.hoje())
			mundo.addParticle(ParticleTypes.NOTE, onde.getX() + 0.2 + sorte.nextDouble() * 0.6, onde.getY() + 0.9 + sorte.nextDouble() * 0.4,
					onde.getZ() + 0.2 + sorte.nextDouble() * 0.6, sorte.nextInt(25) / 24.0, 0, 0);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos onde, BlockState estado) {
		return new PalcoMemoria(onde, estado);
	}
}
