package br.galetocraft.client.mapa;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jspecify.annotations.Nullable;

/**
 * Pinta o chão aos poucos: primeiro os pedaços do mundo que acabaram de chegar, e sempre mais um dos que estão em volta do
 * jogador, porque ninguém avisa quando um bloco muda.
 */
final class Varredura {
	/** Quanto do tique ela pode gastar com a fila, em nanossegundos. */
	private static final long TEMPO = 1_000_000;
	/** A volta sem fim é um quadrado deste lado em volta do jogador: cada pedaço é visto de novo a cada 2,5 segundos. */
	private static final int VOLTA = 7;
	/** Onde o céu é pedra (o Nether), o mapa é uma fatia: começa este tanto acima dos olhos e muda quando a pessoa sobe ou desce. */
	private static final int ACIMA = 3, OUTRA_FATIA = 8;

	private final LongLinkedOpenHashSet fila = new LongLinkedOpenHashSet();
	private final Tinta tinta = new Tinta();
	private final int[] cores = new int[256];
	private int volta, teto = Integer.MAX_VALUE;

	/** Este pedaço do mundo chegou: ele, e os vizinhos do sul e do leste, que precisam da beira dele para a sombra. */
	void chegou(int cx, int cz) {
		fila.add(ChunkPos.asLong(cx, cz));
		fila.add(ChunkPos.asLong(cx, cz + 1));
		fila.add(ChunkPos.asLong(cx + 1, cz));
	}

	void esquecer() {
		fila.clear();
		teto = Integer.MAX_VALUE;
	}

	/** Põe na fila tudo o que já está carregado, do mais perto para o mais longe. */
	void recomecar(Minecraft mc) {
		fila.clear();
		if (mc.player == null)
			return;
		final ChunkPos eu = mc.player.chunkPosition();
		final int longe = mc.options.getEffectiveRenderDistance() + 1;
		for (int r = 0; r <= longe; r++)
			for (int x = -r; x <= r; x++)
				for (int z = -r; z <= r; z += Math.abs(x) == r ? 1 : 2 * r)
					fila.add(ChunkPos.asLong(eu.x + x, eu.z + z));
	}

	void tique(Minecraft mc, ClientLevel mundo, LocalPlayer eu, Caderno caderno) {
		if (mundo.dimensionType().hasCeiling()) {
			final int fatia = Mth.floor(eu.getEyeY()) + ACIMA;
			if (Math.abs(fatia - teto) >= OUTRA_FATIA || teto == Integer.MAX_VALUE) {
				teto = fatia;
				recomecar(mc);
			}
		}
		final ChunkPos aqui = eu.chunkPosition();
		final int i = volta++ % (VOLTA * VOLTA);
		pintar(mundo, caderno, ChunkPos.asLong(aqui.x + i % VOLTA - VOLTA / 2, aqui.z + i / VOLTA - VOLTA / 2));
		final long ate = Util.getNanos() + TEMPO;
		while (!fila.isEmpty() && Util.getNanos() < ate) {
			final long onde = fila.removeFirstLong();
			if (!pintar(mundo, caderno, onde)) {
				fila.add(onde);
				return;
			}
		}
	}

	/** Falso se a folha dele ainda está vindo do disco. */
	private boolean pintar(ClientLevel mundo, Caderno caderno, long onde) {
		final int cx = ChunkPos.getX(onde), cz = ChunkPos.getZ(onde);
		final LevelChunk c = pedaco(mundo, cx, cz);
		if (c == null)
			return true;
		if (caderno.folha(cx >> 4, cz >> 4).lendo)
			return false;
		tinta.pintar(mundo, c, pedaco(mundo, cx, cz - 1), pedaco(mundo, cx - 1, cz), teto, cores);
		return caderno.guardar(cx, cz, cores);
	}

	private static @Nullable LevelChunk pedaco(ClientLevel mundo, int cx, int cz) {
		return mundo.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
	}

	/** Nada esperando na fila: o que está carregado já está no mapa. */
	boolean emDia() {
		return fila.isEmpty();
	}
}
