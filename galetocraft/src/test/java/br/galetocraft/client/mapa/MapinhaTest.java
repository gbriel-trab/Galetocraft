package br.galetocraft.client.mapa;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.client.Opcoes.Canto;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class MapinhaTest {
	private static final int[] ALTURAS = { 240, 254, 270, 288, 320, 360, 432, 480, 540 };
	/** Nenhuma linha do F3 fica na tela com ele fechado. */
	private static final int[] NENHUMA = { 0, 0 };

	/** O placar e as legendas do Minecraft moram na direita da tela: o mapinha com a plaquinha não pode ficar em cima deles. */
	@Test
	void naoEncostaNoPlacarNemNasLegendas() {
		final List<String> encosta = new ArrayList<>();
		for (int altura : ALTURAS)
			for (int lado : new int[] { 64, 80, 96 })
				for (int linhas = -1; linhas <= 15; linhas++)
					for (boolean efeitos : new boolean[] { false, true })
						for (boolean legendas : new boolean[] { false, true })
							for (Canto escolhido : Canto.values()) {
								final Canto c = Mapinha.livre(escolhido, altura, lado, efeitos, NENHUMA, linhas, legendas);
								if (c == Canto.CIMA_ESQUERDA)
									continue;
								final int topo = Mapinha.topo(c, altura, lado, efeitos, NENHUMA), pe = topo + lado + 9;
								// as contas de Gui.displayScoreboardSidebar: 9 pontos por linha, mais o título
								final int peDoPlacar = altura / 2 + linhas * 9 / 3, topoDoPlacar = peDoPlacar - linhas * 9 - 10;
								// e as de SubtitleOverlay: a primeira a 35 pontos do chão, e cada outra 10 acima dela; sete de uma vez já é muito
								if (linhas >= 0 && topo < peDoPlacar && pe > topoDoPlacar || legendas && pe > altura - 35 - 6 * 10 - 5 && topo < altura - 30)
									encosta.add(escolhido + " -> " + c + ", altura " + altura + ", lado " + lado + ", " + linhas + " linhas" + (efeitos ? ", efeitos" : "") + (legendas ? ", legendas" : ""));
							}
		assertTrue(encosta.isEmpty(), encosta.size() + " casos: " + encosta.stream().limit(6).toList());
	}

	/** Sem nada ali, vale o canto que a pessoa escolheu; e o da esquerda vale sempre. */
	@Test
	void ficaNoCantoEscolhido() {
		for (int altura : ALTURAS)
			for (Canto c : Canto.values())
				for (boolean efeitos : new boolean[] { false, true })
					assertEquals(c, Mapinha.livre(c, altura, 80, efeitos, NENHUMA, -1, false));
		assertEquals(Canto.CIMA_ESQUERDA, Mapinha.livre(Canto.CIMA_ESQUERDA, 240, 96, true, NENHUMA, 15, true));
		assertEquals(Canto.BAIXO_DIREITA, Mapinha.livre(Canto.CIMA_DIREITA, 360, 80, true, NENHUMA, 8, false), "com o placar em cima, o outro da direita");
		assertEquals(Canto.CIMA_DIREITA, Mapinha.livre(Canto.BAIXO_DIREITA, 360, 80, false, NENHUMA, -1, true), "com as legendas embaixo, o de cima");
	}

	/** O F3 deixa fixar linhas na tela (quadros por segundo, coordenadas): o mapinha começa embaixo delas, com o galo e tudo, e não sai da tela. */
	@Test
	void ficaEmbaixoDasLinhasDoF3() {
		for (int altura : ALTURAS)
			for (int lado : new int[] { 64, 80, 96 })
				for (int linhas : new int[] { 1, 2, 5, 9 }) {
					final int[] fixas = { linhas * 9 + 1, linhas * 9 + 1 };
					for (Canto c : new Canto[] { Canto.CIMA_ESQUERDA, Canto.CIMA_DIREITA })
						assertTrue(Mapinha.topo(c, altura, lado, false, fixas) - 4 >= fixas[0], c + ", " + linhas + " linhas, altura " + altura);
				}
		assertEquals(10, Mapinha.topo(Canto.CIMA_ESQUERDA, 240, 80, false, NENHUMA));
		assertEquals(240 - 96 - 12, Mapinha.topo(Canto.CIMA_ESQUERDA, 240, 96, false, new int[] { 300, 0 }), "linhas demais: ele encosta, mas não sai da tela");
	}

	/** A divisão de DebugScreenOverlay: as importantes de um lado e do outro, as soltas pela metade, os grupos pela metade, e uma linha em branco depois de cada bloco. */
	@Test
	void contaAsLinhasComoOF3() {
		final LinhasFixas quadros = new LinhasFixas();
		quadros.addPriorityLine("60 fps");
		assertArrayEquals(new int[] { 10, 0 }, quadros.alturas());

		final LinhasFixas tudo = new LinhasFixas();
		for (int i = 0; i < 3; i++)
			tudo.addPriorityLine("importante");
		for (int i = 0; i < 5; i++)
			tudo.addLine("solta");
		tudo.addToGroup(Identifier.withDefaultNamespace("a"), List.of("1", "2", "3", "4", "5"));
		tudo.addToGroup(Identifier.withDefaultNamespace("b"), "1");
		tudo.addToGroup(Identifier.withDefaultNamespace("b"), "2");
		tudo.addToGroup(Identifier.withDefaultNamespace("c"), "1");
		// à esquerda 2, 3 soltas e os grupos de 5 e de 2; à direita 1, 2 soltas e o grupo de 1
		assertArrayEquals(new int[] { (2 + 1 + 3 + 1 + 5 + 1 + 2) * 9 + 1, (1 + 1 + 2 + 1 + 1) * 9 + 1 }, tudo.alturas());
	}
}
