package br.galetocraft.trabalho.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** Olhar em volta sem pesar: tudo na primeira vez, e depois um pedaço pequeno de cada vez, sem pular nem repetir nada. */
class ArredoresTest {
	private static final BlockPos CENTRO = new BlockPos(100, 64, -30);

	@Test
	void olhaTudoEmVoltaUmaVezPorVolta() {
		final Map<BlockPos, Integer> vezes = new HashMap<>();
		final Arredores a = new Arredores(6, p -> vezes.merge(p.immutable(), 1, Integer::sum) > 0);
		a.olhar(CENTRO);
		assertEquals(13 * 13 * 5, vezes.size());
		assertEquals(Set.of(1), new HashSet<>(vezes.values()));
		assertEquals(13 * 13 * 5, new HashSet<>(a.achados()).size());
		int pedacos = 0;
		final List<BlockPos> antes = a.achados();
		while (a.achados() == antes) {
			final int olhados = vezes.values().stream().mapToInt(Integer::intValue).sum();
			a.olhar(CENTRO);
			assertTrue(vezes.values().stream().mapToInt(Integer::intValue).sum() - olhados <= 48, "um pedaço pequeno de cada vez");
			assertTrue(++pedacos < 40, "a volta nunca termina");
		}
		assertEquals(Set.of(2), new HashSet<>(vezes.values()), "a segunda volta olhou cada lugar mais uma vez");
	}
}
