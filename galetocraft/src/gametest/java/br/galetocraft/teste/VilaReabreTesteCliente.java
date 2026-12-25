package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.teste.cena.PalcoDeTeste;
import br.galetocraft.teste.cena.VilaCena;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

/** GALETO_REABRE=2: ergue uma vila, sai do mundo dentro dela e entra de novo tantas vezes. Tem de ser a mesma gente, cada um no seu lugar. */
@SuppressWarnings("UnstableApiUsage")
public class VilaReabreTesteCliente implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_REABRE") == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		final List<String> falhas = new ArrayList<>();
		final TestWorldSave salvo;
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			falhas.addAll(PalcoDeTeste.rodar(contexto, mundo.getServer(), "Reabre", VilaCena::antesDeFechar));
			salvo = mundo.getWorldSave();
		}
		final String vezes = System.getenv("GALETO_REABRE");
		for (int vez = vezes.matches("\\d+") ? Integer.parseInt(vezes) : 2; vez > 0; vez--)
			try (TestSingleplayerContext mundo = salvo.open()) {
				TesteLeve.esperarMundo(contexto, mundo);
				falhas.addAll(PalcoDeTeste.comoAbriu(contexto, mundo.getServer(), "Reabre", VilaCena::depoisDeAbrir));
			}
		System.out.println("[REABRE] " + (falhas.isEmpty() ? "tudo certo" : falhas.size() + " erros"));
		if (!falhas.isEmpty())
			throw new AssertionError(String.join("\n", falhas));
	}
}
