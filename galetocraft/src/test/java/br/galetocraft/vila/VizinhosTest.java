package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import br.galetocraft.comercio.NomesDeGente;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Quem mora numa vila: de onde veio cada um, e ninguém com o corpo nem com o nome do outro. */
class VizinhosTest {
	/** Quantos a maior cidade põe nas casas e na praça dela. */
	private static final int NAS_CASAS = 37, NA_PRACA = 5;
	private static final List<PovoDoMundo> UM = PovosDeMentira.povos(1), QUINZE = PovosDeMentira.povos(15);
	private static final String DELES = UM.getFirst().id();

	private static Vila vila(int v, String estilo, String tamanho) {
		return new Vila(new BlockPos(v * 1601 - 200_000, 60 + v % 60, v * -977), estilo, tamanho, Component.empty());
	}

	/** Quem vende: o corpo da gente de sempre sai do lugar da banca, e aqui de qualquer um. */
	private static List<Pessoa> bancas(Vizinhos v, int corpos) {
		return Oficio.DE_BANCA.stream().map(o -> v.vendedor(o, (corpos >> o.ordinal()) % o.corpos)).toList();
	}

	private static List<Pessoa> casas(Vizinhos v, int quantos) {
		return IntStream.range(0, quantos).mapToObj(v::morador).toList();
	}

	private static List<Pessoa> todos(Vizinhos v, int corpos) {
		final List<Pessoa> l = new ArrayList<>(bancas(v, corpos));
		l.addAll(casas(v, NAS_CASAS));
		l.addAll(praca(v, NA_PRACA));
		return l;
	}

	private static List<Pessoa> praca(Vizinhos v, int quantos) {
		return IntStream.range(0, quantos).mapToObj(i -> v.morador(i - 8)).toList();
	}

	private static String corpo(Pessoa p) {
		return p.cara().isEmpty() ? p.oficio().id() + "_" + p.corpo() : p.cara();
	}

	/** No mapa e na praça só existe um Jair, com quantos povos houver. */
	@Test
	void naMesmaVilaNinguemTemONomeDoOutro() {
		for (List<PovoDoMundo> povos : List.of(List.<PovoDoMundo>of(), UM, QUINZE))
			for (String estilo : List.of("fazenda", DELES))
				for (int v = 0; v < 200; v++) {
					final Map<String, Pessoa> donos = new HashMap<>();
					for (Pessoa p : todos(new Vizinhos(vila(v, estilo, "cidade"), povos), v))
						assertEquals(null, donos.putIfAbsent(NomesDeGente.semTratamento(p.nome()).replace("-san", ""), p), povos.size() + " povos, " + estilo + " " + v + ": outro " + p);
				}
	}

	/** Cidade cheia de um povo de verdade: há mais mulheres (ou homens) dali do que nomes na lista, e mesmo assim ninguém repete. */
	@Test
	void nemQuandoOsNomesDeUmLadoAcabam() {
		for (PovoDoMundo povo : Povos.todos())
			for (int v = 0; v < 60; v++) {
				final Vizinhos cidade = new Vizinhos(vila(v, povo.id(), "cidade"), Povos.todos());
				final List<Pessoa> l = new ArrayList<>(bancas(cidade, v));
				l.addAll(casas(cidade, 70));
				l.addAll(praca(cidade, NA_PRACA));
				final Set<String> nomes = new HashSet<>();
				for (Pessoa p : l)
					assertTrue(nomes.add(NomesDeGente.semTratamento(p.nome()).replace("-san", "")), povo.id() + " " + v + ": outro " + p);
				assertTrue(l.stream().filter(p -> p.povo().equals(povo.id())).count() > l.size() * 0.6, povo.id() + " " + v + ": a cidade continua sendo dele");
			}
	}

	/** Os números de vilas.json: na vila de um povo, 3 em 10 vieram de outro lugar. */
	@Test
	void naVilaDeUmPovoAMaiorParteEDali() {
		final double devia = DadosDaVila.deFora("vila_de_um_povo") / 10.0;
		double soma = 0;
		for (int v = 0; v < 300; v++) {
			final List<Pessoa> l = todos(new Vizinhos(vila(v, DELES, "cidade"), QUINZE), v);
			final double deFora = l.stream().filter(p -> !p.povo().equals(DELES)).count() / (double) l.size();
			assertEquals(devia, deFora, 0.1, "vila " + v);
			soma += deFora;
		}
		assertEquals(devia, soma / 300, 0.03, "e quem cozinha é sempre dali");
	}

	/** Nas vilas de sempre, metade (o aprendiz é um a mais, sempre do mundo). */
	@Test
	void nasVilasDeSempreMetadeVeioDoMundo() {
		for (int v = 0; v < 300; v++) {
			final List<Pessoa> l = todos(new Vizinhos(vila(v, "fazenda", "cidade"), QUINZE), v);
			assertTrue(l.removeIf(p -> Aprendizes.ehAprendiz(p.cara())), "vila " + v + " sem aprendiz");
			final long doMundo = l.stream().filter(p -> !p.cara().isEmpty()).count();
			assertEquals(l.size() * DadosDaVila.deFora("vila_de_sempre") / 10.0, doMundo, 3.5, "vila " + v + ", de " + l.size() + "; os 18 moradores de sempre acabam antes, e no lugar vem mais alguém do mundo");
			assertTrue(l.stream().map(Pessoa::povo).distinct().count() > 10, "de muitos lugares");
		}
	}

	/** Quem vem de fora, na vila de um povo, também pode ser a gente de sempre. */
	@Test
	void quemVemDeForaVemDeQualquerLugar() {
		final Set<String> povos = new HashSet<>();
		for (int v = 0; v < 50; v++)
			todos(new Vizinhos(vila(v, DELES, "cidade"), QUINZE), v).forEach(p -> povos.add(p.povo()));
		final Set<String> quais = QUINZE.stream().map(PovoDoMundo::id).collect(Collectors.toSet());
		quais.add("");
		assertEquals(quais, povos);
	}

	/** Com quinze povos há corpo para todos da maior cidade de sempre; na de um povo só, cada corpo dali sai quase o mesmo tanto. */
	@Test
	void ninguemRepeteCorpoEnquantoHouverOutro() {
		for (int v = 0; v < 200; v++) {
			assertEquals(1, maisRepetido(todos(new Vizinhos(vila(v, "fazenda", "cidade"), QUINZE), v)), "cidade de sempre " + v);
			assertEquals(1, maisRepetido(menor(new Vizinhos(vila(v, DELES, "sitio"), QUINZE), v, 2, 6, 1)), "sítio de um povo " + v);
			final List<Pessoa> media = menor(new Vizinhos(vila(v, DELES, "vila"), QUINZE), v, 4, 12, 3);
			assertEquals(1, maisRepetido(media), "vila de um povo " + v);
			// com dez corpos, a conta dos sete em dez não fecha sem repetir ninguém: perto de metade é dali
			assertTrue(media.stream().filter(p -> p.povo().equals(DELES)).count() >= 9, "a vila de um povo continua sendo dele: " + v);
			final Vizinhos cidade = new Vizinhos(vila(v, DELES, "cidade"), QUINZE);
			final Collection<Long> vezes = contagem(todos(cidade, v).stream().filter(p -> p.povo().equals(DELES)).toList()).values();
			assertTrue(vezes.stream().mapToLong(n -> n).max().orElseThrow() <= 4, "cidade de um povo " + v + ": " + vezes);
		}
	}

	/** Uma vila que não tem todas as bancas. */
	private static List<Pessoa> menor(Vizinhos v, int corpos, int bancas, int moradores, int naPraca) {
		final List<Pessoa> l = new ArrayList<>(bancas(v, corpos).subList(0, bancas));
		l.addAll(casas(v, moradores));
		l.addAll(praca(v, naPraca));
		return l;
	}

	private static Map<String, Long> contagem(List<Pessoa> l) {
		return l.stream().collect(Collectors.groupingBy(VizinhosTest::corpo, Collectors.counting()));
	}

	private static long maisRepetido(List<Pessoa> l) {
		return contagem(l).values().stream().mapToLong(n -> n).max().orElseThrow();
	}

	@Test
	void aComidaDeUmPovoEFeitaPorAlguemDele() {
		for (int v = 0; v < 100; v++)
			assertEquals(DELES, new Vizinhos(vila(v, DELES, "sitio"), QUINZE).vendedor(Oficio.QUITUTES, 0).povo());
	}

	@Test
	void criancaNaoTrabalha() {
		for (String estilo : List.of("fazenda", DELES))
			for (int v = 0; v < 100; v++)
				for (Pessoa p : bancas(new Vizinhos(vila(v, estilo, "cidade"), QUINZE), v))
					assertFalse(p.cara().endsWith("_8") || p.cara().endsWith("_9"), p.toString());
	}

	/** Atrás da mesma porta está sempre a mesma pessoa, seja quem for que bata primeiro. */
	@Test
	void aContaNaoDependeDeQuemPergunta() {
		for (int v = 0; v < 50; v++) {
			final Vila vila = vila(v, v % 2 == 0 ? "praia" : DELES, "cidade");
			final Vizinhos a = new Vizinhos(vila, QUINZE), b = new Vizinhos(vila, QUINZE);
			final Pessoa ultimo = b.morador(NAS_CASAS - 1);
			assertEquals(todos(a, v), todos(b, v));
			assertEquals(ultimo, a.morador(NAS_CASAS - 1));
			assertEquals(a.morador(-8), a.morador(-40), "um bloco fora de lugar não derruba o jogo");
		}
	}

	/** Se o jogo não tem povo nenhum, mora na vila quem sempre morou, com o corpo e o nome de sempre. */
	@Test
	void semPovosEAGenteDeSempre() {
		final Set<String> corpos = new HashSet<>();
		for (Pessoa p : casas(new Vizinhos(vila(3, "serra", "cidade"), List.of()), Oficio.MORADOR.corpos))
			assertTrue(p.cara().isEmpty() && p.oficio() == Oficio.MORADOR && corpos.add(corpo(p)), "os dezoito moradores saem antes de um se repetir: " + p);
	}

	/** Longe das vilas, na feira e na estrada, metade também vem do mundo, e na mesma feira ninguém tem o corpo nem o nome do outro. */
	@Test
	void naEstradaMetadeVemDoMundo() {
		int doMundo = 0;
		for (int feira = 0; feira < 1000; feira++) {
			final Set<String> usados = new HashSet<>(), nomes = new HashSet<>(), corpos = new HashSet<>();
			for (int i = 0; i < 4; i++) {
				final Oficio o = Oficio.DE_BANCA.get((feira + i) % Oficio.DE_BANCA.size());
				final Pessoa p = Povos.sorteada(QUINZE, o, i % o.corpos, feira * 4L + i, usados);
				assertTrue(nomes.add(NomesDeGente.semTratamento(p.nome())) && corpos.add(corpo(p)), "feira " + feira + ": outro " + p);
				assertFalse(p.cara().endsWith("_8") || p.cara().endsWith("_9"), p.toString());
				doMundo += p.cara().isEmpty() ? 0 : 1;
			}
		}
		assertEquals(400 * DadosDaVila.deFora("estrada"), doMundo, 150);
	}

	/** O respeito é o de cada povo: "Dona" e "Seu" são só da gente de sempre. */
	@Test
	void oTratamentoEDoPovo() {
		for (Pessoa p : todos(new Vizinhos(vila(1, DELES, "cidade"), QUINZE), 1)) {
			final String nome = p.nome().getString();
			if (p.cara().isEmpty())
				continue;
			assertFalse(nome.startsWith("Dona ") || nome.startsWith("Seu "), nome);
			assertEquals(p.cara().endsWith("_4") || p.cara().endsWith("_5"), nome.endsWith("-san"), nome);
		}
	}
}
