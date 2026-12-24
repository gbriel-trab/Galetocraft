package br.galetocraft.teste;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Cena de teste do Pirococó: mundo plano, três Pirococós parados (frente, lado e costas)
 * diante da câmera, um print de dia e um à noite (para ver as partes que brilham).
 */
@SuppressWarnings("UnstableApiUsage")
public class PirococoTesteCliente implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_BENCH") != null || System.getenv("GALETO_JOGABILIDADE") != null || System.getenv("GALETO_SUPORTES") != null
				|| System.getenv("GALETO_VIDA") != null || System.getenv("GALETO_GALERIA") != null
				|| System.getenv("GALETO_MODULO") != null || System.getenv("GALETO_DEDICADO") != null
				|| System.getenv("GALETO_ANTIGO") != null || System.getenv("GALETO_ENTRADA") != null)
			return;   // no modo benchmark só roda o PirococoBenchmark
		TesteLeve.preparar(contexto, 854, 480);

		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);

			var servidor = mundo.getServer();
			servidor.runCommand("time set noon");
			servidor.runCommand("weather clear");
			// câmera olhando para +Z, um pouco de cima
			servidor.runCommand("tp @p 0 -60 -3 0 8");
			// frente (olhando para a câmera), lado e costas; NoAI para ficarem parados
			servidor.runCommand("summon galetocraft:pirococo 0 -60 3 {Rotation:[180f,0f],NoAI:1b}");
			servidor.runCommand("summon galetocraft:pirococo -3.5 -60 3.5 {Rotation:[90f,0f],NoAI:1b}");
			servidor.runCommand("summon galetocraft:pirococo 3.5 -60 3.5 {Rotation:[0f,0f],NoAI:1b}");

			contexto.waitTicks(40);
			TesteLeve.esperarMundo(contexto, mundo);
			contexto.takeScreenshot("pirococo_dia");

			contexto.waitTicks(15);
			contexto.takeScreenshot("pirococo_dia_animacao");

			servidor.runCommand("time set midnight");
			contexto.waitTicks(20);
			contexto.takeScreenshot("pirococo_noite");
		}
	}
}
