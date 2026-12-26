package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.jspecify.annotations.Nullable;

/**
 * Acha a vila mais perto sem criar um pedaço sequer de terreno. O lugar das vilas é conta: o mundo é dividido em quadrados, cada
 * quadrado tem no máximo uma de cada conjunto, e a semente diz em que pedaço ela cai. Aqui se refaz essa conta, com as funções do
 * próprio jogo, e se guarda a resposta de cada quadrado.
 */
final class BuscaDeVilas {
	/** Quadrados já resolvidos: por mundo, pelo conjunto e pela posição (vazio = não há vila ali). */
	private static final Map<ResourceKey<Level>, Map<Holder<StructureSet>, Long2ObjectMap<Optional<Vila>>>> SABIDOS = new HashMap<>();
	/** Até quantos quadrados em volta de um jogador se resolve de antemão: cobre uns 1.500 blocos para cada lado. */
	private static final int ANEIS = 2;

	private BuscaDeVilas() {}

	static void registrar() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> SABIDOS.clear());
		// um quadrado por segundo por jogador, bem antes de alguém perguntar
		ServerTickEvents.END_WORLD_TICK.register(mundo -> {
			for (ServerPlayer p : mundo.players())
				if ((mundo.getGameTime() + p.getId()) % 20 == 0)
					adiantar(mundo, p.blockPosition());
		});
	}

	static @Nullable Vila maisPerto(ServerLevel mundo, BlockPos daqui, int raio) {
		return maisPerto(mundo, daqui, raio, List.of());
	}

	/** {@code menos}: o meio do largo das que não contam. */
	static @Nullable Vila maisPerto(ServerLevel mundo, BlockPos daqui, int raio, Collection<BlockPos> menos) {
		Vila melhor = null;
		double menor = (double) raio * raio;
		for (Holder<StructureSet> conjunto : conjuntos(mundo)) {
			final RandomSpreadStructurePlacement lugar = (RandomSpreadStructurePlacement) conjunto.value().placement();
			final int lado = lugar.spacing(), cx = Math.floorDiv(SectionPos.blockToSectionCoord(daqui.getX()), lado), cz = Math.floorDiv(SectionPos.blockToSectionCoord(daqui.getZ()), lado);
			// no anel seguinte nada fica mais perto que isto: aí a conta acaba
			for (int anel = 0; anel <= 64 && (anel < 2 || (anel - 1) * lado * 16.0 < Math.sqrt(menor)); anel++)
				for (int x = -anel; x <= anel; x++)
					for (int z = -anel; z <= anel; z += Math.abs(x) == anel || anel == 0 ? 1 : 2 * anel) {
						final Vila v = quadrado(mundo, conjunto, lugar, cx + x, cz + z);
						final double d = v == null ? Double.MAX_VALUE : distancia(v.praca(), daqui);
						if (d < menor && !menos.contains(v.praca())) {
							menor = d;
							melhor = v;
						}
					}
		}
		return melhor;
	}

	/** No chão, sem contar a altura. */
	private static double distancia(BlockPos a, BlockPos b) {
		final double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
		return dx * dx + dz * dz;
	}

	/** Resolve mais um quadrado em volta deste lugar, se falta algum. */
	static void adiantar(ServerLevel mundo, BlockPos daqui) {
		falta(mundo, daqui, true);
	}

	/** Todos os quadrados em volta deste lugar já estão resolvidos? */
	static boolean pronta(ServerLevel mundo, BlockPos daqui) {
		return !falta(mundo, daqui, false);
	}

	/** Falta resolver algum quadrado em volta? {@code resolve}: se falta, resolve um. */
	private static boolean falta(ServerLevel mundo, BlockPos daqui, boolean resolve) {
		for (Holder<StructureSet> conjunto : conjuntos(mundo)) {
			final RandomSpreadStructurePlacement lugar = (RandomSpreadStructurePlacement) conjunto.value().placement();
			final int lado = lugar.spacing(), cx = Math.floorDiv(SectionPos.blockToSectionCoord(daqui.getX()), lado), cz = Math.floorDiv(SectionPos.blockToSectionCoord(daqui.getZ()), lado);
			for (int anel = 0; anel <= ANEIS; anel++)
				for (int x = -anel; x <= anel; x++)
					for (int z = -anel; z <= anel; z += Math.abs(x) == anel || anel == 0 ? 1 : 2 * anel)
						if (!sabidos(mundo, conjunto).containsKey(ChunkPos.asLong(cx + x, cz + z))) {
							if (resolve)
								quadrado(mundo, conjunto, lugar, cx + x, cz + z);
							return true;
						}
		}
		return false;
	}

	/** Os conjuntos de construções que são vilas nossas neste mundo (nenhum, se quem o criou desligou as construções). */
	private static List<Holder<StructureSet>> conjuntos(ServerLevel mundo) {
		if (!mundo.getServer().getWorldData().worldGenOptions().generateStructures())
			return List.of();
		return mundo.getChunkSource().getGeneratorState().possibleStructureSets().stream().filter(c -> c.value().placement() instanceof RandomSpreadStructurePlacement
				&& c.value().structures().stream().anyMatch(s -> s.structure().is(Vilas.ETIQUETA))).toList();
	}

	private static Long2ObjectMap<Optional<Vila>> sabidos(ServerLevel mundo, Holder<StructureSet> conjunto) {
		return SABIDOS.computeIfAbsent(mundo.dimension(), k -> new HashMap<>()).computeIfAbsent(conjunto, k -> new Long2ObjectOpenHashMap<>());
	}

	private static @Nullable Vila quadrado(ServerLevel mundo, Holder<StructureSet> conjunto, RandomSpreadStructurePlacement lugar, int x, int z) {
		final Long2ObjectMap<Optional<Vila>> sabidos = sabidos(mundo, conjunto);
		final long chave = ChunkPos.asLong(x, z);
		Optional<Vila> v = sabidos.get(chave);
		if (v == null) {
			v = Optional.ofNullable(resolver(mundo, conjunto.value(), lugar, x * lugar.spacing(), z * lugar.spacing()));
			sabidos.put(chave, v);
		}
		return v.orElse(null);
	}

	/** O mesmo sorteio que o jogo faz ao gerar o pedaço (ChunkGenerator.createStructures). */
	private static @Nullable Vila resolver(ServerLevel mundo, StructureSet conjunto, RandomSpreadStructurePlacement lugar, int x, int z) {
		final ChunkGeneratorStructureState estado = mundo.getChunkSource().getGeneratorState();
		final ChunkPos pedaco = lugar.getPotentialStructureChunk(estado.getLevelSeed(), x, z);
		if (!lugar.isStructureChunk(estado, pedaco.x, pedaco.z))
			return null;
		final List<StructureSet.StructureSelectionEntry> restam = new ArrayList<>(conjunto.structures());
		final WorldgenRandom sorte = new WorldgenRandom(new LegacyRandomSource(0));
		sorte.setLargeFeatureSeed(estado.getLevelSeed(), pedaco.x, pedaco.z);
		final Map<String, Set<Holder<Biome>>> climas = new HashMap<>();
		int peso = restam.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
		while (!restam.isEmpty()) {
			int n = restam.size() == 1 && conjunto.structures().size() == 1 ? 0 : sorte.nextInt(peso), i = 0;
			while ((n -= restam.get(i).weight()) >= 0)
				i++;
			final Holder<Structure> qual = restam.get(i).structure();
			final boolean podeSer = climas.computeIfAbsent(Vilas.tamanhoEEstilo(qual)[0], t -> climas(mundo, qual, pedaco)).stream().anyMatch(qual.value().biomes()::contains);
			final Vila v = podeSer ? nasceria(mundo, qual, lugar, pedaco) : null;
			if (v != null)
				return v;
			peso -= restam.remove(i).weight();
		}
		return null;
	}

	private static @Nullable Vila nasceria(ServerLevel mundo, Holder<Structure> qual, RandomSpreadStructurePlacement lugar, ChunkPos pedaco) {
		if (mundo.structureManager().checkStructurePresence(pedaco, qual.value(), lugar, false) == StructureCheckResult.START_NOT_PRESENT)
			return null;
		final var fonte = mundo.getChunkSource();
		return qual.value().findValidGenerationPoint(new Structure.GenerationContext(mundo.registryAccess(), fonte.getGenerator(), fonte.getGenerator().getBiomeSource(),
				fonte.randomState(), mundo.getStructureManager(), mundo.getSeed(), pedaco, mundo, qual.value().biomes()::contains))
				.map(p -> Vilas.vila(mundo, qual, p.position())).orElse(null);
	}

	/**
	 * Uma olhada barata no clima, para não calcular a altura do terreno onde a vila não pode nascer: o jogo pergunta pelo bioma no meio
	 * da praça, e a praça só tem quatro lugares para cair, um para cada giro. Lá no alto do céu o clima é sempre o do chão, nunca o de
	 * uma caverna. As praças de um tamanho têm todas a mesma medida: esta conta vale para todos os povos de uma vez.
	 */
	private static Set<Holder<Biome>> climas(ServerLevel mundo, Holder<Structure> qual, ChunkPos pedaco) {
		final var fonte = mundo.getChunkSource();
		final Climate.Sampler clima = fonte.randomState().sampler();
		final StructurePoolElement praca = ((JigsawStructure) qual.value()).getStartPool().value().getRandomTemplate(RandomSource.create(0));
		return Stream.of(Rotation.values()).map(giro -> {
			final BoundingBox chao = praca.getBoundingBox(mundo.getStructureManager(), pedaco.getWorldPosition(), giro);
			// a mesma conta de JigsawPlacement.addPieces, com o mesmo arredondamento
			return fonte.getGenerator().getBiomeSource().getNoiseBiome((chao.minX() + chao.maxX()) / 2 >> 2, mundo.getMaxY() >> 2, (chao.minZ() + chao.maxZ()) / 2 >> 2, clima);
		}).collect(Collectors.toSet());
	}
}
