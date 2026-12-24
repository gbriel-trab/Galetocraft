package br.galetocraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * O Fabric joga fora, ao abrir o mundo, todo dado salvo cujo tipo ainda não foi registrado. O tipo nasce com a classe dele, e a
 * classe só nasce quando alguém a usa: se ninguém a chama no {@code registrar()} de alguma parte, o dado se perde a cada vez
 * que o jogo abre (aconteceu com o número do dia).
 */
class DadosSalvosTest {
	@Test
	void todoDadoSalvoERegistradoAntesDeOMundoAbrir() throws IOException {
		final Map<String, String> fontes = new TreeMap<>();
		try (Stream<Path> l = Files.walk(Path.of("src/main/java"))) {
			for (Path p : l.filter(f -> f.toString().endsWith(".java")).toList())
				fontes.put(p.toString(), Files.readString(p)); // o caminho inteiro: há classes de mesmo nome em pastas diferentes
		}
		final List<String> comDados = fontes.entrySet().stream().filter(e -> e.getValue().contains("AttachmentRegistry.create("))
				.map(e -> Path.of(e.getKey()).getFileName().toString().replace(".java", "")).toList();
		assertTrue(comDados.size() > 15, "achou só " + comDados);
		// no mod inteiro, o que roda ao ligar o jogo mora em métodos com estes nomes
		final String aoLigar = fontes.values().stream().flatMap(DadosSalvosTest::corposDoComeco).collect(Collectors.joining("\n"));
		assertEquals(new TreeSet<>(), comDados.stream().filter(c -> !aoLigar.matches("(?s).*\\b" + c + "\\.(registrar\\(|TIPO).*")).collect(Collectors.toCollection(TreeSet::new)),
				"estes guardam dados e ninguém os carrega antes de o mundo abrir");
	}

	/** O que há dentro de cada {@code registrar()} e do {@code onInitialize()} deste arquivo (até a chave que o fecha). */
	private static Stream<String> corposDoComeco(String fonte) {
		return Stream.of("static void registrar() {", "public void onInitialize() {").filter(fonte::contains).map(m -> {
			final int de = fonte.indexOf(m);
			return fonte.startsWith("}", de + m.length()) ? "" : fonte.substring(de, fonte.indexOf("\n\t}", de)); // vazio: "{}"
		});
	}
}
