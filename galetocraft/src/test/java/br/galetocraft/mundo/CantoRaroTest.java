package br.galetocraft.mundo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import br.galetocraft.mundo.CantoRaro.Nota;

/** As melodias de quem chega cantando: curtas, diferentes entre si e com todo som no lugar. */
class CantoRaroTest {
	private static JsonObject ler(String recurso) {
		final var in = CantoRaroTest.class.getResourceAsStream("/assets/galetocraft/" + recurso);
		assertNotNull(in, recurso);
		return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	@Test
	void cadaMelodiaTemDeQuatroAOitoNotas() {
		for (String especie : CantoRaro.especies()) {
			final List<Nota> m = CantoRaro.melodia(especie);
			assertTrue(m.size() >= 4 && m.size() <= 8, especie + ": " + m.size());
			assertEquals(0, m.get(0).quando(), especie);
			for (int i = 1; i < m.size(); i++)
				assertTrue(m.get(i).quando() > m.get(i - 1).quando(), especie + ", nota " + i);
			assertTrue(m.get(m.size() - 1).quando() <= 80, especie + " canta por mais de 4 segundos");
			for (Nota n : m) {
				assertTrue(n.forca() > 0 && n.forca() <= 1, especie + ": " + n);
				assertTrue(n.tom() >= 0.5f && n.tom() <= 2, especie + ": " + n);
			}
		}
	}

	@Test
	void ninguemCantaComoOOutro() {
		final Set<List<Integer>> tempos = new HashSet<>(), alturas = new HashSet<>();
		final Set<Set<String>> sons = new HashSet<>();
		for (String especie : CantoRaro.especies()) {
			tempos.add(CantoRaro.melodia(especie).stream().map(Nota::quando).toList());
			alturas.add(CantoRaro.melodia(especie).stream().map(Nota::semitons).toList());
			sons.add(new HashSet<>(CantoRaro.melodia(especie).stream().map(Nota::som).toList()));
		}
		assertEquals(4, tempos.size());
		assertEquals(4, alturas.size());
		assertEquals(4, sons.size());
	}

	@Test
	void todoSomApontaParaUmDoMinecraft() {
		final JsonObject declarados = ler("sounds.json");
		final Set<String> usados = new HashSet<>();
		for (String especie : CantoRaro.especies())
			for (Nota n : CantoRaro.melodia(especie)) {
				final String nome = CantoRaro.som(especie, n).getPath();
				usados.add(nome);
				assertTrue(declarados.has(nome), "falta em sounds.json: " + nome);
				final JsonObject som = declarados.getAsJsonObject(nome).getAsJsonArray("sounds").get(0).getAsJsonObject();
				assertEquals("event", som.get("type").getAsString(), nome);
				assertTrue(som.get("name").getAsString().startsWith("minecraft:"), nome);
			}
		declarados.keySet().stream().filter(n -> n.startsWith(CantoRaro.PREFIXO)).forEach(n -> assertTrue(usados.contains(n), "ninguém usa " + n));
	}

	@Test
	void aPenaDouradaTemDesenho() {
		ler("particles/pena_dourada.json").getAsJsonArray("textures").forEach(t -> assertNotNull(
				CantoRaroTest.class.getResource("/assets/galetocraft/textures/particle/" + t.getAsString().replace("galetocraft:", "") + ".png"), t.getAsString()));
	}
}
