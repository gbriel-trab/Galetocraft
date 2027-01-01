package br.galetocraft.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mundo.CantoRaro;
import br.galetocraft.spawn.HabitatGaletos.Habitat;

/** As contas das visitas: hora, vagas e sorteio (quem chega em cada bioma e com que raridade). */
class VisitasTest {
	/** As espécies que não chegam de visita: as de encontro raro e os Encantados, que têm evento. */
	private static final Set<String> ENCONTROS = encontros();

	private static Set<String> encontros() {
		final Set<String> s = new TreeSet<>(Set.of("frankoco", "quetzalcoco", "wukoco", "nidharok"));
		for (Especie e : DadosGaletocraft.get().especies())
			if (e.raridade().equals("Mítico"))
				s.add(e.id());
		return s;
	}

	private static String raridade(String id) {
		return DadosGaletocraft.get().especie(id).raridade();
	}

	/** Bioma → frequência de cada morador, em um horário. */
	private static Map<String, Map<String, Double>> biomas(boolean noite) {
		final Map<String, Map<String, Double>> m = new TreeMap<>();
		for (Habitat h : HabitatGaletos.habitats().values())
			if (!ENCONTROS.contains(h.id()) && !h.horario().equals(noite ? "dia" : "noite"))
				h.biomas().forEach(b -> m.computeIfAbsent(b, k -> new TreeMap<>()).put(h.id(), h.frequencia()));
		return m;
	}

	@Test
	void oPeriodoVemDoRelogio() {
		assertFalse(Visitas.noite(0));
		assertFalse(Visitas.noite(6000));
		assertFalse(Visitas.noite(12522));
		assertTrue(Visitas.noite(12523));
		assertTrue(Visitas.noite(18000));
		assertTrue(Visitas.noite(23477));
		assertFalse(Visitas.noite(23478));
		// dormir leva para a hora 0 do dia seguinte: a noite virou dia
		assertTrue(Visitas.noite(5 * 24000 + 14000));
		assertFalse(Visitas.noite(6 * 24000));
	}

	/** O mato cheio sem amontoar (pedidos da pessoa dona, 29 e 30/12/2026): 20 perto de cada jogador, um de cada vez, e depressa enquanto está vazio. */
	@Test
	void explorandoEncheOMato() {
		assertEquals(16, Visitas.explorando(10 * Visitas.POR_PONTO));
		assertEquals(0, Visitas.explorando(0));
		assertTrue(Visitas.explorando(Visitas.POR_PONTO) > 0, "com a regra em 1 ainda chega alguém");
		assertEquals(20, Visitas.espera(0, 24));
		assertEquals(100, Visitas.espera(12, 24));
	}

	@Test
	void ninguemChegaColadoEmOutro() {
		assertTrue(Visitas.AFASTADOS >= 16, "um pedaço do mundo inteiro entre um e outro");
		assertTrue(Visitas.NA_CAVERNA >= 8);
		// os iguais ficam ainda mais longe, e sem esvaziar o mundo: em volta da pessoa cabem vários da mesma espécie
		for (Habitat h : HabitatGaletos.habitats().values())
			if (!ENCONTROS.contains(h.id()))
				assertTrue(h.distanciaMinima() >= 1.5 * Visitas.AFASTADOS, h.id() + " a " + h.distanciaMinima());
	}

	@Test
	void oQueSobraDoSorteioEDeQuemEstaDePassagem() {
		// ninguém mora: sempre de passagem
		assertEquals(-1, Visitas.sortear(new double[0], 0));
		assertEquals(-1, Visitas.sortear(new double[0], 0.999));
		// só um Encantado: 3,5% dele, o resto de passagem
		assertEquals(0, Visitas.sortear(new double[] { 0.35 }, 0.034));
		assertEquals(-1, Visitas.sortear(new double[] { 0.35 }, 0.036));
		// dois Caipiras e um Encantado: ninguém de passagem
		final double[] cheio = { 10, 0.35, 10 };
		final int[] saiu = new int[3];
		final Random sorte = new Random(1);
		for (int i = 0; i < 200_000; i++)
			saiu[Visitas.sortear(cheio, sorte.nextDouble())]++;
		assertEquals(0.35 / 20.35, saiu[1] / 200_000.0, 0.002);
		assertEquals(saiu[0], saiu[2], 3000);
		assertEquals(2, Visitas.sortear(cheio, 0.9999999));
	}

	@Test
	void todaEspecieTemHabitatQueFazSentido() {
		final Set<String> especies = new TreeSet<>();
		for (Especie e : DadosGaletocraft.get().especies())
			especies.add(e.id());
		assertEquals(especies, new TreeSet<>(HabitatGaletos.habitats().keySet()));
		for (Habitat h : HabitatGaletos.habitats().values()) {
			assertFalse(h.biomas().isEmpty(), h.id());
			assertTrue(h.peso() > 0 && h.chance() > 0 && h.chance() <= 1, h.id());
			assertTrue(Set.of("dia", "noite", "qualquer").contains(h.horario()), h.id());
		}
		assertTrue(HabitatGaletos.habitats().get("morcegalo").caverna(), "o Morcegalo mora na caverna");
		assertTrue(HabitatGaletos.habitats().get("axococo").agua(), "o Axococó mora na água rasa");
	}

	@Test
	void nenhumEncantadoAndaSoltoPeloMato() {
		for (Habitat h : HabitatGaletos.habitats().values())
			if (raridade(h.id()).equals("Mítico")) {
				assertFalse(Encontros.regras().stream().anyMatch(r -> r.habitat().id().equals(h.id())), h.id() + " não é mais encontro");
				assertTrue(HabitatGaletos.andaPor(h.id()).isEmpty(), h.id() + " não passeia por outros mundos");
			}
		for (boolean noite : List.of(false, true))
			biomas(noite).forEach((bioma, moram) -> assertTrue(moram.keySet().stream().noneMatch(id -> raridade(id).equals("Mítico")), bioma + ": " + moram));
	}

	@Test
	void sempreHaCaipirasDePassagem() {
		for (boolean noite : List.of(false, true)) {
			final List<String> passam = new ArrayList<>();
			for (Habitat h : HabitatGaletos.habitats().values())
				if (new HabitatGaletos.Morador(null, h, raridade(h.id()).equals("Comum")).passeia() && !h.horario().equals(noite ? "dia" : "noite"))
					passam.add(h.id());
			assertTrue(passam.size() >= 6, "poucos de passagem: " + passam);
			assertFalse(passam.contains("morcegalo") || passam.contains("axococo"), "caverna e água não passeiam");
			assertEquals(noite, passam.contains("vagalo"), "o Vagalo só passa de noite");
		}
	}

	@Test
	void soQuemEDeEncontroTemCantoRaro() {
		assertEquals(new TreeSet<>(Set.of("renacoco", "frankoco", "sirenoco", "wukoco")), new TreeSet<>(CantoRaro.especies()));
		assertTrue(ENCONTROS.containsAll(CantoRaro.especies()));
	}
}
