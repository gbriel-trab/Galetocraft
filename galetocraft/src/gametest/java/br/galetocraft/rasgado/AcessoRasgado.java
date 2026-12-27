package br.galetocraft.rasgado;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/** O que só o pacote do mapa rasgado enxerga, para as provas. */
public final class AcessoRasgado {
	private AcessoRasgado() {}

	/** O papel de um chão de verdade (o do gerador do Minecraft com esta semente), mesmo que o mundo aberto seja plano. */
	public static Rascunho deVerdade(ServerLevel mundo, long semente, BlockPos daqui, List<BlockPos> vilas, long sorte) {
		final var r = mundo.registryAccess();
		final var biomas = MultiNoiseBiomeSource.createFromPreset(r.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		final Sondagem s = new Sondagem(new NoiseBasedChunkGenerator(biomas, r.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD)),
				RandomState.create(r, NoiseGeneratorSettings.OVERWORLD, semente), LevelHeightAccessor.create(-64, 384), PalettedContainerFactory.create(r));
		return Procura.comecar(s, RasgadoRegras.N::jeito, daqui, vilas, 63, sorte).join().orElseThrow();
	}

	/** O mesmo desenho, com o canto noutro lugar do mundo. */
	public static Rascunho em(Rascunho r, BlockPos canto, BlockPos origem, int tesouro) {
		return new Rascunho(r.semente(), origem, canto, r.xis(), r.casa(), r.desenho(), r.ordem(), tesouro, false);
	}

	/** Os primeiros pedaços deste papel, caídos na mesa. */
	public static Mesa soltos(Rascunho r, int quantos) {
		Mesa m = Mesa.VAZIA;
		for (int i = 0; i < quantos; i++)
			m = m.ganhar(r.ordem() >> 2 * i & 3, RandomSource.create(i * 77L + 3));
		return m;
	}

	public static Mesa fechada() {
		return new Mesa(15, IntStream.range(0, Mesa.PEDACOS).map(p -> Mesa.MOLDURA + p << 5 * p).sum(), true, Optional.empty());
	}

	public static Mesa encaixada(BlockPos canto) {
		return fechada().encaixada(canto);
	}

	public static BlockPos xis(ServerPlayer p) {
		return Rasgado.rascunho(p).xisNoMundo();
	}

	/** O baú que está aqui tem a tampa aberta? */
	public static boolean aberto(ServerLevel mundo, BlockPos onde) {
		return mundo.getBlockEntity(onde) instanceof BauMemoria m && m.aberto();
	}

	public static BlockPos canto(ServerPlayer p) {
		return Rasgado.rascunho(p).canto();
	}

	/** Cada pedaço já no seu lugar da moldura e direito, como se a pessoa os tivesse arrumado. */
	public static int certos() {
		return fechada().arrumacao();
	}
}
