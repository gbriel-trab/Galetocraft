package br.galetocraft.vila;

import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * O povo varre: nem a neve com que o mundo nasce, nem a nevasca, assenta na rua, na praça e na roda de uma vila. No quintal, na sebe e na
 * copa das árvores ela fica. O que é calçada sai das próprias plantas (etiqueta galetocraft:calcada, escrita por ferramentas/vilas/obra.py).
 */
public final class Varrida {
	private static final TagKey<Block> CALCADA = TagKey.create(Registries.BLOCK, GaletocraftMod.id("calcada"));
	/** O chão é a primeira camada da praça e a quarta dos lotes; muito acima disto, tábua e pedra são sótão, muro e chaminé. */
	private static final int ALTO = 5;

	private Varrida() {}

	/** A neve que o Minecraft ia pôr aqui cairia na calçada de uma vila? */
	public static boolean varrida(LevelReader mundo, BlockPos neve) {
		return mundo.getBlockState(neve.below()).is(CALCADA) && vilas(mundo, neve).flatMap(s -> s.getPieces().stream())
				.anyMatch(p -> noChao(p.getBoundingBox(), p instanceof PoolElementStructurePiece q && Nivel.ehRua(q), neve));
	}

	private static Stream<StructureStart> vilas(LevelReader mundo, BlockPos onde) {
		if (mundo instanceof WorldGenRegion nascendo)
			return Clareira.vilas(nascendo, onde.getX() >> 4, onde.getZ() >> 4);
		return mundo instanceof ServerLevel pronto ? Stream.ofNullable(Vilas.comeco(pronto, onde)) : Stream.empty();
	}

	/** Esta altura é a do chão desta peça? A rua sobe e desce com o morro, e nunca tem telhado. */
	static boolean noChao(BoundingBox peca, boolean rua, BlockPos neve) {
		return neve.getX() >= peca.minX() && neve.getX() <= peca.maxX() && neve.getZ() >= peca.minZ() && neve.getZ() <= peca.maxZ()
				&& (rua || neve.getY() > peca.minY() && neve.getY() <= peca.minY() + ALTO);
	}
}
