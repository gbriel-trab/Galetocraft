package br.galetocraft.teste;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestClientWorldContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.sounds.SoundSource;

/**
 * Opções que deixam os testes no jogo rodarem em máquina sem placa de vídeo: sem som, sem nuvens, mundo pequeno e sem o
 * desfoque dos menus. O mundo carrega com a janela bem pequena: quando cada quadro passa de 50 ms, o servidor se acha
 * atrasado e deixa de carregar pedaços do mundo, e a espera estourava o limite. Depois a janela vai para o tamanho das fotos.
 */
final class TesteLeve {
	private static int largura, altura;

	private TesteLeve() {}

	/** GALETO_TELA=1280x720 troca o tamanho da janela (e das fotos). */
	static void preparar(ClientGameTestContext contexto, int larguraFotos, int alturaFotos) {
		final String[] t = System.getenv().getOrDefault("GALETO_TELA", larguraFotos + "x" + alturaFotos).split("x");
		largura = Integer.parseInt(t[0].trim());
		altura = Integer.parseInt(t[1].trim());
		contexto.getInput().resizeWindow(320, 240);
		contexto.runOnClient(mc -> {
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
			mc.options.menuBackgroundBlurriness().set(0);
			mc.options.renderDistance().set(4);
			mc.options.simulationDistance().set(5);
			mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
		});
	}

	/** Espera o mundo aparecer e põe a janela no tamanho das fotos. Segue mesmo se a fila de desenho não zerar. */
	static void esperarMundo(ClientGameTestContext contexto, TestSingleplayerContext mundo) {
		esperarMundo(contexto, mundo.getClientWorld());
	}

	static void esperarMundo(ClientGameTestContext contexto, TestClientWorldContext mundo) {
		try {
			mundo.waitForChunksRender(300);
		} catch (AssertionError e) {
			System.out.println("[TESTE] mundo ainda desenhando: " + contexto.computeOnClient(mc -> mc.level.getChunkSource().gatherStats() + " | "
					+ mc.levelRenderer.getSectionStatistics()));
		}
		if (contexto.computeOnClient(mc -> mc.getWindow().getScreenWidth()) != largura)
			contexto.getInput().resizeWindow(largura, altura);
	}
}
