package br.galetocraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import org.junit.jupiter.api.Test;

/** Os arquivos como vão para o .jar, depois da montagem: o Minecraft perdoa um JSON torto, mas os outros programas não. */
class ArquivosDoModTest {
	private static final Path MONTADOS = Path.of("build/resources/main");

	@Test
	void todoJsonAbreSemPerdao() throws IOException {
		final List<String> tortos = new ArrayList<>();
		int quantos = 0;
		try (Stream<Path> arquivos = Files.walk(MONTADOS)) {
			for (Path a : arquivos.filter(a -> a.toString().endsWith(".json") || a.toString().endsWith(".mcmeta")).sorted().toList()) {
				quantos++;
				try {
					abrir(a);
				} catch (JsonParseException e) {
					tortos.add(MONTADOS.relativize(a) + ": " + e.getMessage());
				}
			}
		}
		assertEquals(List.of(), tortos);
		assertTrue(quantos > 350, "só " + quantos + " arquivos: a pasta é outra?");
	}

	@Test
	void aFichaDoModDizTudo() throws IOException {
		final JsonObject f = abrir(MONTADOS.resolve("fabric.mod.json"));
		assertTrue(f.get("version").getAsString().matches("\\d+\\.\\d+\\.\\d+.*"), "a versão entra na montagem");
		final String[] linguas = f.get("description").getAsString().split("\n\n");
		assertEquals(2, linguas.length, "a descrição em português e em inglês, uma embaixo da outra");
		assertTrue(linguas[0].contains("somos contra") && linguas[1].contains("we stand against it"), "o aviso vem nas duas");
	}

	private static JsonObject abrir(Path a) throws IOException {
		try (Reader r = Files.newBufferedReader(a)) {
			final JsonReader leitor = new JsonReader(r);
			leitor.setStrictness(Strictness.STRICT);
			return JsonParser.parseReader(leitor) instanceof JsonObject o ? o : new JsonObject();
		}
	}
}
