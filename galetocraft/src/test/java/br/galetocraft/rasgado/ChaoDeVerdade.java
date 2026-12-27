package br.galetocraft.rasgado;

import br.galetocraft.mundo.MundoDeVerdade;
import br.galetocraft.rasgado.RasgadoRegras.Jeito;
import net.minecraft.core.Holder;
import net.minecraft.core.IdMapper;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.Strategy;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/** O gerador do próprio Minecraft, sem mundo nenhum aberto: o chão que ele faria com esta semente. */
final class ChaoDeVerdade {
	private ChaoDeVerdade() {}

	/** Aqui os grupos de biomas não existem: vale o nome de cada um. */
	static Jeito jeito(Holder<Biome> bioma) {
		return RasgadoRegras.N.jeito(l -> l.contains(bioma.unwrapKey().orElseThrow().identifier().toString()));
	}

	/** O primeiro ar em cima do chão desta coluna ou, com água, em cima dela: a conta lenta do próprio jogo, uma coluna de cada vez. */
	static int altura(long semente, int x, int z, boolean agua) {
		return gerador().getBaseHeight(x, z, agua ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.OCEAN_FLOOR_WG, LevelHeightAccessor.create(-64, 384), RandomState.create(MundoDeVerdade.REGISTROS, NoiseGeneratorSettings.OVERWORLD, semente));
	}

	private static NoiseBasedChunkGenerator gerador() {
		return new NoiseBasedChunkGenerator(MundoDeVerdade.BIOMAS, MundoDeVerdade.REGISTROS.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD));
	}

	static Sondagem com(long semente) {
		final IdMapper<Holder<Biome>> biomas = new IdMapper<>();
		final var todos = MundoDeVerdade.REGISTROS.lookupOrThrow(Registries.BIOME);
		todos.listElements().forEach(biomas::add);
		return new Sondagem(gerador(),
				RandomState.create(MundoDeVerdade.REGISTROS, NoiseGeneratorSettings.OVERWORLD, semente), LevelHeightAccessor.create(-64, 384),
				new PalettedContainerFactory(Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY), Blocks.AIR.defaultBlockState(), null, Strategy.createForBiomes(biomas), todos.getOrThrow(Biomes.PLAINS), null));
	}
}
