package br.galetocraft.vila;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.Caminho;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Anda como gente: só sobe em degrau e em meia laje, ou se o chão continua lá em cima (rua de ladeira, barranco). Balcão, caixote,
 * canteiro, beira de poço e móvel baixo (o cortador de pedra, que dá no tampo do balcão) ela contorna; em cima de sebe e de caldeirão não
 * anda nem vindo de um barranco da mesma altura. O gerador das vilas confere os caminhos com esta mesma regra
 * (ferramentas/vilas/montagem.py). Com uma Rinha no largo, ela dá a volta por fora da roda; num concurso de canto, por trás de quem julga.
 */
final class PassoDeGente extends WalkNodeEvaluator {
	private static final TagKey<Block> CHAO = TagKey.create(Registries.BLOCK, GaletocraftMod.id("chao_de_rua"));
	/** Subir custa mais que dar a volta: ninguém passa por cima de um banco que se contorna em dois passos. */
	private static final float CUSTO = 3;
	/** Até aqui do meio da luta é a roda. Cada passo dentro dela custa tanto que a volta por fora sai sempre mais barata. */
	private static final double RODA = 9;
	private static final float CUSTO_DA_RODA = 10, CUSTO_DA_FRENTE = 60;

	private final BlockPos.MutableBlockPos aqui = new BlockPos.MutableBlockPos();
	/** O meio da luta que acontece no largo dela, ou null. */
	private @Nullable Vec3 luta;
	/** E o concurso de canto, ou null. */
	private LugarMemoria.@Nullable Show show;

	@Override
	public void prepare(PathNavigationRegion regiao, Mob quem) {
		super.prepare(regiao, quem);
		final Rotina r = quem instanceof PovoEntity p ? p.rotina : null;
		luta = r == null ? null : r.luta();
		show = r == null ? null : r.show();
	}

	static GroundPathNavigation navegacao(Mob quem, Level mundo) {
		return new Caminho(quem, mundo) {
			@Override
			protected PathFinder createPathFinder(int nos) {
				nodeEvaluator = new PassoDeGente();
				return new PathFinder(nodeEvaluator, nos);
			}

			/** Na beira da água ela vai pelo meio do bloco, sem cortar a quina. */
			@Override
			public boolean canCutCorner(PathType tipo) {
				return tipo != PathType.WATER_BORDER && super.canCutCorner(tipo);
			}
		};
	}

	@Override
	protected @Nullable Node findAcceptedNode(int x, int y, int z, int sobe, double daqui, Direction lado, PathType tipo) {
		final Node n = super.findAcceptedNode(x, y, z, sobe, daqui, lado, tipo);
		final float passo = mob.maxUpStep();
		if (n == null || n.costMalus < 0)
			return n;
		final BlockPos chao = new BlockPos(n.x, n.y - 1, n.z);
		final BlockState b = currentContext.getBlockState(chao);
		if (balcao(chao, b) || b.is(BlockTags.LEAVES) || b.is(BlockTags.CAULDRONS))
			return null;
		if (luta != null && Math.hypot(n.x + 0.5 - luta.x, n.z + 0.5 - luta.z) < RODA)
			n.costMalus = Math.max(n.costMalus, show != null && show.tapa(n.x + 0.5, n.z + 0.5) ? CUSTO_DA_FRENTE : CUSTO_DA_RODA);
		if (n.y - daqui <= passo)
			return n;
		if (getFloorLevel(new BlockPos(n.x, n.y, n.z)) - daqui <= passo)
			return b.is(BlockTags.SLABS) || b.is(CHAO) || b.is(BlockTags.SNOW) ? n : null;
		if (!b.is(CHAO) || !b.is(BlockTags.STAIRS) && !currentContext.getBlockState(chao.relative(lado)).is(CHAO))
			return null;
		n.costMalus = Math.max(n.costMalus, CUSTO);
		return n;
	}

	/**
	 * Folha de janela aberta e encostada na parede não fecha o caminho: quem anda pelo meio do bloco nem toca nela. Já a mesa das casas (o
	 * andaime) fecha: para o jogo ela é vazada, e quem fosse por ela subia pelos pés e acabava em pé em cima da vela.
	 */
	@Override
	public PathType getPathType(PathfindingContext c, int x, int y, int z) {
		if (c.getBlockState(aqui.set(x, y, z)).is(Blocks.SCAFFOLDING))
			return PathType.BLOCKED;
		final PathType tipo = super.getPathType(c, x, y, z);
		if (tipo == PathType.TRAPDOOR && encostada(c, new BlockPos(x, y, z)))
			return c.getPathTypeFromState(x, y - 1, z) == PathType.BLOCKED ? checkNeighbourBlocks(c, x, y, z, PathType.WALKABLE) : PathType.OPEN;
		return tipo == PathType.DANGER_TRAPDOOR && encostada(c, new BlockPos(x, y - 1, z)) ? PathType.OPEN : tipo;
	}

	private static boolean encostada(PathfindingContext c, BlockPos onde) {
		final BlockState b = c.getBlockState(onde);
		if (!(b.getBlock() instanceof TrapDoorBlock) || !b.getValue(TrapDoorBlock.OPEN))
			return false;
		final BlockPos parede = onde.relative(b.getValue(TrapDoorBlock.FACING).getOpposite());
		return c.getPathTypeFromState(parede.getX(), parede.getY(), parede.getZ()) == PathType.BLOCKED;
	}

	/** O balcão inteiro: a banca e o que está encostado nela na mesma altura. Ninguém pisa ali, nem vindo de um banquinho que dê no tampo. */
	private boolean balcao(BlockPos chao, BlockState b) {
		if (b.getBlock() instanceof BancaBlock)
			return true;
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (currentContext.getBlockState(chao.relative(d)).getBlock() instanceof BancaBlock)
				return true;
		return false;
	}
}
