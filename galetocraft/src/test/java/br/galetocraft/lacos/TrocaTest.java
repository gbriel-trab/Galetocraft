package br.galetocraft.lacos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.lacos.Troca.Feita;
import net.minecraft.util.RandomSource;

/** Troca entre amigos: nenhum galeto some nem aparece em dobro. */
class TrocaTest {
	private static final RandomSource RND = RandomSource.create(28);

	private static EquipeTreinador bando(int quantos) {
		EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
		for (int i = 0; i < quantos; i++)
			eq = eq.comCapturado(new Guardado(UUID.randomUUID(), "taturico", Individuo.novo(DadosGaletocraft.get().especie("taturico"), RND, 5 + i)));
		return eq;
	}

	private static List<UUID> ids(EquipeTreinador... eqs) {
		return Stream.of(eqs).flatMap(e -> Stream.concat(e.equipe().stream(), e.reservas().stream())).map(Guardado::id).toList();
	}

	@Test
	void trocarNaoDuplicaNemPerdeNinguem() {
		for (int na = 2; na <= 9; na++)
			for (int nb = 2; nb <= 9; nb++) {
				final EquipeTreinador a = bando(na), b = bando(nb);
				final Set<UUID> antes = new HashSet<>(ids(a, b));
				for (UUID deA : ids(a))
					for (UUID deB : ids(b)) {
						final Feita f = Troca.trocar(a, deA, "Ana", b, deB, "Bia");
						assertNotNull(f);
						final List<UUID> depois = ids(f.um(), f.outro());
						assertEquals(na + nb, depois.size());
						assertEquals(antes, new HashSet<>(depois));
						assertNotNull(f.um().achar(deB));
						assertNotNull(f.outro().achar(deA));
						assertNull(f.um().achar(deA));
						assertNull(f.outro().achar(deB));
						assertFalse(f.um().equipe().isEmpty() || f.outro().equipe().isEmpty());
					}
				assertEquals(antes, new HashSet<>(ids(a, b)));
			}
	}

	@Test
	void inicialFavoritoEOUltimoDoBandoNaoEntram() {
		final EquipeTreinador outro = bando(2);
		final UUID dele = outro.equipe().get(0).id();
		final EquipeTreinador so = bando(1);
		assertEquals(Troca.Trava.ULTIMO, Troca.trava(so, so.equipe().get(0)));
		assertNull(Troca.trocar(so, so.equipe().get(0).id(), "Ana", outro, dele, "Bia"));
		final EquipeTreinador dois = bando(2);
		final UUID id = dois.equipe().get(1).id();
		final EquipeTreinador inicial = dois.mudar(id, g -> g.comMemoria(g.memoria().comInicial()));
		assertEquals(Troca.Trava.INICIAL, Troca.trava(inicial, inicial.achar(id)));
		assertNull(Troca.trocar(inicial, id, "Ana", outro, dele, "Bia"));
		final EquipeTreinador estrela = dois.mudar(id, g -> g.comMemoria(g.memoria().comFavorito(true)));
		assertEquals(Troca.Trava.FAVORITO, Troca.trava(estrela, estrela.achar(id)));
		assertNull(Troca.trocar(outro, dele, "Bia", estrela, id, "Ana"));
		assertEquals(Troca.Trava.NENHUMA, Troca.trava(dois, dois.achar(id)));
	}

	@Test
	void pedidoDeGaletoQueNaoExisteNaoVale() {
		final EquipeTreinador a = bando(2), b = bando(2);
		assertNull(Troca.trocar(a, UUID.randomUUID(), "Ana", b, b.equipe().get(0).id(), "Bia"));
		assertNull(Troca.trocar(a, null, "Ana", b, b.equipe().get(0).id(), "Bia"));
		assertNull(Troca.trocar(a, a.equipe().get(0).id(), "Ana", a, a.equipe().get(1).id(), "Ana"));
	}

	@Test
	void oGaletoGuardaONomeDoPrimeiroDonoEOResto() {
		EquipeTreinador a = bando(2), b = bando(2);
		final UUID id = a.equipe().get(0).id();
		a = a.mudar(id, g -> g.comMemoria(new Memoria("#teimoso", true, false, false, "minecraft:savanna", 4, 12, 9, "")));
		final Guardado antes = a.achar(id);
		final Feita ida = Troca.trocar(a, id, "Ana", b, b.equipe().get(1).id(), "Bia");
		final Guardado la = ida.outro().achar(id);
		assertEquals("Ana", la.memoria().primeiroDono());
		assertEquals("#teimoso", la.memoria().apelido());
		assertEquals(9, la.memoria().vitorias());
		assertEquals(antes.individuo().nivel(), la.individuo().nivel());
		// passando por uma terceira mão, o primeiro dono continua o mesmo
		final EquipeTreinador c = bando(2);
		final Feita volta = Troca.trocar(ida.outro(), id, "Bia", c, c.equipe().get(0).id(), "Caio");
		assertEquals("Ana", volta.outro().achar(id).memoria().primeiroDono());
		assertTrue(volta.um().achar(id) == null);
	}
}
