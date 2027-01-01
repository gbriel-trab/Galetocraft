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
import br.galetocraft.regiao.Regioes;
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

	private static HabitatGaletos.Morador morador(Habitat h) {
		final Especie e = DadosGaletocraft.get().especie(h.id());
		return new HabitatGaletos.Morador(null, h, e.raridade().equals("Comum"), e.raridade().equals("Raro") && !e.primeiraForma(), Regioes.deQuemMora(h.id(), h.biomas()));
	}

	/** Quem passa por esta região e o quanto vale, na terra ou no mar, de dia ou de noite. */
	private static Map<String, Double> passam(Regioes.Regiao r, boolean mar, boolean noite) {
		final Map<String, Double> m = new TreeMap<>();
		for (Habitat h : HabitatGaletos.habitats().values())
			if (!ENCONTROS.contains(h.id()) && !h.horario().equals(noite ? "dia" : "noite") && morador(h).dePassagem(r, mar) > 0)
				m.put(h.id(), morador(h).dePassagem(r, mar));
		return m;
	}

	/** Pedido da pessoa dona (01/01/2027): "separe eles bem, o jogador tem que explorar". */
	@Test
	void nenhumBiomaRepeteAMesmaRaridadeECadaUmTemNoMaximoDois() {
		final Map<String, Map<String, String>> donos = new TreeMap<>();
		for (Habitat h : HabitatGaletos.habitats().values()) {
			if (ENCONTROS.contains(h.id()) || h.biomas().stream().anyMatch(b -> b.startsWith("#")))
				continue;
			assertTrue(h.biomas().size() <= 2, h.id() + " mora em " + h.biomas());
			for (String b : h.biomas()) {
				assertTrue(Regioes.doBioma(b) != null, b + " não está em região nenhuma");
				final String outro = donos.computeIfAbsent(b, k -> new TreeMap<>()).put(raridade(h.id()), h.id());
				assertTrue(outro == null, b + " tem dois " + raridade(h.id()) + ": " + outro + " e " + h.id());
			}
		}
	}

	@Test
	void quemPassaVemDaRegiaoOuDaVizinha() {
		for (Regioes.Regiao r : Regioes.todas())
			for (boolean noite : List.of(false, true)) {
				if (List.of("cavernas", "nether", "fim").contains(r.id()))
					continue; // lá embaixo e lá longe só andam os andarilhos
				final boolean mar = r.id().startsWith("mar_");
				final Map<String, Double> p = passam(r, mar, noite);
				assertTrue(p.size() >= 2, r.id() + " com poucos de passagem: " + p);
				final double total = p.values().stream().mapToDouble(d -> d).sum(), daqui = p.entrySet().stream()
						.filter(e -> HabitatGaletos.daRegiao(r).contains(e.getKey())).mapToDouble(Map.Entry::getValue).sum();
				assertTrue(daqui / total >= 0.5, r.id() + ": só " + daqui / total + " de quem passa é dali: " + p);
			}
		assertEquals(Set.of("garnaparte"), passam(Regioes.de("neve"), false, false).entrySet().stream().filter(e -> e.getValue() >= 10).map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet()));
		assertTrue(passam(Regioes.de("bosque"), false, true).containsKey("vagalo") && !passam(Regioes.de("bosque"), false, false).containsKey("vagalo"), "o Vagalo só passa de noite");
		assertFalse(passam(Regioes.de("terras_secas"), false, false).containsKey("castoroco"), "no deserto não passa castor");
	}

	/** Todo bioma do Minecraft está numa região, e cada região tem gente, vizinhas que existem, três pedidos e um dom só dela. */
	@Test
	void todoBiomaTemRegiao() throws IllegalAccessException {
		for (var campo : net.minecraft.world.level.biome.Biomes.class.getFields())
			if (campo.get(null) instanceof net.minecraft.resources.ResourceKey<?> k && !k.identifier().getPath().equals("the_void"))
				assertTrue(Regioes.doBioma(k.identifier().toString()) != null, k.identifier() + " está sem região");
		final Set<String> dons = new TreeSet<>();
		for (Regioes.Regiao r : Regioes.todas()) {
			assertTrue(HabitatGaletos.daRegiao(r).size() >= 3, r.id() + ": " + HabitatGaletos.daRegiao(r));
			r.vizinhas().forEach(v -> assertTrue(Regioes.de(v) != null, r.id() + " faz divisa com " + v));
			assertEquals(3, r.pedidos().size(), r.id());
			assertTrue(dons.add(r.dom()), r.dom() + " é dom de duas regiões");
		}
		final Set<String> todos = new TreeSet<>();
		Regioes.todas().forEach(r -> todos.addAll(HabitatGaletos.daRegiao(r)));
		assertEquals(new TreeSet<>(HabitatGaletos.habitats().keySet()), todos, "o Atlas mostra todos");
	}

	@Test
	void soQuemEDeEncontroTemCantoRaro() {
		assertEquals(new TreeSet<>(Set.of("renacoco", "frankoco", "sirenoco", "wukoco")), new TreeSet<>(CantoRaro.especies()));
		assertTrue(ENCONTROS.containsAll(CantoRaro.especies()));
	}
}
