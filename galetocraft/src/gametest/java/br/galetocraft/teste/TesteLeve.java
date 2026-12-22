package br.galetocraft.teste;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.sounds.SoundSource;

/**
 * Opções que deixam os testes no jogo rodarem em máquina sem placa de vídeo: sem som, mundo pequeno e sem o desfoque dos
 * menus (sozinho ele levava mais tempo que carregar o mundo, e a criação dele estourava o limite de espera).
 */
final class TesteLeve {
	private TesteLeve() {}

	/** GALETO_TELA=1280x720 troca o tamanho da janela (e das fotos). */
	static void preparar(ClientGameTestContext contexto, int largura, int altura) {
		final String[] t = System.getenv().getOrDefault("GALETO_TELA", largura + "x" + altura).split("x");
		contexto.getInput().resizeWindow(Integer.parseInt(t[0].trim()), Integer.parseInt(t[1].trim()));
		contexto.runOnClient(mc -> {
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
			mc.options.menuBackgroundBlurriness().set(0);
			mc.options.renderDistance().set(4);
			mc.options.simulationDistance().set(5);
			mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
		});
	}

	/** Espera o mundo aparecer, mas segue depois de 5 segundos de jogo: sem placa de vídeo a fila de desenho pode não zerar. */
	static void esperarMundo(ClientGameTestContext contexto, TestSingleplayerContext mundo) {
		try {
			mundo.getClientWorld().waitForChunksRender(100);
		} catch (AssertionError e) {
			System.out.println("[TESTE] mundo ainda desenhando: " + contexto.computeOnClient(mc -> mc.level.getChunkSource().gatherStats() + " | "
					+ mc.levelRenderer.getSectionStatistics()));
		}
	}
}
