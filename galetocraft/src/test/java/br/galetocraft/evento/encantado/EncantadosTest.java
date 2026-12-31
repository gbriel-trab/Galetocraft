package br.galetocraft.evento.encantado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.evento.encantado.EncantadosRegras.Evento;
import br.galetocraft.galista.Pistas;
import br.galetocraft.texto.Textos.Lingua;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** Os eventos dos Encantados: cada um tem o seu, com tarefa própria, e a vez roda sem repetir. */
class EncantadosTest {
	private static final EncantadosRegras N = EncantadosRegras.N;

	@Test
	void cadaEncantadoTemOSeuEvento() {
		final Set<String> todos = new TreeSet<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (e.raridade().equals("Mítico"))
				todos.add(e.id());
		assertEquals(todos, N.eventos().stream().map(Evento::especie).collect(Collectors.toCollection(TreeSet::new)));
		assertEquals(todos.size(), N.eventos().stream().map(Evento::prova).distinct().count(), "nenhuma tarefa se repete");
		for (Evento e : N.eventos()) {
			assertNotNull(Provas.de(e.prova()), e.especie());
			assertTrue(Set.of("dia", "noite", "qualquer").contains(e.hora()), e.especie());
			assertTrue(e.passos() >= 3 && e.passos() <= 10, e.especie() + ": poucos passos, que se contam de relance");
			assertFalse(Pistas.biomas(e.especie()).isEmpty(), e.especie() + " tem de ter casa");
			assertTrue(EncantadosRegras.soNoEvento(e.especie()));
		}
		assertFalse(EncantadosRegras.soNoEvento("cinerim"), "a primeira forma continua no mato");
		assertFalse(EncantadosRegras.soNoEvento("quetzalcoco"), "a Lenda tem o encontro dela");
	}

	@Test
	void osTextosCabemNaTela() {
		for (Evento e : N.eventos())
			for (Lingua l : Lingua.values())
				for (String chave : List.of("encantado.lugar.", "encantado.aviso.", "encantado.tarefa.")) {
					final String t = l.textos().get("galetocraft." + chave + e.especie());
					assertNotNull(t, chave + e.especie());
					assertFalse(t.contains("%"), t);
					assertTrue(t.length() <= (chave.contains("aviso") ? 90 : chave.contains("lugar") ? 34 : 62), t.length() + ": " + t);
				}
	}

	@Test
	void osNumerosFazemSentido() {
		assertTrue(N.entre() > N.dura(), "um evento é novidade, não rotina");
		assertTrue(N.comecaA() < N.contaA() && N.contaA() < N.montaA() && N.montaA() < N.veA(), "de longe se vê, de perto se faz");
		assertTrue(N.de() > N.veA(), "ele nunca nasce na cara da pessoa");
		assertTrue(Cenario.RAIO < N.contaA(), "o cenário inteiro cabe onde a pessoa conta");
	}

	@Test
	void quemFaltaVemMaisENinguemSeRepete() {
		final RandomSource sorte = RandomSource.create(7);
		final List<Evento> todos = N.eventos();
		final List<String> ultimos = new ArrayList<>();
		for (int i = 0; i < 400; i++) {
			final Evento e = N.daVez(todos, ultimos, id -> false, sorte);
			assertFalse(ultimos.subList(0, Math.min(N.naoRepete(), ultimos.size())).contains(e.especie()), "voltou cedo demais: " + e.especie());
			ultimos.remove(e.especie());
			ultimos.addFirst(e.especie());
		}
		assertEquals(todos.size(), ultimos.size(), "todos têm a vez deles");
		final Map<String, Integer> vezes = new HashMap<>();
		for (int i = 0; i < 40_000; i++)
			vezes.merge(N.daVez(todos, List.of(), "pirococo"::equals, sorte).especie(), 1, Integer::sum);
		assertEquals(3, vezes.get("vesperon") / (double) vezes.get("pirococo"), 0.4, "quem falta vem três vezes mais");
		// num lugar onde só mora um, ele volta mesmo tendo sido o último
		final Evento so = N.de("cocorak");
		assertEquals(so, N.daVez(List.of(so), List.of("cocorak"), id -> true, sorte));
		assertNull(N.daVez(List.of(), List.of(), id -> false, sorte));
	}

	@Test
	void cadaHoraTemEventos() {
		for (boolean noite : new boolean[] { false, true })
			assertTrue(N.eventos().stream().filter(e -> e.serve(noite)).count() >= 8, "poucos " + (noite ? "de noite" : "de dia"));
	}
}
