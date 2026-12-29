package br.galetocraft.teste;

import com.google.gson.JsonObject;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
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
		br.galetocraft.meta.Cartelas.testeParar(true);
		contexto.getInput().resizeWindow(320, 240);
		contexto.runOnClient(mc -> {
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
			br.galetocraft.client.Opcoes.golpes(br.galetocraft.client.Opcoes.Golpes.CHEIOS); // esta máquina desenha devagar: no automático, as fotos sairiam leves
			mc.options.menuBackgroundBlurriness().set(0);
			mc.options.renderDistance().set(4);
			mc.options.simulationDistance().set(5);
			mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
		});
		// a língua do jogo: GALETO_LINGUA=en_us ou pt_br (sem pedido, português)
		final String lingua = System.getenv().getOrDefault("GALETO_LINGUA", "pt_br");
		final var recarga = contexto.computeOnClient(mc -> {
			mc.options.languageCode = lingua;
			mc.getLanguageManager().setSelected(lingua);
			return mc.reloadResourcePacks();
		});
		contexto.waitFor(mc -> recarga.isDone() && mc.getOverlay() == null, 2400);
	}

	/** Se o golpe que a Rinha mandou para a tela é este, pelo nome em português dos dados (na tela ele está na língua do jogador). */
	static boolean ehGolpe(JsonObject daTela, String nome) {
		return nomeDoGolpe(daTela.get("id").getAsString()).equals(nome);
	}

	/** O nome em português do golpe com esta identificação ("" se não existe). */
	static String nomeDoGolpe(String id) {
		for (Especie e : DadosGaletocraft.get().especies())
			for (Golpe g : DadosGaletocraft.get().golpes(e.numero()))
				if (g.id().equals(id))
					return g.nome();
		return "";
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
