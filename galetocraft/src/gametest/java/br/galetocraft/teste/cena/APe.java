package br.galetocraft.teste.cena;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.vila.BancaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Por onde a gente das vilas anda, numa conta à parte da do Minecraft: serve para dizer onde um caminho acaba e por quê. */
final class APe {
	private static final TagKey<Block> CHAO = TagKey.create(Registries.BLOCK, GaletocraftMod.id("chao_de_rua"));

	/** @param sobe quantos blocos se sobe de uma vez (gente: 1). @param soChao só sobe no que é chão. @param margem anda encostado na água */
	record Jeito(int sobe, boolean soChao, boolean margem) {
		static final Jeito GENTE = new Jeito(1, true, true);

		Jeito sobe(int quanto) {
			return new Jeito(quanto, soChao, margem);
		}
	}

	private final ServerLevel m;
	private final BoundingBox ate;
	private final Jeito jeito;

	private APe(ServerLevel m, BoundingBox ate, Jeito jeito) {
		this.m = m;
		this.ate = ate;
		this.jeito = jeito;
	}

	/** Todo lugar a que se chega saindo daqui, sem passar desta caixa. */
	static Set<BlockPos> alcance(ServerLevel m, BlockPos de, BoundingBox ate, Jeito jeito) {
		final APe a = new APe(m, ate, jeito);
		final Set<BlockPos> visto = new HashSet<>(List.of(de));
		final Deque<BlockPos> fila = new ArrayDeque<>(visto);
		while (!fila.isEmpty()) {
			final BlockPos aqui = fila.poll();
			for (Direction d : Direction.Plane.HORIZONTAL) {
				final BlockPos ali = a.passo(aqui, d);
				if (ali != null && ate.isInside(ali) && visto.add(ali))
					fila.add(ali);
			}
		}
		return visto;
	}

	private BlockPos passo(BlockPos aqui, Direction d) {
		final BlockPos lado = aqui.relative(d);
		if (cabe(lado))
			return lado;
		for (int y = 1; y <= jeito.sobe && livre(aqui.above(y + 1)); y++)
			if (cabe(lado.above(y)))
				return podeSubir(lado.above(y - 1), d) ? lado.above(y) : null;
		if (livre(lado) && livre(lado.above()))
			for (int y = 1; y <= 3 && livre(lado.below(y)); y++)
				if (cabe(lado.below(y)))
					return lado.below(y);
		return null;
	}

	private boolean podeSubir(BlockPos chao, Direction d) {
		final BlockState b = m.getBlockState(chao);
		final boolean meio = b.getCollisionShape(m, chao).max(Direction.Axis.Y) <= 0.6;
		return !jeito.soChao || b.is(BlockTags.STAIRS) || meio && b.is(BlockTags.SLABS) || b.is(CHAO) && (meio || m.getBlockState(chao.relative(d)).is(CHAO));
	}

	/** Porta, porteira e folha de janela abertas deixam passar: a folha fica encostada na parede. */
	private boolean livre(BlockPos p) {
		final BlockState b = m.getBlockState(p);
		return b.getFluidState().isEmpty() && (b.getBlock() instanceof DoorBlock || b.getBlock() instanceof FenceGateBlock || b.getBlock() instanceof TrapDoorBlock ? b.getValue(BlockStateProperties.OPEN)
				: b.getCollisionShape(m, p).max(Direction.Axis.Y) < 0.2);
	}

	private boolean cabe(BlockPos p) {
		final double chao = m.getBlockState(p.below()).getCollisionShape(m, p.below()).max(Direction.Axis.Y);
		return chao >= 0.5 && chao <= 1 && livre(p) && livre(p.above()) && !balcao(p.below()) && (jeito.margem || !naMargem(p));
	}

	/** Em cima da banca, e do que está encostado nela na mesma altura, ninguém pisa. */
	private boolean balcao(BlockPos p) {
		return m.getBlockState(p).getBlock() instanceof BancaBlock || Direction.Plane.HORIZONTAL.stream().anyMatch(d -> m.getBlockState(p.relative(d)).getBlock() instanceof BancaBlock);
	}

	private boolean naMargem(BlockPos p) {
		return BlockPos.betweenClosedStream(p.offset(-1, -1, -1), p.offset(1, 1, 1)).anyMatch(q -> m.getFluidState(q).is(FluidTags.WATER));
	}
}
