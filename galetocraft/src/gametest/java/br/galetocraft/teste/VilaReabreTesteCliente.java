package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.teste.cena.PalcoDeTeste;
import br.galetocraft.teste.cena.Reabre;
import br.galetocraft.teste.cena.VilaCena;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

/**
 * GALETO_REABRE=2: ergue uma vila, sai do mundo dentro dela e entra de novo tantas vezes. Tem de ser a mesma gente, cada um no seu lugar.
 * GALETO_REABRE=Revoada,Outra: o mesmo com cada cena que é {@link Reabre}, uma vez cada uma, cada qual num mundo novo.
 */
@SuppressWarnings("UnstableApiUsage")
public class VilaReabreTesteCliente implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext contexto) {
		final String vezes = System.getenv("GALETO_REABRE");
		if (vezes == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		final List<String> falhas = new ArrayList<>();
		if (vezes.matches("[A-Z].*"))
			for (String nome : vezes.split(","))
				falhas.addAll(cena(contexto, nome));
		else
			falhas.addAll(vila(contexto, vezes.matches("\\d+") ? Integer.parseInt(vezes) : 2));
		System.out.println("[REABRE] " + (falhas.isEmpty() ? "tudo certo" : falhas.size() + " erros"));
		if (!falhas.isEmpty())
			throw new AssertionError(String.join("\n", falhas));
	}

	private static List<String> cena(ClientGameTestContext contexto, String nome) {
		final Reabre cena;
		try {
			cena = (Reabre) Class.forName("br.galetocraft.teste.cena." + nome + "Cena").getDeclaredConstructor().newInstance();
		} catch (ReflectiveOperationException | ClassCastException e) {
			return List.of(nome + " não é uma cena que reabre: " + e);
		}
		final List<String> falhas = new ArrayList<>();
		final TestWorldSave salvo;
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			falhas.addAll(PalcoDeTeste.rodar(contexto, mundo.getServer(), nome, cena::antesDeFechar));
			salvo = mundo.getWorldSave();
		}
		try (TestSingleplayerContext mundo = salvo.open()) {
			TesteLeve.esperarMundo(contexto, mundo);
			falhas.addAll(PalcoDeTeste.comoAbriu(contexto, mundo.getServer(), nome, cena::depoisDeAbrir));
		}
		return falhas;
	}

	private static List<String> vila(ClientGameTestContext contexto, int vezes) {
		final List<String> falhas = new ArrayList<>();
		final TestWorldSave salvo;
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			falhas.addAll(PalcoDeTeste.rodar(contexto, mundo.getServer(), "Reabre", VilaCena::antesDeFechar));
			salvo = mundo.getWorldSave();
		}
		for (int vez = vezes; vez > 0; vez--)
			try (TestSingleplayerContext mundo = salvo.open()) {
				TesteLeve.esperarMundo(contexto, mundo);
				falhas.addAll(PalcoDeTeste.comoAbriu(contexto, mundo.getServer(), "Reabre", VilaCena::depoisDeAbrir));
			}
		return falhas;
	}
}
