package br.galetocraft.texto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.rinha.Regiao;
import br.galetocraft.texto.Textos.Lingua;

/** As telas nas duas línguas: nenhuma frase escrita no código, todo nome dos dados com tradução e listas na ordem de quem lê. */
class TextosDasTelasTest {
	private static final Path TELAS = Path.of("src/client/java/br/galetocraft/client/tela");
	private static final Pattern COMENTARIO = Pattern.compile("/\\*.*?\\*/|//[^\n]*", Pattern.DOTALL);
	private static final Pattern ENTRE_ASPAS = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
	/** O que pode ficar no código: chave, nome (ou fim de nome) de arquivo ou de campo, formato de número, símbolo solto, a letra de uma tecla e palavra igual nas duas línguas. */
	private static final Pattern SEM_FRASE = Pattern.compile("([_a-z0-9.][A-Za-z0-9_./:]*)?|%0?\\d*[ds]|[^\\p{L}]*(kg)?|[A-Z]|XP |VS|Rinha|Galeto|contra-ataque|(?i:embalo)[ !✔]*");

	private static String codigo(String tela) throws IOException {
		return COMENTARIO.matcher(Files.readString(TELAS.resolve(tela + ".java"))).replaceAll("");
	}

	@Test
	void nenhumaFraseEscritaNoCodigoDasTelas() throws IOException {
		final List<String> sobraram = new ArrayList<>();
		try (Stream<Path> telas = Files.list(TELAS)) {
			for (String tela : telas.map(p -> p.getFileName().toString().replace(".java", "")).sorted().toList())
				for (Matcher m = ENTRE_ASPAS.matcher(codigo(tela)); m.find();)
					if (!SEM_FRASE.matcher(m.group(1)).matches())
						sobraram.add(tela + ": " + m.group(1));
		}
		assertTrue(sobraram.isEmpty(), "passe para ferramentas/idiomas: " + sobraram);
	}

	/** As chaves que o código monta juntando pedaços (o IdiomasTest só vê as escritas inteiras). */
	@Test
	void chavesMontadasExistem() throws IOException {
		final List<String> chaves = new ArrayList<>();
		for (Matcher m = Pattern.compile("(?<![.\\w])dica\\((?:new ItemStack\\([^)]*\\)|\"[^\"]*\"), \"([a-z]+)\"").matcher(codigo("RinhaDetalhes")); m.find();)
			for (String fim : List.of("", ".frase", ".texto"))
				chaves.add("dica." + m.group(1) + fim);
		assertEquals(30, chaves.size(), "são dez dicas de três textos");
		for (Matcher m = Pattern.compile("-> \"([a-z_]+)\"").matcher(codigo("TelaInicial")); m.find();)
			chaves.add("inicial.papel." + m.group(1));
		assertEquals(35, chaves.size(), "são cinco papéis de inicial");
		final DadosGaletocraft d = DadosGaletocraft.get();
		for (Lingua l : Lingua.values()) {
			for (String c : chaves)
				assertTrue(l.textos().containsKey("galetocraft." + c), l + " " + c);
			for (Sexo s : Sexo.values())
				assertTraduzido(s.nome(l));
			for (Especie e : d.especies())
				for (Golpe g : d.golpes(e.numero()))
					assertTraduzido(Nomes.categoria(l, g.categoria()));
		}
		for (Especie e : d.especies())
			if (e.alaPrincipal() != null) {
				assertEquals(e.alaPrincipal() + (e.alaSecundaria() == null ? "" : " / " + e.alaSecundaria()), e.alas(Lingua.PT));
				for (String ala : e.alas(Lingua.EN).split(" / "))
					assertTrue(Lingua.EN.textos().containsValue(ala), e.nome() + ": " + ala);
			}
	}

	/** A dica de cada parte do corpo é uma frase inteira: os números e os atributos nela são os da regra. */
	@Test
	void asPartesDoCorpoDizemOsNumerosDaRegra() {
		for (Lingua l : Lingua.values())
			for (Regiao r : Regiao.values()) {
				final String parte = "detalhes.corpo." + r.name().toLowerCase(Locale.ROOT), perde = "−" + Math.round(-r.deltaRuptura * 100) + "% ";
				assertTrue(Textos.em(l, parte, 55).endsWith(" 55/" + Regiao.RUPTURA), Textos.em(l, parte, 55));
				final String aviso = Textos.em(l, parte + ".exposta"), rompida = Textos.em(l, parte + ".rompida");
				for (String n : List.of(" " + Regiao.EXPOSTA + " ", "+" + Math.round(Regiao.BONUS_EXPOSTA * 100) + "%", " " + Regiao.RUPTURA + " ",
						perde + String.join("/", Arrays.stream(r.afetados).map(a -> a.sigla(l)).toList())))
					assertTrue(aviso.contains(n), aviso + " sem " + n);
				assertTrue(rompida.contains(perde), rompida);
				for (Atributo a : r.afetados)
					assertTrue(rompida.contains(a.nome(l)), rompida + " sem " + a.nome(l));
			}
	}

	private static void assertTraduzido(String texto) {
		assertTrue(!texto.isBlank() && !texto.startsWith("galetocraft."), texto);
	}

	/** Em português nada mudou de lugar; em inglês, a ordem alfabética é a dos nomes em inglês. */
	@Test
	void aOrdemDosGolpesSegueALinguaDeQuemLe() {
		final Aprendizado ap = Aprendizado.get();
		for (Especie e : DadosGaletocraft.get().especies()) {
			assertEquals(ap.porNivel(e.numero()), Aprendizado.paraLer(ap.porNivel(e.numero()), Lingua.PT), e.nome());
			assertEquals(ap.porMestre(e.numero()), Aprendizado.paraLer(ap.porMestre(e.numero()), Lingua.PT), e.nome());
			final List<String> nomes = Aprendizado.paraLer(ap.porMestre(e.numero()), Lingua.EN).stream().map(i -> i.nome(Lingua.EN)).toList();
			assertEquals(nomes.stream().sorted().toList(), nomes, e.nome());
			final List<Integer> niveis = Aprendizado.paraLer(ap.porNivel(e.numero()), Lingua.EN).stream().map(Aprendizado.Item::nivel).toList();
			assertEquals(niveis.stream().sorted().toList(), niveis, e.nome());
		}
		assertEquals(ap.todos(Lingua.PT).stream().map(Aprendizado.Item::id).sorted().toList(), ap.todos(Lingua.EN).stream().map(Aprendizado.Item::id).sorted().toList());
		for (Lingua l : Lingua.values())
			for (int k = 1; k < ap.todos(l).size(); k++) {
				final Aprendizado.Item a = ap.todos(l).get(k - 1), b = ap.todos(l).get(k);
				assertTrue(a.elemento() != b.elemento() || Comparator.<String>naturalOrder().compare(a.nome(l), b.nome(l)) <= 0, a.nome(l) + ", " + b.nome(l));
			}
	}

	@Test
	void pesoComVirgulaEmPortuguesEPontoEmIngles() {
		final Especie taturico = DadosGaletocraft.get().especie("taturico");
		assertEquals("7,5 kg", taturico.peso(Lingua.PT));
		assertEquals("7.5 kg", taturico.peso(Lingua.EN));
	}

	/** Largura na fonte do jogo: quase toda letra anda 6 pixels; as finas estão aqui. */
	private static int largura(String palavra) {
		return palavra.chars().map(c -> "!',.:;i|".indexOf(c) >= 0 ? 2 : "`lìí".indexOf(c) >= 0 ? 3 : "\"()*I[]t{}ÍÎÏîï".indexOf(c) >= 0 ? 4 : "<>fk".indexOf(c) >= 0 ? 5 : 6).sum();
	}

	/** Largura do texto na página da direita do livro (LivroAntigo.desenhar: 380 de livro, 7 de borda e 8 de margem de cada lado). */
	private static final int PAGINA_DO_LIVRO = 380 / 2 - 7 - 16;

	private static int linhas(String texto, int caixa) {
		int n = 1, x = 0;
		for (String p : texto.split(" ")) {
			final int l = largura(p);
			if (x > 0 && x + 4 + l > caixa) {
				n++;
				x = 0;
			}
			x += (x > 0 ? 4 : 0) + l;
		}
		return n;
	}

	/** Página das plumas: embaixo da gravura cabem duas linhas; a terceira cairia em cima do número da página. */
	@Test
	void osTextosDebaixoDaGravuraDasPlumasCabemEmDuasLinhas() {
		for (Lingua l : Lingua.values())
			for (String chave : List.of("plumas.fumaca", "plumas.procure", "plumas.volta")) {
				final String texto = Textos.em(l, chave, 3);
				assertTrue(linhas(texto, PAGINA_DO_LIVRO) <= 2, l + ": " + texto);
			}
	}

	/** O balão da conversa (TelaConversa: 148 de largura, 7 de margem de cada lado, 46 de altura) tem lugar para quatro linhas. */
	@Test
	void asFalasCabemNoBalaoDaConversa() {
		final Pattern doBalao = Pattern.compile("galetocraft\\.(galista\\.desafio\\.\\d|povo\\.\\w+\\.oi\\.1|aprendiz\\.(estrada|galista|(fala|revanche|volte)\\..*))");
		for (Lingua l : Lingua.values()) {
			final List<String> falas = new ArrayList<>();
			l.textos().forEach((chave, texto) -> {
				if (doBalao.matcher(chave).matches())
					falas.add(texto.replace("%s", "Quetzalcocó")); // o nome mais comprido
				else if (chave.startsWith("galetocraft.trio.grao."))
					falas.add(Textos.em(l, "trio.pedido", texto));
			});
			assertTrue(falas.size() > 40, l + ": " + falas.size() + " falas");
			assertEquals(List.of(), falas.stream().filter(f -> linhas(f, 148 - 14) > 4).toList(), l + ": não cabem no balão");
		}
	}

	/** Mestra Maré, Verdejar e Ventania também dão treino e revanche: o que o jogo diz ali não pode chamar o Mestre de "ele". */
	@Test
	void aCadeiraEOTreinoServemParaMestreEMestra() {
		final Pattern ele = Pattern.compile("(?i)\\b(?:d?ele|nele|o Mestre|d?este Mestre)\\b");
		final List<String> erradas = Lingua.PT.textos().entrySet().stream()
				.filter(e -> Stream.of("cadeira.", "rinha.treino.", "mestres.", "plumas.toque").anyMatch(c -> e.getKey().startsWith("galetocraft." + c)))
				.filter(e -> ele.matcher(e.getValue()).find()).map(e -> e.getKey() + ": " + e.getValue()).toList();
		assertEquals(List.of(), erradas);
	}

	/** O livro do Minecraft quebra a linha em 114 pixels: verso mais comprido parte no meio e estraga a estrofe do cordel. */
	@Test
	void cadaVersoDoCordelCabeNumaLinhaDoLivro() {
		for (Lingua l : Lingua.values())
			l.textos().forEach((chave, texto) -> {
				if (chave.matches(".*noite\\.cordel\\.(?:abertura|meio|luta|fim)\\..*"))
					for (String verso : texto.split("\n")) {
						// no lugar do nome, o mais largo de quem joga (16 letras)
						final String inteiro = verso.replace("%s", "W".repeat(16));
						assertEquals(1, linhas(inteiro, 114), l + ", " + chave + ": " + inteiro);
					}
			});
	}
}
