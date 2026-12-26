package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.trabalho.Roca;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jspecify.annotations.Nullable;

/**
 * Os lugares de trabalho de uma vila que nasceu antes de o gerador marcar cada um: procuram-se em volta do poleiro os fornos, as
 * hortas, a água, os lampiões, os barris e as toras, com um chão livre do lado. Um pedaço de mundo de cada vez, uma vez só.
 */
final class Procura {
	/** @param onde onde se fica de pé */
	record Achado(Talento talento, BlockPos onde, Direction lado) {}

	/** Até onde se procura, em pedaços de mundo para cada lado, e em blocos para cima e para baixo do poleiro. */
	private static final int PEDACOS = 2, ALTURA = 8;
	/** Entre dois lugares do mesmo trabalho, e entre dois quaisquer. */
	private static final double DO_MESMO = 5, DE_QUALQUER = 1.5;
	/** Mais do que isto de um trabalho só não faz falta a ninguém. */
	private static final int NO_MAXIMO = 8;

	private final List<Achado> achados = new ArrayList<>();
	private int pedaco;

	/** Olha mais uns pedaços, se ainda faltam, e devolve tudo o que já achou. */
	List<Achado> mais(ServerLevel mundo, PoleiroMemoria casa) {
		final int lado = 2 * PEDACOS + 1;
		for (int i = 0; i < 4 && pedaco < lado * lado; i++, pedaco++)
			olhar(mundo, casa.getBlockPos(), SectionPos.blockToSectionCoord(casa.getBlockPos().getX()) + pedaco % lado - PEDACOS, SectionPos.blockToSectionCoord(casa.getBlockPos().getZ()) + pedaco / lado - PEDACOS);
		return achados;
	}

	private void olhar(ServerLevel mundo, BlockPos meio, int x, int z) {
		if (!mundo.hasChunk(x, z))
			return;
		final var pedaco = mundo.getChunk(x, z);
		for (int y = SectionPos.blockToSectionCoord(meio.getY() - ALTURA); y <= SectionPos.blockToSectionCoord(meio.getY() + ALTURA); y++) {
			final int qual = pedaco.getSectionIndexFromSectionY(y);
			if (qual < 0 || qual >= pedaco.getSectionsCount())
				continue;
			final LevelChunkSection s = pedaco.getSection(qual);
			if (s.hasOnlyAir() || !s.maybeHas(b -> talento(b) != null))
				continue;
			final BlockPos canto = SectionPos.of(x, y, z).origin();
			for (BlockPos p : BlockPos.betweenClosed(canto, canto.offset(15, 15, 15))) {
				final Talento t = talento(s.getBlockState(p.getX() & 15, p.getY() & 15, p.getZ() & 15));
				if (t != null && Math.abs(p.getY() - meio.getY()) <= ALTURA && achados.stream().filter(a -> a.talento == t).count() < NO_MAXIMO)
					emVolta(mundo, t, p.immutable());
			}
		}
	}

	private static @Nullable Talento talento(BlockState s) {
		return s.getBlock() instanceof AbstractFurnaceBlock || s.getBlock() instanceof CampfireBlock ? Talento.FOGO
				: s.getBlock() instanceof LanternBlock || s.getBlock() instanceof CopperBulbBlock ? Talento.ENERGIA
				: s.getBlock() instanceof ComposterBlock || Roca.planta(s) && !s.is(Blocks.BAMBOO) ? Talento.PLANTIO
				: s.is(Blocks.WATER_CAULDRON) || s.getFluidState().is(FluidTags.WATER) && s.getFluidState().isSource() ? Talento.REGA
				: s.getBlock() instanceof BarrelBlock ? Talento.CARGA
				: s.getBlock() instanceof StonecutterBlock ? Talento.MINA
				: s.is(BlockTags.LOGS) && s.getBlock() instanceof RotatedPillarBlock && s.getValue(RotatedPillarBlock.AXIS).isHorizontal() ? Talento.LENHA : null;
	}

	/** De onde se alcança isto: do lado, um passo acima ou, para o que está no alto de um poste, uns degraus abaixo. */
	private void emVolta(ServerLevel mundo, Talento t, BlockPos coisa) {
		final int de = t == Talento.ENERGIA ? -4 : 0, ate = t == Talento.REGA || t == Talento.PLANTIO ? 1 : 0;
		for (Direction d : Direction.Plane.HORIZONTAL)
			for (int dy = ate; dy >= de; dy--) {
				final BlockPos p = coisa.relative(d).above(dy);
				if (!livre(mundo, p) || !achadosLonge(t, p))
					continue;
				achados.add(new Achado(t, p, d.getOpposite()));
				return;
			}
	}

	private static boolean livre(ServerLevel mundo, BlockPos p) {
		return mundo.isLoaded(p) && mundo.getBlockState(p).getCollisionShape(mundo, p).isEmpty() && mundo.getFluidState(p).isEmpty()
				&& mundo.getBlockState(p.above()).getCollisionShape(mundo, p.above()).isEmpty() && mundo.getBlockState(p.below()).isCollisionShapeFullBlock(mundo, p.below())
				&& mundo.canSeeSky(p.above()); // dentro de casa, só quem abre a porta
	}

	private boolean achadosLonge(Talento t, BlockPos p) {
		return achados.stream().noneMatch(a -> a.onde.closerThan(p, a.talento == t ? DO_MESMO : DE_QUALQUER));
	}
}
