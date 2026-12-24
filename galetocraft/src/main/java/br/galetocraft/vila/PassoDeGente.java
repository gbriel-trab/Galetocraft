package br.galetocraft.vila;

import br.galetocraft.GaletocraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.jspecify.annotations.Nullable;

/**
 * Anda como gente: só sobe em degrau e em meia laje, ou se o chão continua lá em cima (rua de ladeira, barranco). Balcão, caixote,
 * canteiro, beira de poço e móvel baixo (o cortador de pedra, que dá no tampo do balcão) ela contorna. O gerador das vilas confere os
 * caminhos com esta mesma regra (ferramentas/vilas/montagem.py).
 */
final class PassoDeGente extends WalkNodeEvaluator {
	private static final TagKey<Block> CHAO = TagKey.create(Registries.BLOCK, GaletocraftMod.id("chao_de_rua"));
	/** Subir custa mais que dar a volta: ninguém passa por cima de um banco que se contorna em dois passos. */
	private static final float CUSTO = 3;

	static GroundPathNavigation navegacao(Mob quem, Level mundo) {
		return new GroundPathNavigation(quem, mundo) {
			@Override
			protected PathFinder createPathFinder(int nos) {
				nodeEvaluator = new PassoDeGente();
				return new PathFinder(nodeEvaluator, nos);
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
		if (balcao(chao, b))
			return null;
		if (n.y - daqui <= passo)
			return n;
		if (getFloorLevel(new BlockPos(n.x, n.y, n.z)) - daqui <= passo)
			return b.is(BlockTags.SLABS) || b.is(CHAO) || b.is(BlockTags.SNOW) ? n : null;
		if (!b.is(CHAO) || !b.is(BlockTags.STAIRS) && !currentContext.getBlockState(chao.relative(lado)).is(CHAO))
			return null;
		n.costMalus = Math.max(n.costMalus, CUSTO);
		return n;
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
