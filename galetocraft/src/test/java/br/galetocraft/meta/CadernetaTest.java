package br.galetocraft.meta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;

import br.galetocraft.meta.Caderneta.Meta;
import org.junit.jupiter.api.Test;

/** O livro das metas se abre aos poucos, e nunca esconde o que a pessoa já fez. */
class CadernetaTest {
	@Test
	void quemComecaVeCinco() {
		assertEquals(1, Caderneta.fileiras(Set.of()));
		assertEquals(3, Caderneta.faltaParaAbrir(Set.of()));
		assertEquals(1, Caderneta.fileiras(EnumSet.of(Meta.INICIAL, Meta.PENA)));
		assertEquals(1, Caderneta.faltaParaAbrir(EnumSet.of(Meta.INICIAL, Meta.PENA)));
	}

	/** Valem quaisquer três: também as de uma fileira mais antiga. */
	@Test
	void cadaTresAbremMaisCinco() {
		final Set<Meta> tres = EnumSet.of(Meta.INICIAL, Meta.PENA, Meta.RINHA), seis = EnumSet.range(Meta.INICIAL, Meta.VANTAGEM);
		assertEquals(2, Caderneta.fileiras(tres));
		assertEquals(3, Caderneta.faltaParaAbrir(tres));
		assertEquals(10, Caderneta.aVista(tres).size());
		assertEquals(3, Caderneta.fileiras(seis));
		assertEquals(4, Caderneta.fileiras(EnumSet.range(Meta.INICIAL, Meta.COLO)));
		assertEquals(0, Caderneta.faltaParaAbrir(EnumSet.range(Meta.INICIAL, Meta.COLO)));
		assertEquals(Meta.values().length, Caderneta.aVista(EnumSet.allOf(Meta.class)).size());
	}

	/** Mundo antigo, ou quem fez uma lá da frente antes da hora. */
	@Test
	void oQueJaFoiFeitoNuncaSome() {
		for (Meta m : Meta.values())
			assertTrue(Caderneta.aVista(EnumSet.of(m)).contains(m), m.id());
		assertEquals(6, Caderneta.aVista(EnumSet.of(Meta.NOITE)).size(), "e ela não puxa as outras da fileira");
	}
}
