package br.galetocraft.client.mapa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.client.Opcoes.Canto;
import org.junit.jupiter.api.Test;

class MapinhaTest {
	private static final int[] ALTURAS = { 240, 254, 270, 288, 320, 360, 432, 480, 540 };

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
								final Canto c = Mapinha.livre(escolhido, altura, lado, efeitos, linhas, legendas);
								if (c == Canto.CIMA_ESQUERDA)
									continue;
								final int topo = Mapinha.topo(c, altura, lado, efeitos), pe = topo + lado + 9;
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
					assertEquals(c, Mapinha.livre(c, altura, 80, efeitos, -1, false));
		assertEquals(Canto.CIMA_ESQUERDA, Mapinha.livre(Canto.CIMA_ESQUERDA, 240, 96, true, 15, true));
		assertEquals(Canto.BAIXO_DIREITA, Mapinha.livre(Canto.CIMA_DIREITA, 360, 80, true, 8, false), "com o placar em cima, o outro da direita");
		assertEquals(Canto.CIMA_DIREITA, Mapinha.livre(Canto.BAIXO_DIREITA, 360, 80, false, -1, true), "com as legendas embaixo, o de cima");
	}
}
