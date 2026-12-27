package br.galetocraft.casa;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.mestre.AssentoEntity;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A rede de dormir: três blocos de pano esticados entre dois apoios (postes, troncos, muros ou paredes). Tirou um apoio ou uma das
 * partes, ela cai inteira e larga um item só. O que se faz nela está em {@link Cochilo}. É prêmio: não tem receita.
 *
 * <p>{@link #FACING} aponta do pé para a cabeceira. O desenho sai de {@code ferramentas/gerar_rede.py}.
 */
public final class RedeBlock extends Block implements AssentoEntity.DeSentar {
	public enum Parte implements StringRepresentable {
		PE, MEIO, CABECA;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<Parte> PARTE = EnumProperty.create("parte", Parte.class);

	/** Viradas para o norte (cabeceira em z = 0): o fundo do pano, as duas beiras levantadas e, nas pontas, a corda. */
	private static final Map<Parte, Map<Direction, VoxelShape>> FORMAS = new EnumMap<>(Map.of(
			Parte.MEIO, Shapes.rotateHorizontal(Shapes.or(box(2, 7.5, 0, 14, 9, 16), box(0, 8.5, 0, 2, 13, 16), box(14, 8.5, 0, 16, 13, 16))),
			Parte.PE, Shapes.rotateHorizontal(ponta(false)), Parte.CABECA, Shapes.rotateHorizontal(ponta(true))));
	/** O que segura quem pisa: só o pano. */
	private static final Map<Parte, Map<Direction, VoxelShape>> CHAO = new EnumMap<>(Map.of(
			Parte.MEIO, Shapes.rotateHorizontal(box(1, 7, 0, 15, 8.5, 16)),
			Parte.PE, Shapes.rotateHorizontal(box(2, 7.5, 0, 14, 10, 11)), Parte.CABECA, Shapes.rotateHorizontal(box(2, 7.5, 5, 14, 10, 16))));
	/** O que segura quem dorme: o corpo fica esticado, acima da barriga do pano. */
	private static final VoxelShape DE_QUEM_DORME = box(0, 7, 0, 16, 16 * Cochilo.DEITA.y, 16);

	// depois das formas: o jogo as pergunta assim que o bloco nasce
	public static final RedeBlock REDE = ModBlocos.registrar("rede", RedeBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(0.5f)
			.sound(SoundType.WOOL).noOcclusion().forceSolidOn().ignitedByLava().pushReaction(PushReaction.DESTROY), ModBlocos.comDica("rede"), Enrolada::new);

	private static VoxelShape ponta(boolean cabeceira) {
		final double[][] caixas = { { 1, 8, 0, 15, 13.5, 6 }, { 4, 9.5, 6, 12, 14, 11 }, { 6.5, 12, 11, 9.5, 15.5, 16 } };
		VoxelShape s = Shapes.empty();
		for (double[] c : caixas)
			s = Shapes.or(s, cabeceira ? box(c[0], c[1], 16 - c[5], c[3], c[4], 16 - c[2]) : box(c[0], c[1], c[2], c[3], c[4], c[5]));
		return s;
	}

	private RedeBlock(Properties propriedades) {
		super(propriedades);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PARTE, Parte.MEIO));
	}

	public static void registrar() {
		Cochilo.registrar();
	}

	/** O bloco do meio da rede de que este faz parte. */
	static BlockPos meio(BlockPos onde, BlockState estado) {
		return onde.relative(estado.getValue(FACING), 1 - estado.getValue(PARTE).ordinal());
	}

	static boolean eMeio(BlockState estado) {
		return estado.getBlock() instanceof RedeBlock && estado.getValue(PARTE) == Parte.MEIO;
	}

	// ---------------------------------------------------------------- pendurar

	/** Segura a ponta da corda? Poste de cerca, muro, tronco ou qualquer lado inteiro de bloco. */
	private static boolean apoio(LevelReader mundo, BlockPos onde, BlockState estado, Direction lado) {
		return estado.is(BlockTags.FENCES) || estado.is(BlockTags.WALLS) || estado.is(BlockTags.LOGS) || estado.isFaceSturdy(mundo, onde, lado);
	}

	/** Onde ela se estica: o lugar do meio e o lado da cabeceira. */
	private record Vao(BlockPos meio, Direction cabeceira) {}

	/** O item acha o vão sozinho: vale clicar no chão entre os apoios ou em qualquer lado de um deles. */
	private static final class Enrolada extends BlockItem {
		private Enrolada(Block bloco, Properties propriedades) {
			super(bloco, propriedades);
		}

		@Override
		public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext onde) {
			final Vao v = vao(onde);
			if (v != null)
				return BlockPlaceContext.at(onde, v.meio(), onde.getClickedFace());
			if (onde.getPlayer() instanceof ServerPlayer p)
				p.displayClientMessage(Textos.t("rede.sem_lugar").withStyle(ChatFormatting.GRAY), true);
			return null;
		}
	}

	/** Primeiro a fila que passa pelo lugar clicado, de preferência a que atravessa o olhar; depois as que saem do apoio clicado. */
	private static @Nullable Vao vao(BlockPlaceContext onde) {
		final Direction olhar = onde.getHorizontalDirection();
		final BlockPos aqui = onde.getClickedPos(), clicado = aqui.relative(onde.getClickedFace().getOpposite());
		Vao v = fila(onde, aqui, olhar.getClockWise());
		if (v == null)
			v = fila(onde, aqui, olhar);
		for (Direction d : new Direction[] { olhar.getClockWise(), olhar.getCounterClockWise(), olhar, olhar.getOpposite() })
			if (v == null && !onde.replacingClickedOnBlock())
				v = fila(onde, clicado.relative(d), d);
		return v;
	}

	/** Exatamente três lugares livres em fila, com um apoio de cada lado. A cabeceira fica do lado para onde a pessoa olha. */
	private static @Nullable Vao fila(BlockPlaceContext onde, BlockPos aqui, Direction rumo) {
		int atras = 0, adiante = 0;
		while (atras < 3 && livre(onde, aqui.relative(rumo, -atras - 1)))
			atras++;
		while (adiante < 3 && livre(onde, aqui.relative(rumo, adiante + 1)))
			adiante++;
		if (!livre(onde, aqui) || atras + adiante != 2)
			return null;
		final Level mundo = onde.getLevel();
		final BlockPos a = aqui.relative(rumo, -atras - 1), b = aqui.relative(rumo, adiante + 1);
		if (!apoio(mundo, a, mundo.getBlockState(a), rumo) || !apoio(mundo, b, mundo.getBlockState(b), rumo.getOpposite()))
			return null;
		final boolean avesso = Vec3.directionFromRotation(0, onde.getRotation()).dot(rumo.getUnitVec3()) < 0;
		return new Vao(aqui.relative(rumo, adiante - 1), avesso ? rumo.getOpposite() : rumo);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext onde) {
		for (Direction d : new Direction[] { onde.getHorizontalDirection().getClockWise(), onde.getHorizontalDirection() }) {
			final Vao v = fila(onde, onde.getClickedPos(), d);
			if (v != null && v.meio().equals(onde.getClickedPos()))
				return defaultBlockState().setValue(FACING, v.cabeceira());
		}
		return null;
	}

	private static boolean livre(BlockPlaceContext onde, BlockPos lugar) {
		return onde.getLevel().isLoaded(lugar) && onde.getLevel().getFluidState(lugar).isEmpty() && onde.getLevel().getBlockState(lugar).canBeReplaced(onde);
	}

	@Override
	public void setPlacedBy(Level mundo, BlockPos onde, BlockState estado, @Nullable LivingEntity quem, ItemStack item) {
		estender(mundo, meio(onde, estado), estado.getValue(FACING));
	}

	/** Põe as três partes no mundo, sem olhar os apoios. */
	public static void estender(Level mundo, BlockPos meio, Direction cabeceira) {
		for (Parte p : Parte.values())
			mundo.setBlock(meio.relative(cabeceira, p.ordinal() - 1), REDE.defaultBlockState().setValue(FACING, cabeceira).setValue(PARTE, p), UPDATE_ALL | UPDATE_KNOWN_SHAPE);
	}

	/** Uma parte não fica sem a vizinha, e a ponta não fica sem o apoio. */
	@Override
	protected BlockState updateShape(BlockState estado, LevelReader mundo, ScheduledTickAccess agenda, BlockPos onde, Direction lado, BlockPos doVizinho, BlockState vizinho,
			RandomSource sorte) {
		final Direction rumo = estado.getValue(FACING);
		if (lado.getAxis() != rumo.getAxis())
			return estado;
		final int i = estado.getValue(PARTE).ordinal() + (lado == rumo ? 1 : -1);
		final boolean firme = i < 0 || i > 2 ? apoio(mundo, doVizinho, vizinho, lado.getOpposite())
				: vizinho.is(this) && vizinho.getValue(FACING) == rumo && vizinho.getValue(PARTE).ordinal() == i;
		return firme ? estado : Blocks.AIR.defaultBlockState();
	}

	/** O item é do meio. No criativo nada cai: quem quebra uma ponta tira o meio junto, sem deixar o item. */
	@Override
	public BlockState playerWillDestroy(Level mundo, BlockPos onde, BlockState estado, Player quem) {
		final BlockPos meio = meio(onde, estado);
		if (!mundo.isClientSide() && quem.preventsBlockDrops() && !meio.equals(onde) && eMeio(mundo.getBlockState(meio)))
			mundo.setBlock(meio, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
		return super.playerWillDestroy(mundo, onde, estado, quem);
	}

	// ---------------------------------------------------------------- usar

	@Override
	protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos onde, Player jogador, BlockHitResult mira) {
		if (jogador.isSecondaryUseActive())
			return InteractionResult.PASS;
		if (mundo instanceof ServerLevel m && jogador instanceof ServerPlayer p)
			Cochilo.usar(m, meio(onde, estado), p);
		return InteractionResult.SUCCESS;
	}

	/** Quem cai nela se machuca metade e quica, como na cama. */
	@Override
	public void fallOn(Level mundo, BlockState estado, BlockPos onde, Entity quem, double altura) {
		super.fallOn(mundo, estado, onde, quem, altura * 0.5);
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter mundo, Entity quem) {
		final Vec3 v = quem.getDeltaMovement();
		if (quem.isSuppressingBounce() || v.y >= 0)
			super.updateEntityMovementAfterFallOn(mundo, quem);
		else
			quem.setDeltaMovement(v.x, -v.y * 0.66 * (quem instanceof LivingEntity ? 1 : 0.8), v.z);
	}

	// ---------------------------------------------------------------- o de sempre

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
		estados.add(FACING, PARTE);
	}

	@Override
	protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return FORMAS.get(estado.getValue(PARTE)).get(estado.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState estado, BlockGetter mundo, BlockPos onde, CollisionContext quem) {
		return quem instanceof EntityCollisionContext c && c.getEntity() instanceof LivingEntity v && v.isSleeping() ? DE_QUEM_DORME
				: CHAO.get(estado.getValue(PARTE)).get(estado.getValue(FACING));
	}

	@Override
	protected BlockState rotate(BlockState estado, Rotation giro) {
		return estado.setValue(FACING, giro.rotate(estado.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState estado, Mirror espelho) {
		return estado.rotate(espelho.getRotation(estado.getValue(FACING)));
	}

	@Override
	protected boolean isPathfindable(BlockState estado, PathComputationType tipo) {
		return false;
	}
}
