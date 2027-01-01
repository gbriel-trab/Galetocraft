package br.galetocraft.client.tela;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.TreeMap;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import org.junit.jupiter.api.Test;

/** As estrelas das fichas: de uma a cinco, bem espalhadas, e a força e o fôlego dos golpes em palavras e tracinhos. */
class SimplesTest {
	@Test
	void estrelasDizemQuemEQuem() {
		final java.util.List<Especie> todas = new java.util.ArrayList<>();
		DadosGaletocraft.get().especies().forEach(todas::add);
		for (Simples.Jeito j : Simples.Jeito.values()) {
			final TreeMap<Integer, Integer> quantos = new TreeMap<>();
			for (Especie e : todas)
				quantos.merge(j.estrelas(e), 1, Integer::sum);
			System.out.println(j + " " + quantos);
			assertEquals(java.util.Set.of(1, 2, 3, 4, 5), quantos.keySet(), j + " usa as cinco: " + quantos);
			assertTrue(quantos.values().stream().allMatch(n -> n <= todas.size() / 2), j + ": nenhuma nota é de quase todos: " + quantos);
		}
	}

	@Test
	void tracinhos() {
		assertEquals(0, Simples.tracos(0));
		assertEquals(2, Simples.tracos(20));
		assertEquals(3, Simples.tracos(25));
		assertEquals(10, Simples.tracos(100));
		assertEquals("", Simples.forca("concentracao", 0));
	}

	@Test
	void golpeDeVariosAcertosValeASomaDeles() {
		final String leve = Simples.forca("G001", 40), muito = Simples.forca("gc051o005", 50);
		assertEquals(150, br.galetocraft.dados.Suportes.get().poderInteiro("gc051o005", 50), "a Ruína Abissal acerta três vezes");
		assertEquals(0, br.galetocraft.dados.Suportes.get().poderInteiro("gc051o005", null));
		assertEquals(Simples.forca("G001", 150), muito);
		assertTrue(!leve.equals(muito), leve + " e " + muito);
	}
}
