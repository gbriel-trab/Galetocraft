package br.galetocraft.vila;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.BambooFeature;
import net.minecraft.world.level.levelgen.feature.BlockBlobFeature;
import net.minecraft.world.level.levelgen.feature.BlockColumnFeature;
import net.minecraft.world.level.levelgen.feature.DesertWellFeature;
import net.minecraft.world.level.levelgen.feature.DripstoneClusterFeature;
import net.minecraft.world.level.levelgen.feature.FallenTreeFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.LargeDripstoneFeature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.PointedDripstoneFeature;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.VegetationPatchFeature;
import net.minecraft.world.level.levelgen.feature.VinesFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * O terreno de uma vila é uma clareira: enquanto o mundo nasce, o Minecraft não põe nela nem poça de lava, nem árvore no meio da rua,
 * nem bambu na varanda, nem cacto na frente da porta, nem carvão no calçamento: os veios nascem depois das casas e comeriam a pedra
 * delas. No pé de uma montanha oca, nem estalagmite na rua, que a caverna espalharia por ali. Muda que alguém planta depois cresce
 * como em qualquer lugar.
 */
public final class Clareira {
	/** O lago ocupa um quadrado de 16 blocos, a partir do canto. */
	private static final int LAGO = 15;
	/** As construções que nascem sozinhas longe das vilas: também não querem árvore no meio. */
	private static final net.minecraft.tags.TagKey<net.minecraft.world.level.levelgen.structure.Structure> SOLTAS = net.minecraft.tags.TagKey.create(Registries.STRUCTURE,
			br.galetocraft.GaletocraftMod.id("solta"));
	/** Até onde abaixo do chão da vila isto ainda importa: um lago a mais que isto fica escondido na pedra. */
	private static final int FUNDO = 12;
	/** O registro da rua só guarda a altura de onde ela sai; daí ela sobe ou desce com o morro. */
	private static final int LADEIRA = 24;
	/** Quanto espaço quem anda na rua precisa por cima do chão. */
	private static final int LIVRE = 4;

	/** Os lotes e as ruas em volta de um pedaço de mundo que está nascendo; em rente, a rua não passa da altura de quem anda nela. */
	private record EmVolta(WeakReference<WorldGenRegion> regiao, List<BoundingBox> pecas, List<BoundingBox> rente) {}

	/** O último pedaço de que cada linha de trabalho cuidou: ele pergunta trezentas vezes, uma para cada veio e cada moita, e a resposta é a mesma. */
	private static final ThreadLocal<EmVolta> ULTIMO = new ThreadLocal<>();

	private Clareira() {}

	/** Isto que o Minecraft ia pôr aqui cairia numa vila? */
	public static boolean impede(Feature<?> oQue, WorldGenLevel mundo, BlockPos onde) {
		final int folga = folga(oQue);
		if (folga < 0 || !(mundo instanceof WorldGenRegion regiao))
			return false;
		final EmVolta e = emVolta(regiao);
		return bate(gruta(oQue) < 0 ? e.pecas : e.rente, area(oQue, onde, folga)); // a gruta que passa embaixo da rua fica como é
	}

	private static EmVolta emVolta(WorldGenRegion regiao) {
		EmVolta e = ULTIMO.get();
		if (e == null || e.regiao.get() != regiao) {
			final List<StructurePiece> pecas = ChunkPos.rangeClosed(regiao.getCenter(), 1).flatMap(c -> vilas(regiao, c.x, c.z)).distinct()
					.flatMap(s -> s.getPieces().stream()).toList();
			e = new EmVolta(new WeakReference<>(regiao), pecas.stream().map(Clareira::terreno).toList(), pecas.stream().flatMap(Clareira::rente).toList());
			ULTIMO.set(e);
		}
		return e;
	}

	/** A quantos blocos da vila isto ainda atrapalha: a copa passa por cima da cerca, o lago come a beira. -1: não atrapalha. */
	static int folga(Feature<?> oQue) {
		return switch (oQue) {
			case LakeFeature f -> 3;
			case SpringFeature f -> 6;
			case TreeFeature f -> 4;
			case AbstractHugeMushroomFeature f -> 4;
			case FallenTreeFeature f -> 6;
			case BlockBlobFeature f -> 3;
			case DesertWellFeature f -> 3;
			case BambooFeature f -> 1;
			case BlockColumnFeature f -> 1; // o cacto do mato, que nasceria na frente da porta, e a cana
			case VinesFeature f -> 0;
			case OreFeature f -> 12; // o maior veio, o de granito, vai até aí para cada lado
			case PointedDripstoneFeature f -> 3; // com a pedra de gotejamento que se espalha em volta
			case DripstoneClusterFeature f -> 8;
			case LargeDripstoneFeature f -> 12;
			case VegetationPatchFeature f -> 8; // o musgo e a poça de barro
			default -> -1;
		};
	}

	/**
	 * Enfeite de caverna: até onde, para baixo de onde começa, ele procura o chão. Numa encosta oca, o Minecraft o põe até no chão que a
	 * vila aplainou, porque ali ainda é bioma de caverna; e a coluna grande vem antes da casa, que nasce em volta dela. -1: não é de caverna.
	 */
	private static int gruta(Feature<?> oQue) {
		return switch (oQue) {
			case PointedDripstoneFeature f -> 1;
			case VegetationPatchFeature f -> 5;
			case DripstoneClusterFeature f -> 12;
			case LargeDripstoneFeature f -> 30;
			default -> -1;
		};
	}

	/** O chão que isto toma, com a folga em volta, e o que ele tem de altura até bater na vila. */
	static BoundingBox area(Feature<?> oQue, BlockPos onde, int folga) {
		final int mais = oQue instanceof LakeFeature ? LAGO : 0, gruta = gruta(oQue);
		return new BoundingBox(onde.getX() - folga, onde.getY() - Math.max(gruta, 0), onde.getZ() - folga,
				onde.getX() + mais + folga, onde.getY() + (gruta < 0 ? FUNDO : 1), onde.getZ() + mais + folga);
	}

	/** As vilas que passam por este pedaço do mundo que está nascendo. */
	static Stream<StructureStart> vilas(WorldGenRegion regiao, int x, int z) {
		final var registro = regiao.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		return regiao.getChunk(x, z).getAllReferences().entrySet().stream().filter(e -> registro.wrapAsHolder(e.getKey()).is(Vilas.ETIQUETA)
				|| registro.wrapAsHolder(e.getKey()).is(SOLTAS))
				.flatMap(e -> e.getValue().longStream().mapToObj(ChunkPos::new).filter(c -> regiao.hasChunk(c.x, c.z))
						.map(c -> regiao.getChunk(c.x, c.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey())))
				.filter(s -> s != null && s.isValid());
	}

	private static BoundingBox terreno(StructurePiece p) {
		return p instanceof PoolElementStructurePiece q && Nivel.ehRua(q) ? p.getBoundingBox().inflatedBy(0, LADEIRA, 0) : p.getBoundingBox();
	}

	/** O lote inteiro; da rua, um quadrado na altura certa em cada aviso que ela deixou ao morro ({@link Nivel#medir}). */
	private static Stream<BoundingBox> rente(StructurePiece p) {
		final int lado = Nivel.LARGURA / 2;
		return p instanceof PoolElementStructurePiece q && Nivel.ehRua(q)
				? q.getJunctions().stream().map(j -> new BoundingBox(j.getSourceX() - lado, j.getSourceGroundY() - 1, j.getSourceZ() - lado,
						j.getSourceX() + lado, j.getSourceGroundY() + LIVRE, j.getSourceZ() + lado))
				: Stream.of(p.getBoundingBox());
	}

	/** Conta peça por peça: o mato entre um quintal e outro continua mato. */
	static boolean bate(List<BoundingBox> pecas, BoundingBox dele) {
		for (BoundingBox p : pecas)
			if (p.intersects(dele))
				return true;
		return false;
	}
}
