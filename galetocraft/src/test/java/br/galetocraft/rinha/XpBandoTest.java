package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.PartilhaXp;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import br.galetocraft.spawn.NiveisDoMato;
import net.minecraft.util.RandomSource;

/**
 * De grão em grão (ideia 15): a parte de cada um, o que a XP faz com quem ganha e a tabela do BALANCEAMENTO.md refeita com o
 * motor do jogo. Quem ganha e quem fica de fora, na Rinha e na captura, está na cena XpCena.
 */
class XpBandoTest {
	private static final DadosGaletocraft D = DadosGaletocraft.get();
	private static final Especie CAIPIRA = D.especie("taturico");

	private static Individuo galeto(Especie e, int nivel) {
		return Individuo.novo(e, RandomSource.create(15), nivel);
	}

	// ---------------------------------------------------------------- as partes

	@Test
	void aParteArredondaParaBaixoMasNuncaSome() {
		assertEquals(175, PartilhaXp.parte(175, 1));
		assertEquals(87, PartilhaXp.parte(175, 0.5));
		assertEquals(29, PartilhaXp.parte(100, 0.29), "0,29 × 100 dá 28,99… em ponto flutuante");
		assertEquals(1, PartilhaXp.parte(1, 0.25), "quem tem direito a uma parte leva pelo menos 1");
		assertEquals(0, PartilhaXp.parte(175, 0), "parte zero é zero");
		assertEquals(0, PartilhaXp.parte(0, 1), "vitória que não vale nada não vira 1");
	}

	@Test
	void capturaNovaERepetida() {
		final PartilhaXp cartao = new PartilhaXp(1, 1, 0.5, 1, 0.25, 0.5, 0.01);
		final long vitoria = XpBando.vitoria(CAIPIRA, 10, 10);
		assertEquals(525, vitoria, "três vezes a conta da progressão, que dá 175");
		assertEquals(vitoria, cartao.captura(vitoria, true), "espécie nova vale uma vitória inteira");
		assertEquals(131, cartao.captura(vitoria, false), "uma parte de 25% dela");
		assertEquals(65, PartilhaXp.parte(cartao.captura(vitoria, false), cartao.assistiu()), "e o resto do Bando leva a metade disso");
	}

	/** Metade da conta antiga, e não da vitória: sem isso, passar a Pena em galeto fraco renderia mais do que lutar. */
	@Test
	void capturaRepetidaValePeloNivelDele() {
		assertEquals(XpBando.vitoria(CAIPIRA, 10, 100), XpBando.captura(CAIPIRA, 10, 100, true), "espécie nova: a vitória inteira");
		assertEquals(64, XpBando.captura(CAIPIRA, 10, 100, false));
		assertEquals(262, XpBando.captura(CAIPIRA, 10, 10, false));
		assertEquals(PartilhaXp.parte(XpBando.vitoria(CAIPIRA, 50, 50), PartilhaXp.get().capturaRepetida()), XpBando.captura(CAIPIRA, 50, 50, false),
				"do mesmo nível, as duas contas são uma só");
	}

	/** Pedido da 0.21.0: subir de nível estava difícil. Contra alguém do nível dele, o galeto sobe um nível a cada uma ou duas vitórias até evoluir, e nunca espera mais de sete. */
	@Test
	void subirDeNivelNaoCansa() {
		for (int n = 1; n < Regras.NIVEL_MAXIMO; n++) {
			final double vitorias = (D.xpTotal(n + 1) - D.xpTotal(n)) / (double) XpBando.vitoria(CAIPIRA, n, n);
			assertTrue(vitorias <= (n < 20 ? 1.6 : n < 50 ? 3.7 : 7), n + ": " + vitorias);
		}
	}

	/** Cem serviços são uma vitória, em qualquer nível: ajuda quem trabalha, e a Rinha continua o melhor treino. */
	@Test
	void trabalharTambemEnsina() {
		for (int n : new int[] { 1, 10, 20, 50, 99 })
			assertEquals(XpBando.vitoria(CAIPIRA, n, n), XpBando.doServico(n, 100), "nível " + n);
		assertEquals(5, XpBando.doServico(10, 1));
	}

	// ---------------------------------------------------------------- quem ganha

	@Test
	void subirVariosNiveisDeUmaVezContaTodosOsGolpesDoCaminho() {
		final Individuo ind = galeto(CAIPIRA, 5);
		final XpBando.Ganho ganho = XpBando.ganhar(CAIPIRA, ind, D.xpTotal(30) - D.xpTotal(5));
		assertEquals(30, ganho.subiuPara());
		assertEquals(30, ind.nivel());
		assertEquals(Aprendizado.get().porNivel(CAIPIRA.numero()).stream().filter(g -> g.nivel() > 5 && g.nivel() <= 30).toList(), ganho.golpes());
		assertFalse(ganho.golpes().isEmpty());
	}

	@Test
	void xpQueNaoSobeDeNivelNaoAnunciaNada() {
		final Individuo ind = galeto(CAIPIRA, 20);
		final XpBando.Ganho ganho = XpBando.ganhar(CAIPIRA, ind, 1);
		assertFalse(ganho.subiu());
		assertTrue(ganho.golpes().isEmpty());
		assertEquals(D.xpTotal(20) + 1, ind.xp(), "mas fica guardada");
	}

	@Test
	void golpeNovoSoEntraNaVagaQueOJogadorDeixouLivre() {
		final Aprendizado.Item novo = Aprendizado.get().porNivel(CAIPIRA.numero()).stream().filter(g -> g.nivel() > 25).findFirst().orElseThrow();
		final long falta = D.xpTotal(novo.nivel()) - D.xpTotal(novo.nivel() - 1);
		final List<String> sabe = Aprendizado.get().aprendidosAte(CAIPIRA.numero(), novo.nivel() - 1).stream().map(Aprendizado.Item::id).filter(id -> !id.equals("concentracao")).toList();

		final Individuo comVaga = galeto(CAIPIRA, novo.nivel() - 1);
		comVaga.escolherGolpes(sabe.subList(0, 2));
		XpBando.ganhar(CAIPIRA, comVaga, falta);
		assertEquals(List.of(sabe.get(0), sabe.get(1), novo.id()), comVaga.golpesEscolhidos());

		final Individuo cheio = galeto(CAIPIRA, novo.nivel() - 1);
		cheio.escolherGolpes(sabe.subList(0, 4));
		XpBando.ganhar(CAIPIRA, cheio, falta);
		assertEquals(sabe.subList(0, 4), cheio.golpesEscolhidos(), "a escolha do jogador não é trocada");

		final Individuo automatico = galeto(CAIPIRA, novo.nivel() - 1);
		XpBando.ganhar(CAIPIRA, automatico, falta);
		assertEquals(List.of(), automatico.golpesEscolhidos(), "quem nunca escolheu continua no automático");

		// a ficha da espécie mudou de uma versão para a outra: o golpe que saiu dela não segura a vaga
		final Individuo antigo = galeto(CAIPIRA, novo.nivel() - 1);
		antigo.escolherGolpes(List.of(sabe.get(0), "saiu_da_ficha", sabe.get(1), "saiu_tambem"));
		XpBando.ganhar(CAIPIRA, antigo, falta);
		assertEquals(List.of(sabe.get(0), sabe.get(1), novo.id()), antigo.golpesEscolhidos());
	}

	@Test
	void noNivelMaximoNinguemGanhaNemEAvisado() {
		final Individuo mestre = galeto(CAIPIRA, Regras.NIVEL_MAXIMO);
		final long antes = mestre.xp();
		assertFalse(XpBando.sobe(mestre));
		assertFalse(XpBando.ganhar(CAIPIRA, mestre, 100_000).subiu());
		assertEquals(antes, mestre.xp());
		assertTrue(XpBando.sobe(galeto(CAIPIRA, Regras.NIVEL_MAXIMO - 1)));
	}

	// ---------------------------------------------------------------- a conta do BALANCEAMENTO.md

	private static final String REFAZER = "mudou xp_bando.json, niveis_do_mato.json ou a progressão? rode python3 ferramentas/conta_xp.py --gravar";

	/** O que um Caipira deste nível vale para quem tem este nível. */
	private interface Conta {
		long xp(int nivel, int maior);
	}

	private static final Conta VITORIA = (nivel, maior) -> XpBando.vitoria(CAIPIRA, nivel, maior),
			CAPTURA_REPETIDA = (nivel, maior) -> XpBando.captura(CAIPIRA, nivel, maior, false);

	/** O que um encontro com um Caipira rende em média, pelo sorteio do mato, para quem só enfrenta até tantos níveis acima do seu. */
	private static double mediaAte(Conta conta, int acima, int maior, double... partes) {
		double soma = 0, peso = 0;
		for (NiveisDoMato.Faixa f : NiveisDoMato.FAIXAS)
			for (int nivel = f.de(); nivel <= Math.min(Math.min(f.ate(), NiveisDoMato.tetoDa(DadosGaletocraft.get().especie("taturico"))), maior + acima); nivel++) {
				final double cada = f.chance() / (f.ate() - f.de() + 1);
				long xp = conta.xp(nivel, maior);
				for (double p : partes)
					xp = PartilhaXp.parte(xp, p);
				soma += cada * xp;
				peso += cada;
			}
		return soma / peso;
	}

	private static double media(int maior, double... partes) {
		return mediaAte(VITORIA, Regras.NIVEL_MAXIMO, maior, partes);
	}

	private static int encontros(Conta conta, int de, int ate, double... partes) {
		double xp = D.xpTotal(de);
		int n = 0;
		for (; xp < D.xpTotal(ate); n++)
			xp += mediaAte(conta, Regras.NIVEL_MAXIMO, Regras.nivelPorXp(D, (long) xp), partes);
		return n;
	}

	private static int vitorias(int de, int ate, java.util.function.IntToDoubleFunction cada) {
		double xp = D.xpTotal(de);
		int n = 0;
		for (; xp < D.xpTotal(ate); n++)
			xp += cada.applyAsDouble(Regras.nivelPorXp(D, (long) xp));
		return n;
	}

	private static List<MatchResult> linhas(String regex) throws IOException {
		return Pattern.compile("(?m)^" + regex + "$").matcher(Files.readString(Path.of("../BALANCEAMENTO.md"))).results().toList();
	}

	private static long numero(String escrito) {
		return Long.parseLong(escrito.replace(".", ""));
	}

	@Test
	void aTabelaDeVitoriasEDeCapturasSaiDoMotor() throws IOException {
		final PartilhaXp p = PartilhaXp.get();
		final List<MatchResult> linhas = linhas("\\| (\\d+) ao (\\d+) \\| ([\\d.]+) \\| ([\\d.]+) \\| ([\\d.]+) \\| ([\\d.]+) \\| ([\\d.]+) \\|");
		assertEquals(16, linhas.size(), REFAZER);
		for (MatchResult l : linhas) {
			final int de = Integer.parseInt(l.group(1)), ate = Integer.parseInt(l.group(2));
			assertEquals(D.xpTotal(ate) - D.xpTotal(de), numero(l.group(3)), REFAZER);
			assertEquals(encontros(VITORIA, de, ate, p.lutou()), numero(l.group(4)), l.group() + " " + REFAZER);
			assertEquals(encontros(VITORIA, de, ate, p.assistiu()), numero(l.group(5)), l.group() + " " + REFAZER);
			assertEquals(encontros(CAPTURA_REPETIDA, de, ate, p.lutou()), numero(l.group(6)), l.group() + " " + REFAZER);
			assertEquals(encontros(CAPTURA_REPETIDA, de, ate, p.assistiu()), numero(l.group(7)), l.group() + " " + REFAZER);
		}
	}

	@Test
	void aTabelaDoMatoQueParaNoTetoSaiDoMotor() throws IOException {
		final List<MatchResult> linhas = linhas("\\| (\\d+) ao (\\d+) \\| ([\\d.]+) \\| ([\\d.]+) \\| ([\\d.]+) \\| ([\\d.]+) \\|");
		assertEquals(12, linhas.size(), REFAZER);
		for (MatchResult l : linhas) {
			final int de = Integer.parseInt(l.group(1)), ate = Integer.parseInt(l.group(2));
			assertEquals(vitorias(de, ate, XpBandoTest::media), numero(l.group(3)), l.group() + " " + REFAZER);
			assertEquals(vitorias(de, ate, n -> mediaAte(VITORIA, 5, n)), numero(l.group(4)), l.group() + " " + REFAZER);
			assertEquals(vitorias(de, ate, n -> media(n) + XpBando.daCartela(n) / 3.0), numero(l.group(5)), l.group() + " " + REFAZER); // uma cartela a cada 3 lutas
			assertEquals(vitorias(de, ate, n -> XpBando.vitoria(CAIPIRA, n, n)), numero(l.group(6)), l.group() + " " + REFAZER);
		}
	}

	@Test
	void aTabelaDoBandoAndandoJuntoSaiDoMotor() throws IOException {
		final PartilhaXp p = PartilhaXp.get();
		final List<MatchResult> linhas = linhas("\\| (\\d+) \\| ([\\d.]+) \\| 5 \\| (\\d+) \\|");
		assertEquals(7, linhas.size(), REFAZER);
		for (MatchResult l : linhas) {
			final int ate = Integer.parseInt(l.group(1));
			double luta = D.xpTotal(5), assiste = luta;
			int n = 0;
			for (; luta < D.xpTotal(ate); n++) {
				final int maior = Regras.nivelPorXp(D, (long) luta);
				luta += media(maior, p.lutou());
				assiste += media(maior, p.assistiu());
			}
			assertEquals(n, numero(l.group(2)), l.group() + " " + REFAZER);
			assertEquals(Regras.nivelPorXp(D, (long) assiste), numero(l.group(3)), l.group() + " " + REFAZER);
		}
	}
}
