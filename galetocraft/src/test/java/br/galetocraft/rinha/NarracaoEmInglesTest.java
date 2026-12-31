package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Golpe;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * As frases da Rinha moram em ferramentas/idiomas (motor.json, rinha.json, captura.json e agrados.json) e saem inteiras nas duas línguas. A mesma luta
 * é narrada em português e em inglês ({@link EnsaiosNarrados}, que passam por todas as frases do motor) e as duas narrações
 * são comparadas linha por linha.
 */
class NarracaoEmInglesTest {
	/** As classes que só falam por meio destes textos. */
	private static final List<String> CLASSES = List.of("Rinha", "MotorSuporte", "Passivas", "Especiais", "Modificador", "Campo", "Protecao", "Regiao", "Agrados");
	/** O que pode ficar em português no código delas, porque não é frase para o jogador. */
	private static final Set<String> NAO_SAO_FRASES = Set.of(
			"Presa Localizada", "Brasa Regeneradora", "Eco Submerso", "Selo da Cabana", // marcas: são os ids delas nos dados
			"Ascensão", // o nome do golpe, se ele ainda não foi traduzido
			"Cabeça", "Cabeça/Crina", // Regiao.curto e Regiao.nome
			"efeito desconhecido em ", "condição desconhecida: ", "campo desconhecido: ", "hábito desconhecido: ", "gasta desconhecido: ", // erros nos dados
			" XP"); // é igual nas duas línguas
	/** Palavras que são as mesmas nas duas línguas. */
	private static final Set<String> NAS_DUAS = Set.of("eclipse", "total", "rinha", "vigor", "galeto", "galetos", "embalo", "crescendo", "finale", "do", "mi", "no", "super", "capture",
			"kg", "nether", "angu", "malagueta", "rapadura", "gong", "mate");
	/** O galeto de um Mestre só aparece em Rinha marcada, que o ensaio não tem: fica com {@link #osNomesDoAdversario}. */
	private static final String DO_MESTRE = "motor.nome.de";

	private static final Pattern LACUNA = Pattern.compile("%(?:\\d+\\$)?s"), NUMERO = Pattern.compile("[+−-]?\\d+"), PALAVRA = Pattern.compile("[\\p{L}']{2,}");
	/** Comentários e textos do Java, na ordem em que aparecem (o grupo 1 é o texto). */
	private static final Pattern TEXTO_NO_CODIGO = Pattern.compile("//[^\\n]*|/\\*.*?\\*/|\"((?:[^\"\\\\]|\\\\.)*)\"(\\s*\\+)?", Pattern.DOTALL);
	/** Acento ou letra com espaço do lado: é frase (ou pedaço de uma), e não chave nem id. */
	private static final Pattern FRASE = Pattern.compile("[À-ÿ]|\\p{L} | \\p{L}");

	private record Linha(String ensaio, String texto) {}

	/** Chave → a frase em cada língua. */
	private static final Map<String, Map<Lingua, String>> FRASES = new TreeMap<>();
	/**
	 * As chaves de motor.json e o que os agrados dizem ao agir: os ensaios passam por todas. As de rinha.json pedem também Mestre,
	 * captura e fim de Rinha, e as do menu ITENS, a tela.
	 */
	private static final Set<String> DO_MOTOR = new TreeSet<>();
	private static final Map<Lingua, List<Linha>> NARRADO = new EnumMap<>(Lingua.class);

	@BeforeAll
	static void ensaiar() throws IOException {
		for (String arquivo : List.of("motor", "rinha", "captura", "agrados"))
			JsonParser.parseString(Files.readString(Path.of("../ferramentas/idiomas/" + arquivo + ".json"))).getAsJsonObject().entrySet().forEach(e -> {
				final JsonArray par = e.getValue().getAsJsonArray();
				FRASES.put(e.getKey(), Map.of(Lingua.PT, par.get(0).getAsString(), Lingua.EN, par.get(1).getAsString()));
				if ("motor".equals(arquivo) || e.getKey().startsWith("agrado."))
					DO_MOTOR.add(e.getKey());
			});
		for (Lingua l : Lingua.values()) {
			final List<Linha> linhas = new ArrayList<>();
			new EnsaiosNarrados(l, (ensaio, texto) -> linhas.add(new Linha(ensaio, texto))).tudo(3 * DadosGaletocraft.get().totalEspecies()); // cada espécie nos níveis 10, 30 e 50
			NARRADO.put(l, linhas);
		}
	}

	private static List<MatchResult> textosNoCodigo(String classe) throws IOException {
		return TEXTO_NO_CODIGO.matcher(Files.readString(Path.of("src/main/java/br/galetocraft/rinha/" + classe + ".java"))).results()
				.filter(m -> m.group(1) != null).toList();
	}

	private static Set<String> palavras(String texto) {
		return PALAVRA.matcher(LACUNA.matcher(texto).replaceAll(" ")).results().map(m -> m.group().toLowerCase()).collect(Collectors.toCollection(TreeSet::new));
	}

	/** Os números de uma linha, com o sinal. O 1 fica de fora: "1 ataque" em inglês é "next attack". */
	private static List<String> numeros(String texto) {
		return NUMERO.matcher(texto).results().map(MatchResult::group).filter(n -> !"1".equals(n)).sorted().toList();
	}

	/** Os pedaços da frase aparecem na linha, nesta ordem? */
	private static boolean traz(String linha, String[] pedacos) {
		int i = 0;
		for (String p : pedacos) {
			i = linha.indexOf(p, i);
			if (i < 0)
				return false;
			i += p.length();
		}
		return true;
	}

	@Test
	void nenhumaFraseFicaEscritaNoCodigo() throws IOException {
		final List<String> soltas = new ArrayList<>();
		for (String classe : CLASSES)
			for (MatchResult m : textosNoCodigo(classe))
				if (FRASE.matcher(m.group(1)).find() && !NAO_SAO_FRASES.contains(m.group(1)))
					soltas.add(classe + ": " + m.group(1));
		assertEquals(List.of(), soltas, "o lugar delas é ferramentas/idiomas: motor.json, rinha.json, captura.json ou agrados.json");
	}

	@Test
	void todaChaveExiste() throws IOException {
		final List<String> faltam = new ArrayList<>();
		for (String classe : CLASSES)
			for (MatchResult m : textosNoCodigo(classe)) {
				final String chave = m.group(1);
				// chave montada ("motor.campo.comeca." + id): aqui basta o começo existir; cada fim passa pelos ensaios
				if ((chave.startsWith("motor.") || chave.startsWith("rinha.") || chave.startsWith("agrado.")) && (m.group(2) == null && !chave.endsWith(".") ? !FRASES.containsKey(chave) : FRASES.keySet().stream().noneMatch(k -> k.startsWith(chave))))
					faltam.add(classe + ": " + chave);
			}
		assertEquals(List.of(), faltam);
	}

	@Test
	void oInglesNaoTemPortugues() {
		final Set<String> portugues = new TreeSet<>();
		FRASES.values().forEach(f -> portugues.addAll(palavras(f.get(Lingua.PT))));
		portugues.removeAll(NAS_DUAS);
		final List<String> tortas = new ArrayList<>();
		FRASES.forEach((chave, f) -> {
			final String en = f.get(Lingua.EN);
			if (en.chars().anyMatch(c -> c > 126 && c != '−' && c != '♪' && c != '·' && c != '→') || palavras(en).stream().anyMatch(portugues::contains))
				tortas.add(chave + ": " + en);
		});
		assertEquals(List.of(), tortas);
	}

	/** As duas línguas mostram os mesmos dados: as mesmas lacunas e os mesmos números escritos. */
	@Test
	void asFrasesTemAsMesmasLacunas() {
		final List<String> tortas = new ArrayList<>();
		FRASES.forEach((chave, f) -> {
			final List<List<String>> l = f.values().stream().map(x -> LACUNA.matcher(x).results().map(MatchResult::group).sorted().toList()).toList();
			final List<List<String>> n = f.values().stream().map(x -> numeros(LACUNA.matcher(x).replaceAll(" "))).toList();
			if (!l.get(0).equals(l.get(1)) || !n.get(0).equals(n.get(1)))
				tortas.add(chave + ": " + f);
		});
		assertEquals(List.of(), tortas);
	}

	/** Uma frase do motor que os ensaios não alcançam passaria pelas outras conferências sem ninguém ver. */
	@Test
	void osEnsaiosPassamPorTodasAsFrasesDoMotor() {
		for (Lingua l : Lingua.values()) {
			final Set<String> linhas = NARRADO.get(l).stream().map(Linha::texto).collect(Collectors.toSet());
			final List<String> faltam = FRASES.entrySet().stream().filter(f -> DO_MOTOR.contains(f.getKey()) && !DO_MESTRE.equals(f.getKey())).filter(f -> {
				final String[] pedacos = LACUNA.split(f.getValue().get(l).replace("%%", "%"));
				return linhas.stream().noneMatch(x -> traz(x, pedacos));
			}).map(Map.Entry::getKey).toList();
			assertEquals(List.of(), faltam, l.name());
		}
	}

	/** A chave que falta aparece como ela mesma, às vezes com maiúscula ("Galetocraft.motor..."), porque a linha começa com ela. */
	@Test
	void nenhumaLinhaMostraChaveNemLacuna() {
		NARRADO.forEach((l, linhas) -> linhas.forEach(x -> assertTrue(!x.texto().toLowerCase().contains("galetocraft.") && !x.texto().contains("%%")
				&& !LACUNA.matcher(x.texto()).find() && !x.texto().contains("null"), l + ": " + x)));
	}

	@Test
	void aMesmaLutaTemOsMesmosNumerosNasDuasLinguas() {
		final List<Linha> pt = NARRADO.get(Lingua.PT), en = NARRADO.get(Lingua.EN);
		assertEquals(pt.size(), en.size());
		for (int i = 0; i < pt.size(); i++) {
			final Linha p = pt.get(i), e = en.get(i);
			assertEquals(p.ensaio(), e.ensaio());
			assertEquals(numeros(p.texto()), numeros(e.texto()), p + " / " + e);
		}
	}

	/** O nome guardado num efeito (o do golpe ou da passiva que o causou) já entra na língua da Rinha. */
	@Test
	void osEfeitosAtivosGuardamONomeNaLinguaDaRinha() {
		final Set<String> soEmPortugues = new TreeSet<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			for (Golpe g : DadosGaletocraft.get().golpes(n))
				if (!g.nome().equals(g.nome(Lingua.EN)))
					soEmPortugues.add(g.nome() + ":");
			final var e = DadosGaletocraft.get().especie(n);
			if (!e.passiva().equals(e.passiva(Lingua.EN)))
				soEmPortugues.add(e.passiva() + ":");
		}
		NARRADO.get(Lingua.EN).stream().filter(x -> x.ensaio().endsWith(" efeito"))
				.forEach(x -> assertTrue(soEmPortugues.stream().noneMatch(x.texto()::startsWith), x.toString()));
	}

	@Test
	void osNomesDoAdversario() {
		assertEquals("Taturico de Braseiro", Textos.em(Lingua.PT, DO_MESTRE, "Taturico", Textos.de(Lingua.PT, "Braseiro")));
		assertEquals("Braseiro's Taturico", Textos.em(Lingua.EN, DO_MESTRE, "Taturico", Textos.de(Lingua.EN, "Braseiro")));
		// quem é chamado com artigo: "do velho", e não "de O velho"
		assertEquals("Taturico do velho", Textos.em(Lingua.PT, DO_MESTRE, "Taturico", Textos.de(Lingua.PT, "O velho")));
		assertEquals("Taturico da casa", Textos.em(Lingua.PT, DO_MESTRE, "Taturico", Textos.de(Lingua.PT, "A casa")));
		assertEquals("the old man's Taturico", Textos.em(Lingua.EN, DO_MESTRE, "Taturico", Textos.de(Lingua.EN, "The old man")));
		// "the wild Taturico" no meio da frase, "The wild Taturico" no começo
		final String nome = Textos.em(Lingua.EN, "motor.nome.indomado", "Taturico");
		assertEquals("The wild Taturico dodged!", new MotorSuporte.Nota(Textos.em(Lingua.EN, "motor.esquivou", nome), null, MotorSuporte.Visual.FALHA).texto());
		assertEquals("The poison in the wild Taturico got worse!",
				new MotorSuporte.Nota(Textos.em(Lingua.EN, "motor.veneno_piorou", nome), null, MotorSuporte.Visual.DEBUFF).texto());
	}
}
