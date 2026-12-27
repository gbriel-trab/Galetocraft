package br.galetocraft.teste.cena;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/** Faz o tempo do mundo correr depressa nas cenas compridas e troca o bioma em volta. */
final class Relogio {
	/** Quantos ticks do servidor cabem em um do jogador quando o tempo corre. */
	private static final int PASSO = 20;

	private Relogio() {}

	/** O servidor vive estes ticks de verdade, um por um, mas o jogador só desenha um quadro a cada {@value #PASSO}. */
	static void acelerar(Palco palco, int ticks) {
		acelerar(palco, ticks, null);
	}

	/** O mesmo, olhando o mundo depois de cada tick. */
	static void acelerar(Palco palco, int ticks, @Nullable Consumer<MinecraftServer> olhando) {
		for (int feito = 0; feito < ticks;) {
			final int agora = Math.min(PASSO, ticks - feito);
			feito += 1 + palco.servidor.<Integer, RuntimeException>computeOnServer(s -> {
				// a ferramenta de teste cai se o servidor passar 10 segundos sem falar com o cliente: pára antes, com a máquina cheia
				final long ate = System.nanoTime() + 3_000_000_000L;
				int i = 0;
				for (; i < agora - 1 && System.nanoTime() < ate; i++) {
					s.tickServer(() -> true);
					if (olhando != null)
						olhando.accept(s);
				}
				return i;
			});
			palco.esperar(1);
			if (olhando != null)
				palco.servidor.<RuntimeException>runOnServer(olhando::accept);
		}
	}

	/** Troca o bioma do chão ao céu numa área quadrada em volta do meio do mapa (metade do lado = raio). */
	static void bioma(Palco palco, String bioma, int raio) {
		bioma(palco, bioma, new BlockPos(-raio, -64, -raio), new BlockPos(raio, 32, raio));
	}

	static void bioma(Palco palco, String bioma, BlockPos de, BlockPos ate) {
		palco.comando("gamerule max_block_modifications 100000000");
		final String erro = palco.noServidor(p -> {
			final Holder<Biome> b = p.level().registryAccess().lookupOrThrow(Registries.BIOME)
					.getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(bioma)));
			return FillBiomeCommand.fill((net.minecraft.server.level.ServerLevel) p.level(), de, ate, b).right().map(Throwable::getMessage).orElse("");
		});
		if (!erro.isEmpty())
			throw new AssertionError("bioma " + bioma + ": " + erro);
	}

	/** Tira todos os galetos do mundo na hora (o comando kill os deixa caindo por uns segundos). */
	static void semGaletos(Palco palco) {
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(net.minecraft.world.entity.Entity::discard));
		palco.esperar(2);
	}

	/** Várias ordens de uma vez. */
	static void comandos(Palco palco, String... comandos) {
		List.of(comandos).forEach(palco::comando);
	}
}
