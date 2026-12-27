package br.galetocraft.rasgado;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * O chão de um lugar como ele nasceria, sem criar nem carregar nada no mundo: o gerador enche um pedaço solto, que depois se joga fora. Coluna
 * por coluna custaria dez segundos por mapa; assim, os 64 pedaços saem em menos de um, e fora da linha do servidor.
 */
record Sondagem(ChunkGenerator gerador, RandomState sorte, LevelHeightAccessor altura, PalettedContainerFactory fabrica) {
	/** As construções mudam o chão em volta delas, mas perguntar por elas faria o mundo nascer. */
	private static final StructureManager SEM_CONSTRUCOES = new StructureManager(null, null, null) {
		@Override
		public List<StructureStart> startsForStructure(ChunkPos onde, Predicate<Structure> quais) {
			return List.of();
		}
	};

	static Sondagem de(ServerLevel mundo) {
		return new Sondagem(mundo.getChunkSource().getGenerator(), mundo.getChunkSource().randomState(), LevelHeightAccessor.create(mundo.getMinY(), mundo.getHeight()),
				PalettedContainerFactory.create(mundo.registryAccess()));
	}

	/** De cada uma das 256 colunas do pedaço (z * 16 + x): o primeiro ar em cima do chão e, se ali é água, em cima dela. */
	record Chao(int[] chao, int[] agua) {}

	CompletableFuture<Chao> pedaco(ChunkPos onde) {
		final ProtoChunk c = new ProtoChunk(onde, UpgradeData.EMPTY, altura, fabrica, null);
		return gerador.fillFromNoise(Blender.empty(), sorte, SEM_CONSTRUCOES, c).thenApply(pronto -> {
			final int[] chao = new int[256], agua = new int[256];
			for (int i = 0; i < 256; i++) {
				chao[i] = pronto.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, i & 15, i >> 4) + 1;
				agua[i] = pronto.getHeight(Heightmap.Types.WORLD_SURFACE_WG, i & 15, i >> 4) + 1;
			}
			return new Chao(chao, agua);
		});
	}

	/** O bioma da superfície deste ponto. */
	Holder<Biome> bioma(int x, int z) {
		return gerador.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(altura.getMaxY()), QuartPos.fromBlock(z), sorte.sampler());
	}
}
