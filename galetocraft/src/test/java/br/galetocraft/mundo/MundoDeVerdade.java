package br.galetocraft.mundo;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/** O mapa de biomas do Minecraft de uma semente, sem abrir o jogo: para medir em muitos mundos a que distância as coisas ficam. */
public final class MundoDeVerdade {
	private static final HolderLookup.Provider REGISTROS = VanillaRegistries.createLookup();
	private static final BiomeSource BIOMAS = MultiNoiseBiomeSource
			.createFromPreset(REGISTROS.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));

	private final Climate.Sampler clima;

	public MundoDeVerdade(long semente) {
		clima = RandomState.create(REGISTROS, NoiseGeneratorSettings.OVERWORLD, semente).sampler();
	}

	/** O nome do bioma na superfície deste ponto ("minecraft:savanna"). */
	public String bioma(int x, int z) {
		return nome(BIOMAS.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(319), QuartPos.fromBlock(z), clima));
	}

	/** Onde quem chega ao mundo aparece, mais ou menos: é de lá que as distâncias se contam. */
	public BlockPos comeco() {
		return clima.findSpawnPosition();
	}

	private static String nome(Holder<Biome> b) {
		return b.unwrapKey().orElseThrow().identifier().toString();
	}

	/** Procura como no jogo. Só entende biomas pelo nome, não por grupo. */
	public Map<String, BlockPos> procurar(BlockPos daqui, int desde, int raio, int separados, int folga, Map<String, List<String>> lugares) {
		final BuscaDeLugares<String> b = new BuscaDeLugares<>(daqui.getX(), daqui.getZ(), desde, raio, separados, folga,
				lugares.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> Set.copyOf(e.getValue()))), this::bioma);
		while (!b.acabou())
			b.andar();
		return new TreeMap<>(b.achados());
	}

	/** Que parte do chão em volta (de quatro em quatro blocos, até este raio) é de um destes biomas. */
	public double parte(BlockPos onde, int raio, List<String> biomas) {
		int dentro = 0, todos = 0;
		for (int x = -raio; x <= raio; x += 4)
			for (int z = -raio; z <= raio; z += 4)
				if (x * x + z * z <= raio * raio) {
					todos++;
					if (biomas.contains(bioma(onde.getX() + x, onde.getZ() + z)))
						dentro++;
				}
		return dentro / (double) todos;
	}
}
