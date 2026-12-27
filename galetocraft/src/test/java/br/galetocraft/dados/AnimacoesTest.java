package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Talento;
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
		if (ossos.getAsJsonObject(peca).get(canal) instanceof JsonArray parada)
			return new double[] { parada.get(0).getAsDouble(), parada.get(1).getAsDouble(), parada.get(2).getAsDouble() };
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

	/**
	 * Os clipes que já existiam antes do arrasta-pé continuam iguais, letra por letra (fora espaço e quebra de linha), nas 24. Quem
	 * mudar um deles de propósito troca a soma daqui pela que o teste mostra.
	 */
	@Test
	void aDancaNaoMexeuNosClipesQueJaExistiam() throws Exception {
		final MessageDigest soma = MessageDigest.getInstance("SHA-256");
		final Set<String> ids = new TreeSet<>();
		DadosGaletocraft.get().especies().forEach(e -> ids.add(e.id()));
		for (String id : ids)
			try (InputStream in = AnimacoesTest.class.getResourceAsStream("/assets/galetocraft/geckolib/animations/entity/" + id + "_vida.animation.json")) {
				final String tudo = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("\\s", "");
				final int danca = tudo.indexOf("\"animation." + id + ".dancar\"");
				assertTrue(danca > 0, id + ": a dança vem depois dos outros clipes");
				soma.update(tudo.substring(0, danca).replaceAll("[},]+$", "").getBytes(StandardCharsets.UTF_8));
			}
		assertEquals("b8e0b8221b0daba4d013636a554f24ec05d1e797f315d72605b20053a936ad4a", HexFormat.of().formatHex(soma.digest()));
	}

	/** O arrasta-pé: o mesmo compasso nas 24, fecha o laço, roda uma volta inteira cada um na sua vez, e o par é o espelho. */
	@Test
	void asVinteEQuatroDancamNoMesmoCompasso() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final Animacoes.Ficha f = Animacoes.de(e.id());
			for (String nome : List.of("dancar", "dancar_par")) {
				final JsonObject clipe = clipes(e.id()).getAsJsonObject("animation." + e.id() + "." + nome);
				assertNotNull(clipe, e.id() + " " + nome);
				assertTrue(clipe.get("loop").getAsBoolean(), e.id());
				assertEquals(GaloEntity.COMPASSO, f.ticks(nome), e.id() + ": o mesmo tempo para todos, senão o par desencontra");
				final int sinal = nome.equals("dancar") ? 1 : -1;
				final JsonObject ossos = clipe.getAsJsonObject("bones");
				for (String peca : ossos.keySet())
					for (String canal : List.of("rotation", "position", "scale")) {
						if (!ossos.getAsJsonObject(peca).has(canal) || ossos.getAsJsonObject(peca).get(canal).isJsonArray())
							continue;
						final double[] a = pose(clipe, peca, canal, false), b = pose(clipe, peca, canal, true);
						if (canal.equals("rotation") && (peca.equals(e.id()) || peca.equals("nuvem")))
							assertEquals(peca.equals("nuvem") ? 360 * sinal : -360 * sinal, b[1] - a[1], 1, e.id() + " " + peca + ": uma volta inteira, cada um para o seu lado");
						else
							assertArrayEquals(a, b, 0.05, e.id() + " " + nome + " " + peca + " " + canal + ": o laço fecha sem salto");
					}
				// dois passos para um lado: quem abre vai para a esquerda dele, o par para a direita
				double longe = 0;
				for (JsonElement c : ossos.getAsJsonObject(e.id()).getAsJsonObject("position").asMap().values())
					longe = Math.max(longe, sinal * c.getAsJsonArray().get(0).getAsDouble());
				assertTrue(longe > 5, e.id() + " " + nome + ": anda de lado (" + longe + ")");
				// ninguém dança parado: as pernas, se tem, pisam
				if (!e.id().equals("libeloco"))
					assertTrue(ossos.keySet().stream().filter(o -> o.startsWith("pe_") && ossos.getAsJsonObject(o).has("rotation")).count() == 2, e.id() + ": os dois pés");
			}
			assertTrue(f.danca().frente() > 0.3 && f.danca().roda() >= f.danca().frente() * 0.9 && f.danca().lado() > 0.5, e.id());
		}
	}

	/** Os dez gestos do trabalho, nas 24: curtos, começam e acabam na pose neutra (somam por cima de qualquer pose) e batem na metade. */
	@Test
	void asVinteEQuatroBatemAsaNumVooCurto() throws IOException {
		int novos = 0;
		for (Especie e : DadosGaletocraft.get().especies()) {
			// três já vieram com o voo delas em laço; o do Alvorante sobe e pousa, e por isso ele também esvoaça
			final boolean aprovado = Animacoes.de(e.id()).tem("voo") && clipes(e.id()).getAsJsonObject("animation." + e.id() + ".voo").has("loop");
			assertEquals(aprovado, Animacoes.de(e.id()).voa(), e.id());
			assertEquals(!aprovado, Animacoes.de(e.id()).tem("esvoacar"), e.id() + ": voa em laço ou esvoaça, nunca nenhum dos dois");
			if (aprovado)
				continue;
			novos++;
			final JsonObject clipe = clipes(e.id()).getAsJsonObject("animation." + e.id() + ".esvoacar"), ossos = clipe.getAsJsonObject("bones");
			assertTrue(clipe.get("loop").getAsBoolean() && ossos.size() >= 5, e.id());
			assertTrue(Animacoes.de(e.id()).ticks("esvoacar") <= 14, e.id() + ": bate depressa");
			for (String peca : ossos.keySet())
				for (String canal : List.of("rotation", "position", "scale"))
					if (ossos.getAsJsonObject(peca).has(canal) && !ossos.getAsJsonObject(peca).get(canal).isJsonArray())
						assertArrayEquals(pose(clipe, peca, canal, false), pose(clipe, peca, canal, true), 0.05, e.id() + " " + peca + " " + canal + ": o laço fecha sem salto");
		}
		assertEquals(21, novos);
	}

	@Test
	void asVinteEQuatroTemOsDezGestosDoTrabalho() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final JsonObject clipes = clipes(e.id());
			for (Talento t : Talento.values()) {
				final String nome = "trabalho_" + t.id(), onde = e.id() + " " + nome;
				final JsonObject clipe = clipes.getAsJsonObject("animation." + e.id() + "." + nome);
				assertNotNull(clipe, onde);
				assertTrue(!clipe.has("loop") || !clipe.get("loop").getAsBoolean(), onde + ": um golpe só");
				final int ticks = Animacoes.de(e.id()).ticks(nome);
				assertTrue(ticks >= 16 && ticks <= 24 && ticks % 2 == 0, onde + ": " + ticks + " ticks");
				assertEquals(ticks, clipe.get("animation_length").getAsDouble() * 20, 1e-6, onde);
				final JsonObject ossos = clipe.getAsJsonObject("bones");
				assertTrue(ossos.size() >= 6, onde + ": o corpo todo entra no gesto");
				for (String peca : ossos.keySet())
					for (String canal : List.of("rotation", "position", "scale")) {
						final double[] a = pose(clipe, peca, canal, false), b = pose(clipe, peca, canal, true);
						// o giro leva o repouso do osso somado; por isso ele é comparado com ele mesmo
						assertArrayEquals(a, b, 0.15, onde + " " + peca + " " + canal + ": acaba onde começou");
						if (canal.equals("position"))
							assertArrayEquals(new double[3], a, 0.05, onde + " " + peca + ": começa no lugar");
						if (canal.equals("scale"))
							assertArrayEquals(new double[] { 1, 1, 1 }, a, 0.02, onde + " " + peca + ": começa do tamanho dele");
					}
				if (t == Talento.MINA || t == Talento.PESCA)
					assertEquals(ticks / 40.0, maisBaixo(ossos.getAsJsonObject("corpo").getAsJsonObject("rotation")), 0.051, onde + ": a bicada cai na metade");
			}
		}
	}

	/** O teimoso do Mutirão: deitado como quem dorme, de olho aberto, e um bocejo por cima de qualquer pose. */
	@Test
	void asVinteEQuatroDeitamDeOlhoAbertoEBocejam() throws IOException {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final JsonObject clipes = clipes(e.id()), deitado = clipes.getAsJsonObject("animation." + e.id() + ".deitado"), dormir = clipes.getAsJsonObject("animation." + e.id() + ".dormir"),
					bocejar = clipes.getAsJsonObject("animation." + e.id() + ".bocejar");
			assertNotNull(deitado, e.id());
			assertNotNull(bocejar, e.id());
			assertTrue(deitado.get("loop").getAsBoolean(), e.id());
			final JsonObject ossos = deitado.getAsJsonObject("bones"), dormindo = dormir.getAsJsonObject("bones");
			assertEquals(dormindo.get("corpo"), ossos.get("corpo"), e.id() + ": o corpo fica como o de quem dorme");
			assertTrue(!ossos.equals(dormindo), e.id() + ": mas os olhos não");
			for (String peca : ossos.keySet())
				for (String canal : List.of("rotation", "position", "scale"))
					assertArrayEquals(pose(deitado, peca, canal, false), pose(deitado, peca, canal, true), 0.05, e.id() + " " + peca + " " + canal + ": a volta fecha sem salto");
			assertTrue(!bocejar.has("loop") || !bocejar.get("loop").getAsBoolean(), e.id());
			for (String peca : bocejar.getAsJsonObject("bones").keySet())
				for (String canal : List.of("rotation", "position", "scale")) {
					final double[] a = pose(bocejar, peca, canal, false);
					assertArrayEquals(a, pose(bocejar, peca, canal, true), 0.15, e.id() + " " + peca + " " + canal + ": o bocejo acaba onde começou");
					if (canal.equals("position"))
						assertArrayEquals(new double[3], a, 0.05, e.id() + " " + peca);
				}
		}
	}

	/** A hora da chave em que o osso está mais inclinado para a frente. */
	private static double maisBaixo(JsonObject chaves) {
		double hora = 0, maior = -999;
		for (var c : chaves.asMap().entrySet())
			if (c.getValue().isJsonArray() && c.getValue().getAsJsonArray().get(0).getAsDouble() > maior) {
				maior = c.getValue().getAsJsonArray().get(0).getAsDouble();
				hora = Double.parseDouble(c.getKey());
			}
		return hora;
	}
}
