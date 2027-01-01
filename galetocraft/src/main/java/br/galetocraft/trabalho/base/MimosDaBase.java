package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Os mimos em volta de um poleiro. Olha uma camada de blocos por vez, para nunca pesar. */
public final class MimosDaBase {
	/** Até onde um mimo conta, em blocos a partir do poleiro: para os lados, para baixo e para cima. */
	public static final int RAIO = 12;
	private static final int FUNDO = 2, ALTO = 4;
	/** De cada um, quantos lugares ele guarda: um lago inteiro não precisa caber aqui. */
	private static final int GUARDA = 6;

	private Map<Mimo, List<BlockPos>> achados = Map.of();
	private final Map<Mimo, List<BlockPos>> procura = new EnumMap<>(Mimo.class);
	private int camada = -FUNDO;

	/** Olha a próxima camada; depois da última, o que achou passa a valer. */
	void olhar(ServerLevel mundo, BlockPos poleiro) {
		for (BlockPos p : BlockPos.betweenClosed(poleiro.offset(-RAIO, camada, -RAIO), poleiro.offset(RAIO, camada, RAIO))) {
			if (!mundo.isLoaded(p))
				continue;
			final BlockState b = mundo.getBlockState(p);
			if (b.isAir())
				continue;
			for (Mimo m : Mimo.values())
				if (m.eh(mundo, p, b)) {
					final List<BlockPos> l = procura.computeIfAbsent(m, x -> new ArrayList<>());
					l.add(p.immutable());
					break;
				}
		}
		if (++camada <= ALTO)
			return;
		camada = -FUNDO;
		final Map<Mimo, List<BlockPos>> novos = new EnumMap<>(Mimo.class);
		procura.forEach((m, l) -> novos.put(m, l.stream().sorted(java.util.Comparator.comparingDouble(poleiro::distSqr)).limit(GUARDA).toList()));
		procura.clear();
		achados = novos;
	}

	/** Os que há agora. */
	public Set<Mimo> tem() {
		return achados.keySet();
	}

	/** Onde estão os deste tipo, do mais perto do poleiro para o mais longe. */
	public List<BlockPos> de(Mimo qual) {
		return achados.getOrDefault(qual, List.of());
	}

	/** Quanto eles somam ao ritmo de todos, em porcento. */
	int pressa() {
		return achados.size() * BaseRegras.N.pressa().mimo();
	}
}
