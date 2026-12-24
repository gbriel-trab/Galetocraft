package br.galetocraft.teste.cena;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Pinta blocos direto no mundo, com sorteio de semente fixa: a mesma foto sai sempre igual. */
final class Pincel {
	private final ServerLevel mundo;
	private final Map<String, BlockState> lidos = new HashMap<>();
	final Random r = new Random(7);

	Pincel(ServerLevel mundo) {
		this.mundo = mundo;
	}

	void por(int x, int y, int z, String bloco) {
		final BlockState b = lidos.computeIfAbsent(bloco, t -> {
			try {
				return BlockStateParser.parseForBlock(mundo.holderLookup(Registries.BLOCK), t, false).blockState();
			} catch (CommandSyntaxException e) {
				throw new IllegalArgumentException(t, e);
			}
		});
		mundo.setBlock(new BlockPos(x, Vitrines.CHAO + y, z), b, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
	}

	void caixa(int x0, int y0, int z0, int x1, int y1, int z1, String... blocos) {
		for (int x = x0; x <= x1; x++)
			for (int y = y0; y <= y1; y++)
				for (int z = z0; z <= z1; z++)
					por(x, y, z, sorte(blocos));
	}

	String sorte(String... blocos) {
		return blocos[r.nextInt(blocos.length)];
	}

	/** Morro no fundo da foto: degraus que sobem, com a paleta escolhida pela altura. */
	void morro(int z0, int z1, double alto, java.util.function.IntFunction<String> cor) {
		for (int x = -13; x <= 13; x++)
			for (int z = z0; z <= z1; z++) {
				final double onda = Math.sin(x * 0.7 + 1.3) * 0.9 + Math.sin(x * 0.31 - z) * 0.8;
				final int h = (int) Math.round((z - z0 + 1) * alto / (z1 - z0 + 1) + onda + Math.abs(x) * 0.22);
				for (int y = 0; y < h; y++)
					por(x, y, z, cor.apply(y));
			}
	}
}
