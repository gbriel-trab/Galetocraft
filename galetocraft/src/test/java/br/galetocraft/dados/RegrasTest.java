package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Confere os dados exportados e as fórmulas contra os valores escritos nas normas do banco vigente. */
class RegrasTest {
	private final DadosGaletocraft d = DadosGaletocraft.get();

	private Especie esp(String id) {
		final Especie e = d.especie(id);
		assertNotNull(e, "espécie ausente: " + id);
		return e;
	}

	@Test
	void especiesDoModExistemNoBanco() {
		assertEquals(52, d.totalEspecies());
		for (String id : List.of("pirococo", "cocorrego", "esporoco", "cocorak", "cocorion", "cocorvolt", "taturico",
				"axococo", "vagalo", "morcegalo", "espinhoco", "salambrasa", "renacoco"))
			esp(id);
		assertEquals(1.0, esp("cocorion").probabilidadeMacho());
		assertEquals(0.0, esp("esporoco").probabilidadeMacho());
	}

	@Test
	void trintaGolpesPorEspecie() {
		for (Especie e : d.especies())
			assertEquals((e.primeiraForma() ? 27 : 30) + (chamaCampoNovo(e) ? 1 : 0), d.golpes(e.numero()).size(), e.nome()); // a primeira forma ainda não sabe os três que são só da adulta
	}

	/** Quem é de Gelo ou de Escuridão aprende com Mestre um golpe a mais: o que chama a Nevasca ou o Santuário das Sombras. Nas fichas do Vésperon (#041) em diante ele já vem nos 30. */
	private static boolean chamaCampoNovo(Especie e) {
		return e.numero() < 41 && (e.elementos().contains(Elemento.GELO) || e.elementos().contains(Elemento.ESCURIDAO));
	}

	@Test
	void quemEDeGeloOuDeEscuridaoSabeChamarOCampoDele() {
		for (Especie e : d.especies())
			if (e.elementos().contains(Elemento.GELO) || e.elementos().contains(Elemento.ESCURIDAO))
				assertTrue(d.golpes(e.numero()).stream().anyMatch(g -> g.id().equals("primeira_neve") || g.id().equals("cai_a_noite")), e.nome());
	}

	/** Tabela da regra "Tipagem Dupla V1" (13/11/2026). */
	@Test
	void tipagemDupla() {
		final Especie faiscoco = esp("faiscoco"), carangoco = esp("carangoco"), castoroco = esp("castoroco"),
				quartzalo = esp("quartzalo"), mariposoco = esp("mariposoco");
		assertEquals(4.0, Regras.multiplicadorElemental(d, Elemento.TERRA, faiscoco));
		assertEquals(0.25, Regras.multiplicadorElemental(d, Elemento.AR, faiscoco));
		assertEquals(0.25, Regras.multiplicadorElemental(d, Elemento.FOGO, carangoco));
		assertEquals(2.0, Regras.multiplicadorElemental(d, Elemento.AGUA, carangoco));
		assertEquals(4.0, Regras.multiplicadorElemental(d, Elemento.AR, castoroco));
		assertEquals(0.5, Regras.multiplicadorElemental(d, Elemento.FOGO, quartzalo));
		assertEquals(2.0, Regras.multiplicadorElemental(d, Elemento.PLANTA, quartzalo));
		assertEquals(2.0, Regras.multiplicadorElemental(d, Elemento.FOGO, mariposoco));
		assertEquals(1.0, Regras.multiplicadorElemental(d, Elemento.NEUTRO, faiscoco));
		assertEquals(1.0, Regras.multiplicadorElemental(d, null, faiscoco));
	}

	@Test
	void elementoUnicoEQuetzalcoco() {
		assertEquals(2.0, Regras.multiplicadorElemental(d, Elemento.AGUA, esp("pirococo")));
		assertEquals(0.5, Regras.multiplicadorElemental(d, Elemento.PLANTA, esp("pirococo")));
		// Ar e Planta, sem o Nexo (28/12/2026): a conta de qualquer um com dois elementos
		assertEquals(List.of(Elemento.AR, Elemento.PLANTA), esp("quetzalcoco").elementos());
		assertEquals(4.0, Regras.multiplicadorElemental(d, Elemento.FOGO, esp("quetzalcoco")));
		assertEquals(4.0, Regras.multiplicadorElemental(d, Elemento.GELO, esp("quetzalcoco")));
		assertEquals(2.0, Regras.multiplicadorElemental(d, Elemento.AR, esp("quetzalcoco")));
		assertEquals(1.0, Regras.multiplicadorElemental(d, Elemento.ELETRICO, esp("quetzalcoco")));
		assertEquals(0.25, Regras.multiplicadorElemental(d, Elemento.ESCURIDAO, esp("quetzalcoco")));
		assertEquals(0.5, Regras.multiplicadorElemental(d, Elemento.TERRA, esp("quetzalcoco")));
	}

	/** Curva R5.4: 1/4 no nível 1, o valor-base no 50 e 3/2 no 100. */
	@Test
	void atributosPorNivel() {
		final Especie p = esp("pirococo"); // AtM 185 no nível 50
		assertEquals(185, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 50));
		assertEquals(277, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 100));
		assertEquals(46, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 1));
		assertEquals(Regras.atributo(d, p, Atributo.HP, 100), Regras.atributo(d, p, Atributo.HP, 150));
		assertEquals(Math.round((1.1 * 90 + 20) * 1.0 + 10), Regras.atributo(d, p, Atributo.HP, 50)); // 129
		assertTrue(Regras.atributo(d, p, Atributo.VELOCIDADE, 30) < Regras.atributo(d, p, Atributo.VELOCIDADE, 31));
	}

	/** T(N) = (N-1)^3 + 10(N-1)^2: tabela cocorideo_xp_niveis_v1260 (0, 11, 48, 117...). */
	@Test
	void xpPorNivel() {
		assertEquals(0, d.xpTotal(1));
		assertEquals(11, d.xpTotal(2));
		assertEquals(48, d.xpTotal(3));
		assertEquals(117, d.xpTotal(4));
		assertEquals(2, Regras.nivelPorXp(d, 47));
		assertEquals(3, Regras.nivelPorXp(d, 48));
		assertEquals(100, Regras.nivelPorXp(d, Long.MAX_VALUE / 2));
	}

	/** A XP da Pena é de mundos antigos, e ainda vale como piso: marcos 1000/4000/11000/26000. */
	@Test
	void nivelDaPenaPelaXpAntiga() {
		assertEquals(1, Regras.nivelPena(d, 999));
		assertEquals(2, Regras.nivelPena(d, 1000));
		assertEquals(4, Regras.nivelPena(d, 11000));
		assertEquals(5, Regras.nivelPena(d, 999_999));
		for (int n = 1; n <= 5; n++)
			assertEquals(n, Regras.nivelPena(d, d.xpTotalPena(n)), "o que se guarda para o nível " + n);
	}

	/** Esquiva 5–10%, golpe adicional 15–50% (só se mais rápido) e XP de Rinha (v1260). */
	@Test
	void formulasDaRinha() {
		assertEquals(7.5, Regras.chanceEsquiva(50, 50), 1e-9);
		assertEquals(5.0, Regras.chanceEsquiva(1000, 1), 1e-9);
		assertEquals(10.0, Regras.chanceEsquiva(1, 1000), 1e-9);
		assertEquals(0.0, Regras.chanceGolpeAdicional(50, 50), 1e-9);
		assertEquals(15.0, Regras.chanceGolpeAdicional(55, 50), 1e-9);
		assertEquals(50.0, Regras.chanceGolpeAdicional(300, 50), 1e-9);
		assertEquals(175, Regras.xpRinha(d, "Comum", 10, 10, "PvE_selvagem"));
		assertEquals((long) Math.floor(175 * 2.3), Regras.xpRinha(d, "Mítico", 10, 10, "PvE_selvagem"));
		assertEquals(762, Regras.xpRinha(d, "Comum", 10, 100, "PvE_selvagem"));
	}

	/** Pagar melhor no mato (24/12): a vitória vale pelo nível de quem luta. Contra quem é bem mais fraco, a metade; nunca menos do que valia. */
	@Test
	void aVitoriaValePeloNivelDeQuemLuta() {
		final int[][] caipira = { { 10, 10, 175 }, { 20, 10, 227 }, { 50, 30, 387 }, { 50, 45, 658 }, { 50, 50, 775 }, { 50, 60, 1202 }, { 80, 50, 612 },
				{ 100, 50, 762 } };
		for (int[] x : caipira)
			assertEquals(x[2], Regras.xpRinha(d, "Comum", x[1], x[0], "PvE_selvagem"), "nível " + x[0] + " contra " + x[1]);
		for (String raridade : new String[] { "Comum", "Raro", "Épico", "Mítico", "Lendário" })
			for (int meu = 1; meu <= Regras.NIVEL_MAXIMO; meu++) {
				long antes = 0;
				for (int dele = 1; dele <= Regras.NIVEL_MAXIMO; dele++) {
					final long xp = Regras.xpRinha(d, raridade, dele, meu, "PvE_selvagem"), base = Regras.xpCapturaRepetida(d, raridade, dele, meu);
					final String quem = raridade + ", " + meu + " contra " + dele;
					assertTrue(xp >= antes, quem + ": mais forte nunca paga menos");
					assertTrue(xp >= base, quem + ": nunca menos do que na 0.3.0");
					if (dele >= meu)
						assertEquals(base, xp, quem + ": contra iguais e mais fortes nada mudou");
					antes = xp;
				}
			}
	}

	/** A conta feita em decimal, sem ponto flutuante: 760 × 1,15 são 874, e não 873,99… */
	@Test
	void aXpNaoPerdeUmPontoNoArredondamento() {
		assertEquals(874, Regras.xpRinha(d, "Comum", 49, 44, "PvE_selvagem"));
		final Map<String, String> vale = Map.of("Comum", "1", "Raro", "1.25", "Épico", "1.9", "Mítico", "2.3", "Lendário", "2.8");
		vale.forEach((raridade, vezes) -> {
			for (int meu = 1; meu <= Regras.NIVEL_MAXIMO; meu++)
				for (int dele = 1; dele <= Regras.NIVEL_MAXIMO; dele++) {
					final BigDecimal ajuste = BigDecimal.ONE.add(new BigDecimal("0.03").multiply(BigDecimal.valueOf(dele - meu)));
					final String quem = raridade + ", " + meu + " contra " + dele;
					assertEquals(conta(Math.max(meu, dele), vezes, ajuste.max(new BigDecimal("0.5"))), Regras.xpRinha(d, raridade, dele, meu, "PvE_selvagem"), quem);
					assertEquals(conta(dele, vezes, ajuste.max(new BigDecimal("0.25"))), Regras.xpCapturaRepetida(d, raridade, dele, meu), quem + ", captura repetida");
				}
		});
	}

	private static long conta(int nivel, String vezes, BigDecimal ajuste) {
		return BigDecimal.valueOf(25 + 15 * nivel).multiply(new BigDecimal(vezes)).multiply(ajuste.min(new BigDecimal("1.5"))).longValue();
	}

	/**
	 * Equilíbrio (21/11): no espelho, um golpe forte (Penas de Brasa, 100) tira ~45–55% do HP em QUALQUER nível
	 * (2 acertos, sem esponja); o golpe básico grátis (40) fica perto de 20%; e 5 níveis acima bate bem mais forte.
	 */
	@Test
	void equilibrioPorNivel() {
		final Especie p = esp("pirococo");
		for (int nivel : new int[] { 1, 5, 10, 25, 50, 75, 100 }) {
			final int hp = Regras.atributo(d, p, Atributo.HP, nivel);
			final int atm = Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, nivel);
			final int dfm = Regras.atributo(d, p, Atributo.DEFESA_MAGICA, nivel);
			final double f = Regras.fatorNivel(d, nivel);
			final double forte = Regras.danoBasico(100, atm, dfm, f) / (double) hp;
			final double basico = Regras.danoBasico(40, atm, dfm, f) / (double) hp;
			assertTrue(forte >= 0.35 && forte <= 0.50, "nível " + nivel + ": forte = " + forte);
			assertTrue(basico >= 0.13 && basico <= 0.21, "nível " + nivel + ": básico = " + basico);
		}
		// no nível 50 o fator é 1
		assertEquals(Regras.danoBasico(100, 185, 95), Regras.danoBasico(100, 185, 95, Regras.fatorNivel(d, 50)));
		// 5 níveis acima: dano bem maior que no espelho
		final int hp10 = Regras.atributo(d, p, Atributo.HP, 10);
		final double espelho = Regras.danoBasico(100, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 10),
				Regras.atributo(d, p, Atributo.DEFESA_MAGICA, 10), Regras.fatorNivel(d, 10)) / (double) hp10;
		final double acima = Regras.danoBasico(100, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 15),
				Regras.atributo(d, p, Atributo.DEFESA_MAGICA, 10), Regras.fatorNivel(d, 15)) / (double) hp10;
		assertTrue(acima > espelho * 1.25, espelho + " -> " + acima);
	}

	/** Sangue: cada ponto soma 0,5 ao valor da ficha (Sangue 40 = +20 no nível 50). */
	@Test
	void sangueConta() {
		final Especie p = esp("pirococo");
		assertEquals(185 + 20, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 50, 40, 0));
		assertEquals(185, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 50, 0, 0));
		assertTrue(Regras.atributo(d, p, Atributo.HP, 50, 40, 0) > Regras.atributo(d, p, Atributo.HP, 50, 1, 0));
	}

	@Test
	void dano() {
		assertEquals(40, Regras.danoBasico(100, 100, 100)); // ritmo de 22/12/2026: sem o ×1,2 do banco
		assertEquals(1, Regras.danoBasico(1, 1, 1000));
		assertEquals(96, Regras.danoElemental(48, 2.0));
		assertEquals(12, Regras.danoElemental(48, 0.25));
	}
}
