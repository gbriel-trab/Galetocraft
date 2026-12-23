package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

/** Os clipes que o fim da Rinha emenda um no outro (ideia 14), nas 24 espécies. */
class AnimacoesTest {
	private static JsonObject clipes(String especie) throws IOException {
		try (InputStream in = AnimacoesTest.class.getResourceAsStream("/assets/galetocraft/geckolib/animations/entity/" + especie + "_vida.animation.json")) {
			assertNotNull(in, especie);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
		}
	}

	/** A pose de uma peça num canal, na primeira ou na última chave do clipe; sem o canal, a peça está parada no lugar. */
	private static double[] pose(JsonObject clipe, String peca, String canal, boolean noFim) {
		final JsonObject ossos = clipe.getAsJsonObject("bones");
		if (!ossos.has(peca) || !ossos.getAsJsonObject(peca).has(canal))
			return canal.equals("scale") ? new double[] { 1, 1, 1 } : new double[3];
		final JsonObject chaves = ossos.getAsJsonObject(peca).getAsJsonObject(canal);
		final Comparator<String> tempo = Comparator.comparingDouble(Double::parseDouble);
		final JsonElement chave = chaves.get((noFim ? chaves.keySet().stream().max(tempo) : chaves.keySet().stream().min(tempo)).orElseThrow());
		final JsonArray v = chave.isJsonArray() ? chave.getAsJsonArray() : chave.getAsJsonObject().getAsJsonArray("post");
		return new double[] { v.get(0).getAsDouble(), v.get(1).getAsDouble(), v.get(2).getAsDouble() };
	}

	@Test
	void quemCaiuLevantaSemSaltoETerminaDePe() throws IOException {
		assertEquals(24, DadosGaletocraft.get().totalEspecies());
		for (Especie e : DadosGaletocraft.get().especies()) {
			final JsonObject clipes = clipes(e.id()), desmaio = clipes.getAsJsonObject("animation." + e.id() + ".desmaio"),
					levantar = clipes.getAsJsonObject("animation." + e.id() + ".levantar");
			assertNotNull(levantar, e.id());
			final Set<String> pecas = new TreeSet<>(desmaio.getAsJsonObject("bones").keySet());
			pecas.addAll(levantar.getAsJsonObject("bones").keySet());
			for (String peca : pecas)
				for (String canal : List.of("rotation", "position", "scale")) {
					assertArrayEquals(pose(desmaio, peca, canal, true), pose(levantar, peca, canal, false), 1e-6,
							e.id() + " " + peca + " " + canal + ": o levantar começa onde o desmaio termina");
					assertArrayEquals(pose(desmaio, peca, canal, false), pose(levantar, peca, canal, true), 1e-6,
							e.id() + " " + peca + " " + canal + ": e termina de pé, na pose de onde o desmaio saiu");
				}
		}
	}

	@Test
	void aFichaSabeOFimDaRinhaDeCadaEspecie() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Animacoes.Ficha f = Animacoes.de(e.id());
			final double segundos = clipes(e.id()).getAsJsonObject("animation." + e.id() + ".levantar").get("animation_length").getAsDouble();
			assertEquals(Math.round(segundos * 20), f.ticks("levantar"), e.id());
			assertTrue(segundos >= 2.5 && segundos <= 3.5, e.id() + ": uns 3 segundos");
			assertTrue(f.tem("cantar") && f.tem("exibir") && f.tem("desmaio"), e.id());
			// o anel de estrelas fica acima do chão e do tamanho da cabeça; sem cor não há pena para voar
			assertTrue(f.estrelas().y > 0.1 && f.estrelas().y < 4 && f.raioEstrelas() > 0.2 && f.raioEstrelas() < 2, e.id());
			assertTrue(f.penas().size() >= 2, e.id());
		}
	}
}
