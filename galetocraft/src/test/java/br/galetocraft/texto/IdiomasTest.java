package br.galetocraft.texto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Campos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.texto.Textos.Lingua;

/** Os textos em português e em inglês: mesmas chaves, mesmas lacunas, e os arquivos do jogo em dia com ferramentas/idiomas. */
class IdiomasTest {
	private static final Pattern LACUNA = Pattern.compile("%(?:(\\d+)\\$)?s");
	/** Chamada de texto no código com a chave escrita ali: Textos.t("rival.chegou"...), s("..."), em(alguém, "..."). */
	private static final Pattern CHAMADA = Pattern.compile("Textos\\s*\\.\\s*(?:(?:t|s)\\(\\s*|em\\(\\s*[^\"]*?,\\s*)\"([a-z0-9_.]+)\"\\s*([,)])");

	/** Uma conta de coisas: a chave e, com uma só, a chave com ".um". */
	private static final Pattern CONTA = Pattern.compile("Textos\\s*\\.\\s*conta\\(\\s*\"([a-z0-9_.]+)\"");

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

	/** O glossário: galeto em inglês é "it". Só gente (Mestre, galista) é "he" ou "she". */
	@Test
	void emInglesOGaletoNaoEElaNemEle() {
		final Pattern gente = Pattern.compile("\\b(?:[Hh]e|[Ss]he|[Hh]im|[Hh]ers?|[Hh]is)\\b");
		Lingua.EN.textos().forEach((chave, texto) -> {
			if (chave.contains(".rival.") || chave.contains(".mato.") || chave.contains(".compadre") || chave.contains(".troca.") || chave.contains(".poleiro.")
					|| chave.contains(".colo.") || chave.contains(".caderneta."))
				assertTrue(!gente.matcher(texto).find(), chave + ": " + texto);
		});
	}

	@Test
	void osArquivosDoJogoEstaoEmDiaComOsFragmentos() throws IOException {
		final Map<String, String> pt = new TreeMap<>(), en = new TreeMap<>();
		try (Stream<Path> arquivos = Files.list(Path.of("../ferramentas/idiomas"))) {
			for (Path a : arquivos.filter(a -> a.toString().endsWith(".json")).toList())
				JsonParser.parseString(Files.readString(a)).getAsJsonObject().entrySet().forEach(e -> {
					final String k = e.getKey().matches("(block|item|entity|key|gamerule|itemGroup|subtitles|stat|container|tag)\\..*") ? e.getKey() : "galetocraft." + e.getKey();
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
				for (Path a : arquivos.filter(a -> a.toString().endsWith(".java")).toList()) {
					final String codigo = Files.readString(a);
					final List<String> chaves = new ArrayList<>(CHAMADA.matcher(codigo).results().map(m -> m.group(1)).toList());
					CONTA.matcher(codigo).results().forEach(m -> chaves.addAll(List.of(m.group(1), m.group(1) + ".um")));
					chaves.stream().filter(k -> !k.endsWith(".") && !Lingua.PT.textos().containsKey("galetocraft." + k)).forEach(k -> faltam.add(a.getFileName() + ": " + k));
				}
			}
		assertTrue(faltam.isEmpty(), "textos sem tradução: " + faltam);
	}

	/** "a 1 bloco" e "Falta 1 Grão", e não "a 1 blocos" e "Faltam 1 Grãos". */
	@Test
	void comUmaCoisaSoOTextoFicaNoSingular() {
		assertEquals(Textos.t("mapa.longe.um"), Textos.conta("mapa.longe", 1));
		assertEquals(Textos.t("mapa.longe", 2), Textos.conta("mapa.longe", 2));
		assertEquals(Textos.t("mapa.longe", 0), Textos.conta("mapa.longe", 0));
	}

	/** Golpes, passivas, hábitos, estados, climas, elementos, raridades e Mestres: o português é o dos dados, e o inglês existe. */
	@Test
	void osTextosDosDadosTemAsDuasLinguas() {
		final List<String> errados = new ArrayList<>();
		final BiConsumer<String, String> confere = (chave, doDado) -> {
			if (!Lingua.EN.textos().containsKey("galetocraft." + chave) || !doDado.equals(Textos.dado(Lingua.PT, chave, null)))
				errados.add(chave + ": " + Textos.dado(Lingua.PT, chave, "(falta)") + " x " + doDado);
		};
		for (Aprendizado.Item i : Aprendizado.get().todos(Lingua.PT)) {
			confere.accept("golpe." + i.id(), i.nome());
			if (i.descricao() != null && !i.descricao().isBlank())
				confere.accept("golpe." + i.id() + ".efeito", Nomes.texto(i.descricao()));
		}
		for (Especie e : DadosGaletocraft.get().especies()) {
			confere.accept("passiva." + e.passivaId(), e.passiva());
			confere.accept("passiva." + e.passivaId() + ".texto", e.passivaDescricao());
			if (e.habito() != null)
				confere.accept("habito." + e.id(), e.habito().texto());
			confere.accept("raridade." + switch (e.raridade()) {
				case "Comum" -> "comum";
				case "Raro" -> "raro";
				case "Épico" -> "epico";
				case "Mítico" -> "mitico";
				case "Lendário" -> "lendario";
				default -> "lendario_original";
			}, Nomes.raridade(e.raridade()));
		}
		for (String e : List.of("Queimadura", "Envenenamento", "Afogamento", "Tontura", "Paralisia", "Congelamento")) {
			confere.accept("estado." + e.toLowerCase(Locale.ROOT), Nomes.estado(e));
			confere.accept("estado." + e.toLowerCase(Locale.ROOT) + ".texto", DadosGaletocraft.get().descricaoEstado(e));
		}
		for (String c : List.of("ensolarado", "chuva", "ventania", "tempestade_areia", "santuario_raizes", "santuario_raios", "nevasca", "santuario_sombras"))
			confere.accept("campo." + c, Campos.get().def(c).nome());
		for (Elemento e : Elemento.values())
			confere.accept("elemento." + e.name().toLowerCase(Locale.ROOT), e.nome);
		for (Aprendizado.Mestre m : Aprendizado.get().mestres()) {
			confere.accept("mestre." + m.slug() + ".nome", m.nome());
			confere.accept("mestre." + m.slug() + ".titulo", m.titulo());
			confere.accept("mestre." + m.slug() + ".fala", m.fala());
		}
		assertTrue(errados.isEmpty(), "rode python3 ferramentas/textos_dados.py e traduza o que falta: " + errados);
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
