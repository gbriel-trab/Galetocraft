package br.galetocraft.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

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
		assertEquals(23, d.totalEspecies());
		for (String id : List.of("pirococo", "cocorrego", "esporoco", "cocorak", "cocorion", "cocorvolt", "taturico",
				"axococo", "vagalo", "morcegalo", "espinhoco", "salambrasa", "renacoco"))
			esp(id);
		assertEquals(1.0, esp("cocorion").probabilidadeMacho());
		assertEquals(0.0, esp("esporoco").probabilidadeMacho());
	}

	@Test
	void trintaGolpesPorEspecie() {
		for (Especie e : d.especies())
			assertEquals(30, d.golpes(e.numero()).size(), e.nome());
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
	void elementoUnicoEQuetzacoco() {
		assertEquals(2.0, Regras.multiplicadorElemental(d, Elemento.AGUA, esp("pirococo")));
		assertEquals(0.5, Regras.multiplicadorElemental(d, Elemento.PLANTA, esp("pirococo")));
		// eficácia final fixada pela norma do Nexo
		assertEquals(2.0, Regras.multiplicadorElemental(d, Elemento.ELETRICO, esp("quetzacoco")));
		assertEquals(0.5, Regras.multiplicadorElemental(d, Elemento.TERRA, esp("quetzacoco")));
	}

	/** Curva R5.4: 1/4 no nível 1, o valor-base no 50 e 3/2 no 100. */
	@Test
	void atributosPorNivel() {
		final Especie p = esp("pirococo"); // AtM 185 no nível 50
		assertEquals(185, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 50));
		assertEquals(277, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 100));
		assertEquals(46, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 1));
		assertEquals(Regras.atributo(d, p, Atributo.HP, 100), Regras.atributo(d, p, Atributo.HP, 150));
		assertEquals(Math.round((1.4 * 90 + 30) * 1.0 + 10), Regras.atributo(d, p, Atributo.HP, 50)); // 166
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

	/** P = 100·força/(força + D); força = R·F; D = 1 + (nível−1)/60; Lendário exige Pena 5. */
	@Test
	void chanceDeCaptura() {
		assertEquals(100 * 1.8 / 2.8, Regras.chanceCaptura(d, "Comum", 1, 1, 1, 1), 1e-9);
		final double forca = 0.3 * 2.5, dif = 1 + 49 / 60.0;
		assertEquals(100 * forca / (forca + dif), Regras.chanceCaptura(d, "Mítico", 50, 5, 1, 1), 1e-9);
		assertEquals(0.0, Regras.chanceCaptura(d, "Lendário Original", 50, 4, 1, 1));
		assertTrue(Regras.chanceCaptura(d, "Lendário Original", 50, 5, 1, 1) > 0);
	}

	/** Pena: marcos 1000/4000/11000/26000; XP = base da raridade + 2 × nível (Comum 15, Mítico 90). */
	@Test
	void evolucaoDaPena() {
		assertEquals(1, Regras.nivelPena(d, 999));
		assertEquals(2, Regras.nivelPena(d, 1000));
		assertEquals(4, Regras.nivelPena(d, 11000));
		assertEquals(5, Regras.nivelPena(d, 999_999));
		assertEquals(15 + 2 * 10, Regras.xpCaptura(d, "Comum", 10));
		assertEquals(90 + 2 * 50, Regras.xpCaptura(d, "Mítico", 50));
		assertEquals(135 + 2 * 50, Regras.xpCaptura(d, "Lendário Original", 50));
	}

	/** Esquiva 5–10%, golpe adicional 15–50% (só se mais rápido), H da captura e XP de Rinha (v1260). */
	@Test
	void formulasDaRinha() {
		assertEquals(7.5, Regras.chanceEsquiva(50, 50), 1e-9);
		assertEquals(5.0, Regras.chanceEsquiva(1000, 1), 1e-9);
		assertEquals(10.0, Regras.chanceEsquiva(1, 1000), 1e-9);
		assertEquals(0.0, Regras.chanceGolpeAdicional(50, 50), 1e-9);
		assertEquals(15.0, Regras.chanceGolpeAdicional(55, 50), 1e-9);
		assertEquals(50.0, Regras.chanceGolpeAdicional(300, 50), 1e-9);
		assertEquals(1.0, Regras.fatorHpCaptura(40, 40), 1e-9);
		assertEquals(2.5, Regras.fatorHpCaptura(0, 40), 1e-9);
		assertEquals(175, Regras.xpRinha(d, "Comum", 10, 10, "PvE_selvagem"));
		assertEquals((long) Math.floor(175 * 2.3), Regras.xpRinha(d, "Mítico", 10, 10, "PvE_selvagem"));
		assertEquals((long) Math.floor(175 * 0.25), Regras.xpRinha(d, "Comum", 10, 100, "PvE_selvagem"));
	}

	/**
	 * Equilíbrio (21/11): no espelho, um golpe forte (Penas de Brasa, 100) tira ~35–42% do HP em QUALQUER nível
	 * (2–3 acertos, sem esponja); o golpe básico grátis (40) fica perto de 15%; e 5 níveis acima bate bem mais forte.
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
			assertTrue(forte >= 0.30 && forte <= 0.45, "nível " + nivel + ": forte = " + forte);
			assertTrue(basico >= 0.10 && basico <= 0.20, "nível " + nivel + ": básico = " + basico);
		}
		// nível 50 = fórmula oficial do banco (fator 1)
		assertEquals(Regras.danoBasico(100, 185, 95), Regras.danoBasico(100, 185, 95, Regras.fatorNivel(d, 50)));
		// 5 níveis acima: dano bem maior que no espelho
		final int hp10 = Regras.atributo(d, p, Atributo.HP, 10);
		final double espelho = Regras.danoBasico(100, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 10),
				Regras.atributo(d, p, Atributo.DEFESA_MAGICA, 10), Regras.fatorNivel(d, 10)) / (double) hp10;
		final double acima = Regras.danoBasico(100, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 15),
				Regras.atributo(d, p, Atributo.DEFESA_MAGICA, 10), Regras.fatorNivel(d, 15)) / (double) hp10;
		assertTrue(acima > espelho * 1.25, espelho + " -> " + acima);
	}

	/** IVs: cada ponto soma 0,5 ao valor da ficha (IV 40 = +20 no nível 50). */
	@Test
	void ivsContam() {
		final Especie p = esp("pirococo");
		assertEquals(185 + 20, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 50, 40, 0));
		assertEquals(185, Regras.atributo(d, p, Atributo.ATAQUE_MAGICO, 50, 0, 0));
		assertTrue(Regras.atributo(d, p, Atributo.HP, 50, 40, 0) > Regras.atributo(d, p, Atributo.HP, 50, 1, 0));
	}

	/** Amortecimento: golpe normal não muda; golpe enorme não derruba de uma vez com HP cheio. */
	@Test
	void amortecimento() {
		assertEquals(60.0, Regras.amortecer(60, 300), 1e-9);
		assertEquals(105 + 0.4 * 195, Regras.amortecer(300, 300), 1e-9);
		assertTrue(Regras.amortecer(1.9 * 300, 300) < 300);
	}

	@Test
	void dano() {
		assertEquals(48, Regras.danoBasico(100, 100, 100));
		assertEquals(1, Regras.danoBasico(1, 1, 1000));
		assertEquals(96, Regras.danoElemental(48, 2.0));
		assertEquals(12, Regras.danoElemental(48, 0.25));
	}
}
