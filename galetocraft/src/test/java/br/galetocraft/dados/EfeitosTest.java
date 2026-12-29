package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Os efeitos dos golpes: todo golpe tem o seu, nenhum é igual a outro, e tudo o que as receitas pedem existe. */
class EfeitosTest {
	private static final Efeitos E = Efeitos.get();

	private static Set<String> golpes() {
		final Set<String> s = new HashSet<>();
		DadosGaletocraft.get().especies().forEach(e -> DadosGaletocraft.get().golpes(e.numero()).forEach(g -> s.add(g.id())));
		return s;
	}

	private static Stream<Efeitos.Receita> todas() {
		return Stream.concat(E.golpes().keySet().stream().map(E::de), E.sinais().keySet().stream().map(s -> E.de("sinal:" + s)));
	}

	@Test
	void todoGolpeTemOSeuEfeito() {
		assertEquals(golpes(), new HashSet<>(E.golpes().keySet()));
		for (String g : golpes())
			assertTrue(E.de(g).gestos().size() >= 3, g);
	}

	@Test
	void nenhumEfeitoEIgualAOutro() {
		final Map<String, String> visto = new HashMap<>();
		for (String g : E.golpes().keySet()) {
			final Efeitos.Receita r = E.de(g);
			final String outro = visto.put(r.paleta() + r.miudo() + r.gestos(), g);
			assertTrue(outro == null, g + " = " + outro);
		}
	}

	@Test
	void todoSomExisteNoMinecraft() {
		todas().flatMap(r -> r.sons().stream()).forEach(s -> {
			assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse(s.qual())), s.qual());
			assertTrue(List.of("inicio", "voa", "bate", "depois").contains(s.quando()), s.quando());
			assertTrue(s.volume() <= 1 && s.tom() >= 0.5f && s.tom() <= 2, s.toString());
		});
	}

	@Test
	void todoDesenhoTemTodosOsQuadros() {
		for (String d : E.desenhos().keySet())
			for (int i = 0; i < E.quadros(d); i++)
				assertNotNull(EfeitosTest.class.getResource("/assets/galetocraft/textures/particle/golpe/" + d + "_" + i + ".png"), d + " " + i);
	}

	@Test
	void cadaEspecieTemOBicoNoLugar() {
		DadosGaletocraft.get().especies().forEach(e -> {
			final double[] b = E.bico(e.id());
			assertTrue(b[0] > 0.3 && b[0] < 0.95 && b[1] > 0.1 && b[1] < 0.7, e.id());
		});
	}

	@Test
	void osSinaisQueARinhaUsaExistem() {
		for (String s : List.of("queimadura", "envenenamento", "afogamento", "tontura", "paralisia", "congelamento", "gelo_quebrou", "derreteu", "cura", "buff", "debuff", "protecao", "energia", "armadilha",
				"falha", "tranco", "quebrou", "ilusao", "embalo", "treino", "furia", "cinzas", "selo", "dreno", "eco"))
			assertNotNull(E.de("sinal:" + s), s);
		for (String c : List.of("ensolarado", "chuva", "ventania", "tempestade_areia", "santuario_raizes", "santuario_raios")) {
			assertNotNull(E.de("sinal:campo_" + c), c);
			assertNotNull(E.de("sinal:ambiente_" + c), c);
		}
	}
}
