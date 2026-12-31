package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.galetocraft.chefe.ChefoesRegras.Chefao;
import br.galetocraft.chefe.ChefoesRegras.Grau;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** Os chefões espalhados pelo mapa (pedido da pessoa dona, 30/12/2026). */
class ChefoesTest {
	private static final ChefoesRegras N = ChefoesRegras.N;
	private static final List<String> TODOS = java.util.stream.StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).map(e -> e.id()).toList();

	@Test
	void cadaGrauEMaisForteEPagaMais() {
		assertEquals(3, N.graus().size());
		for (int i = 1; i < 3; i++) {
			final Grau a = N.graus().get(i - 1), b = N.graus().get(i);
			assertTrue(b.nivel() > a.nivel() && b.tamanho() > a.tamanho() && b.xp() > a.xp(), b.id());
		}
		for (Grau g : N.graus())
			for (var p : g.pilhas()) // o que salta do chão é do mundo dos galetos, e cabe na pilha
				assertTrue(!p.isEmpty() && p.getCount() <= p.getMaxStackSize() && p.getItem().toString().startsWith("galetocraft:"), g.itens().toString());
	}

	@Test
	void pertoDoComecoSoOsDeBronze() {
		for (int d = 0; d < 100; d++) {
			assertEquals(0, N.grau(300, d));
			assertTrue(N.grau(5000, d) >= 0 && N.grau(5000, d) <= 2);
		}
		assertEquals(0, N.grau(1000, 49));
		assertEquals(1, N.grau(1000, 50));
		assertEquals(1, N.grau(1000, 89));
		assertEquals(2, N.grau(1000, 90));
		assertEquals(2, N.grau(5000, 99));
	}

	@Test
	void doisVizinhosNaoSeEncostam() {
		for (int cx = -20; cx < 20; cx++)
			for (int cz = -20; cz < 20; cz++) {
				final int[] a = N.meio(77, cx, cz), b = N.meio(77, cx + 1, cz), c = N.meio(77, cx, cz + 1);
				assertEquals(cx, Math.floorDiv(a[0], N.quadrado()));
				assertEquals(cz, Math.floorDiv(a[1], N.quadrado()));
				assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) >= 2 * N.folga());
				assertTrue(Math.hypot(a[0] - c[0], a[1] - c[1]) >= 2 * N.folga());
			}
	}

	@Test
	void aMesmaSementeDaSempreOMesmoEOutraVezDaOutro() {
		final Set<String> vezes = new HashSet<>();
		for (int vez = 1; vez <= 12; vez++) {
			final Chefao c = N.quem(TODOS, 900, ChefoesRegras.sorte(5, 3, 4, vez));
			assertEquals(c, N.quem(TODOS, 900, ChefoesRegras.sorte(5, 3, 4, vez)));
			vezes.add(ChefoesRegras.texto(c));
		}
		assertTrue(vezes.size() >= 10, vezes.toString());
	}

	@Test
	void lendaEPrimeiraFormaNaoViramChefao() {
		for (int i = 0; i < 3000; i++) {
			final Chefao c = N.quem(TODOS, i, RandomSource.create(i));
			final var e = DadosGaletocraft.get().especie(c.especie());
			assertFalse(e.primeiraForma() || Regras.lendario(e.raridade()), c.especie());
			assertTrue(N.graus().get(c.grau()).raridades().contains(e.raridade()), c.toString());
		}
		assertNull(N.quem(List.of("quetzalcoco"), 900, RandomSource.create(1)));
		assertNotNull(N.quem(List.of("garnaparte"), 90000, RandomSource.create(1)), "onde só mora um comum, é ele");
	}

	@Test
	void oTextoDoCorpoVaiEVolta() {
		final Chefao c = new Chefao(2, "taturico", 417);
		assertEquals(c, ChefoesRegras.de(ChefoesRegras.texto(c)));
		assertNull(ChefoesRegras.de("dono:vagalo"));
	}
}
