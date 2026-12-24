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
import net.minecraft.world.level.levelgen.feature.FallenTreeFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.VinesFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * O terreno de uma vila é uma clareira: enquanto o mundo nasce, o Minecraft não põe nela nem poça de lava, nem árvore no meio da rua,
 * nem bambu na varanda, nem cacto na frente da porta, nem carvão no calçamento: os veios nascem depois das casas e comeriam a pedra
 * delas. Muda que alguém planta depois cresce como em qualquer lugar.
 */
public final class Clareira {
	/** O lago ocupa um quadrado de 16 blocos, a partir do canto. */
	private static final int LAGO = 15;
	/** Até onde abaixo do chão da vila isto ainda importa: um lago a mais que isto fica escondido na pedra. */
	private static final int FUNDO = 12;
	/** O registro da rua só guarda a altura de onde ela sai; daí ela sobe ou desce com o morro. */
	private static final int LADEIRA = 24;

	/** Os lotes e as ruas em volta de um pedaço de mundo que está nascendo. */
	private record EmVolta(WeakReference<WorldGenRegion> regiao, List<BoundingBox> pecas) {}

	/** O último pedaço de que cada linha de trabalho cuidou: ele pergunta trezentas vezes, uma para cada veio e cada moita, e a resposta é a mesma. */
	private static final ThreadLocal<EmVolta> ULTIMO = new ThreadLocal<>();

	private Clareira() {}

	/** Isto que o Minecraft ia pôr aqui cairia numa vila? */
	public static boolean impede(Feature<?> oQue, WorldGenLevel mundo, BlockPos onde) {
		final int folga = folga(oQue);
		return folga >= 0 && mundo instanceof WorldGenRegion regiao && bate(emVolta(regiao), area(oQue, onde, folga));
	}

	private static List<BoundingBox> emVolta(WorldGenRegion regiao) {
		EmVolta e = ULTIMO.get();
		if (e == null || e.regiao.get() != regiao) {
			final ChunkPos meio = regiao.getCenter();
			e = new EmVolta(new WeakReference<>(regiao), ChunkPos.rangeClosed(meio, 1).flatMap(c -> vilas(regiao, c.x, c.z)).distinct()
					.flatMap(s -> s.getPieces().stream()).map(Clareira::terreno).toList());
			ULTIMO.set(e);
		}
		return e.pecas;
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
			default -> -1;
		};
	}

	/** O chão que isto toma, com a folga em volta, e o que ele tem de altura até bater na vila. */
	static BoundingBox area(Feature<?> oQue, BlockPos onde, int folga) {
		final int mais = oQue instanceof LakeFeature ? LAGO : 0;
		return new BoundingBox(onde.getX() - folga, onde.getY(), onde.getZ() - folga, onde.getX() + mais + folga, onde.getY() + FUNDO, onde.getZ() + mais + folga);
	}

	/** As vilas que passam por este pedaço do mundo que está nascendo. */
	static Stream<StructureStart> vilas(WorldGenRegion regiao, int x, int z) {
		final var registro = regiao.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		return regiao.getChunk(x, z).getAllReferences().entrySet().stream().filter(e -> registro.wrapAsHolder(e.getKey()).is(Vilas.ETIQUETA))
				.flatMap(e -> e.getValue().longStream().mapToObj(ChunkPos::new).filter(c -> regiao.hasChunk(c.x, c.z))
						.map(c -> regiao.getChunk(c.x, c.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey())))
				.filter(s -> s != null && s.isValid());
	}

	private static BoundingBox terreno(StructurePiece p) {
		return p instanceof PoolElementStructurePiece q && Nivel.ehRua(q) ? p.getBoundingBox().inflatedBy(0, LADEIRA, 0) : p.getBoundingBox();
	}

	/** Conta peça por peça: o mato entre um quintal e outro continua mato. */
	static boolean bate(List<BoundingBox> pecas, BoundingBox dele) {
		for (BoundingBox p : pecas)
			if (p.intersects(dele))
				return true;
		return false;
	}
}
