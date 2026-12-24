package br.galetocraft.client.mapa;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * As linhas do F3 que a pessoa deixou na tela o tempo todo, mesmo com ele fechado (quadros por segundo, coordenadas). O Minecraft não
 * diz até onde elas descem: aqui se refaz a divisão que DebugScreenOverlay faz entre os dois lados, sem escrever nada.
 */
final class LinhasFixas implements DebugScreenDisplayer {
	private int esquerda, direita, soltas;
	private final Map<Identifier, Integer> grupos = new LinkedHashMap<>();

	/** Até que altura elas descem à esquerda e à direita, em pontos da tela; 0 = não há nenhuma. */
	static int[] alturas(Minecraft mc) {
		final Collection<Identifier> quais = mc.debugEntries.getCurrentlyEnabled();
		if (quais.isEmpty())
			return new int[2];
		final LinhasFixas l = new LinhasFixas();
		final LevelChunk pedaco = mc.level.getChunkAt(mc.player.blockPosition());
		for (Identifier id : quais) {
			final DebugScreenEntry e = DebugScreenEntries.getEntry(id);
			if (e != null)
				e.display(l, mc.level, pedaco, null);
		}
		return l.alturas();
	}

	@Override
	public void addPriorityLine(String linha) {
		if (esquerda > direita)
			direita++;
		else
			esquerda++;
	}

	@Override
	public void addLine(String linha) {
		soltas++;
	}

	@Override
	public void addToGroup(Identifier grupo, Collection<String> linhas) {
		grupos.merge(grupo, linhas.size(), Integer::sum);
	}

	@Override
	public void addToGroup(Identifier grupo, String linha) {
		grupos.merge(grupo, 1, Integer::sum);
	}

	/** Cada bloco (as importantes, as soltas e cada grupo) acaba com uma linha em branco. */
	int[] alturas() {
		int e = esquerda == 0 ? 0 : esquerda + 1, d = direita == 0 ? 0 : direita + 1, quantos = 0;
		if (soltas > 0) {
			e += (soltas + 1) / 2 + 1;
			d += soltas == 1 ? 0 : soltas / 2 + 1;
		}
		for (int linhas : grupos.values())
			if (quantos++ < (grupos.size() + 1) / 2)
				e += linhas + 1;
			else
				d += linhas + 1;
		return new int[] { altura(e), altura(d) };
	}

	private static int altura(int linhas) {
		return linhas == 0 ? 0 : (linhas - 1) * 9 + 1;
	}
}
