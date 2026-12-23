package br.galetocraft.texto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import br.galetocraft.texto.Textos.Lingua;

/** Os textos em português e em inglês: mesmas chaves, mesmas lacunas, e os arquivos do jogo em dia com ferramentas/idiomas. */
class IdiomasTest {
	private static final Pattern LACUNA = Pattern.compile("%(?:(\\d+)\\$)?s");
	/** Chamada de texto no código com a chave escrita ali: Textos.t("rival.chegou"...), s("..."), em(alguém, "..."). */
	private static final Pattern CHAMADA = Pattern.compile("Textos\\s*\\.\\s*(?:(?:t|s)\\(\\s*|em\\(\\s*[^\"]*?,\\s*)\"([a-z0-9_.]+)\"\\s*([,)])");

	private static TreeSet<Integer> lacunas(String texto) {
		final TreeSet<Integer> l = new TreeSet<>();
		int n = 0;
		for (Matcher m = LACUNA.matcher(texto.replace("%%", "")); m.find();)
			l.add(m.group(1) != null ? Integer.parseInt(m.group(1)) : ++n);
		return l;
	}

	@Test
	void asDuasLinguasTemAsMesmasChavesELacunas() {
		final Map<String, String> pt = Lingua.PT.textos(), en = Lingua.EN.textos();
		assertEquals(new TreeSet<>(pt.keySet()), new TreeSet<>(en.keySet()));
		pt.forEach((k, v) -> assertEquals(lacunas(v), lacunas(en.get(k)), k));
	}

	@Test
	void osArquivosDoJogoEstaoEmDiaComOsFragmentos() throws IOException {
		final Map<String, String> pt = new TreeMap<>(), en = new TreeMap<>();
		try (Stream<Path> arquivos = Files.list(Path.of("../ferramentas/idiomas"))) {
			for (Path a : arquivos.filter(a -> a.toString().endsWith(".json")).toList())
				JsonParser.parseString(Files.readString(a)).getAsJsonObject().entrySet().forEach(e -> {
					final String k = e.getKey().matches("(block|item|entity|key|gamerule|itemGroup|subtitles|stat|container)\\..*") ? e.getKey() : "galetocraft." + e.getKey();
					final JsonArray par = e.getValue().getAsJsonArray();
					pt.put(k, par.get(0).getAsString());
					en.put(k, par.get(1).getAsString());
				});
		}
		assertEquals(pt, new TreeMap<>(Lingua.PT.textos()), "rode python3 ferramentas/idiomas.py");
		assertEquals(en, new TreeMap<>(Lingua.EN.textos()), "rode python3 ferramentas/idiomas.py");
	}

	@Test
	void todaChaveEscritaNoCodigoExiste() throws IOException {
		final List<String> faltam = new ArrayList<>();
		for (String raiz : List.of("src/main/java", "src/client/java"))
			try (Stream<Path> arquivos = Files.walk(Path.of(raiz))) {
				for (Path a : arquivos.filter(a -> a.toString().endsWith(".java")).toList())
					for (Matcher m = CHAMADA.matcher(Files.readString(a)); m.find();)
						if (!m.group(1).endsWith(".") && !Lingua.PT.textos().containsKey("galetocraft." + m.group(1)))
							faltam.add(a.getFileName() + ": " + m.group(1));
			}
		assertTrue(faltam.isEmpty(), "textos sem tradução: " + faltam);
	}

	@Test
	void quemJogaEmPortuguesLeEmPortuguesEORestoEmIngles() {
		assertEquals(Lingua.PT, Lingua.de("pt_br"));
		assertEquals(Lingua.PT, Lingua.de("pt_pt"));
		assertEquals(Lingua.EN, Lingua.de("en_us"));
		assertEquals(Lingua.EN, Lingua.de("ja_jp"));
		assertEquals("Taturico, o Teimoso", Textos.em(Lingua.PT, "apelido.completo.m", "Taturico", "Teimoso"));
		assertEquals("Taturico the Stubborn", Textos.em(Lingua.EN, "apelido.completo.m", "Taturico", "Stubborn"));
	}
}
