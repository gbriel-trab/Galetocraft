package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;

import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** Os golpes que o galeto leva para a Rinha quando um dos escolhidos já não vale. */
class AprendizadoTest {
	private static final DadosGaletocraft D = DadosGaletocraft.get();
	private static final Aprendizado A = Aprendizado.get();

	private static Individuo galeto(Especie e, int nivel, List<String> golpes) {
		final Individuo i = Individuo.novo(e, RandomSource.create(7), nivel);
		i.escolherGolpes(golpes);
		return i;
	}

	private static List<String> leva(Especie e, Individuo i) {
		return A.equipados(e.numero(), i).stream().map(Golpe::id).toList();
	}

	/** O Bote no Breu foi do nível 13 para o 33 (0.24.1): quem já o levava não luta com uma vaga vazia. */
	@Test
	void golpeQueMudouDeNivelNaoDeixaAVagaVazia() {
		final Especie v = D.especie("vesperon");
		final List<String> leva = leva(v, galeto(v, 20, List.of("garra_afiada", "bote_no_breu", "corte_do_manto", "carta_na_manga")));
		assertEquals(List.of("concentracao", "garra_afiada", "corte_do_manto", "carta_na_manga"), leva.subList(0, 4), "os que ele sabe ficam, na ordem");
		assertEquals(5, leva.size());
		assertFalse(leva.contains("bote_no_breu"));
		assertTrue(A.equipados(v.numero(), 20).stream().anyMatch(g -> g.id().equals(leva.getLast())), "entra um do kit automático");
	}

	/** Um nível 50 que luta mais baixo (na Noite dos Sete, por exemplo) leva quatro golpes do mesmo jeito, e pelo menos um de ataque. */
	@Test
	void quemLutaNumNivelMenorLevaOKitInteiro() {
		for (Especie e : D.especies()) {
			final List<String> todos = A.aprendidosAte(e.numero(), 50).stream().map(Aprendizado.Item::id).filter(id -> !"concentracao".equals(id)).toList();
			if (todos.size() < 4)
				continue;
			final Individuo i = galeto(e, 50, todos.subList(todos.size() - 4, todos.size()));
			for (int nivel = 1; nivel <= 50; nivel++) {
				i.definirNivel(nivel);
				final List<Golpe> kit = A.equipados(e.numero(), i);
				final long sabe = A.aprendidosAte(e.numero(), nivel).stream().filter(x -> !"concentracao".equals(x.id())).count();
				assertEquals(1 + Math.min(4, sabe), kit.size(), e.nome() + " no " + nivel);
				assertEquals(kit.size(), new HashSet<>(kit.stream().map(Golpe::id).toList()).size(), e.nome() + " no " + nivel + ": repetido");
				assertTrue(kit.stream().anyMatch(g -> g.poder() != null && g.poder() > 0), e.nome() + " no " + nivel + ": sem ataque");
			}
		}
	}

	@Test
	void quemEscolheuMenosDeQuatroContinuaComMenos() {
		final Especie v = D.especie("vesperon");
		assertEquals(List.of("concentracao", "garra_afiada"), leva(v, galeto(v, 50, List.of("garra_afiada"))));
	}
}
