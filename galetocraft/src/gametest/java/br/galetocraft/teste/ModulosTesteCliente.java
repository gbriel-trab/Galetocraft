package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.teste.cena.CenaNoJogo;
import br.galetocraft.teste.cena.PalcoDeTeste;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** GALETO_MODULO=SemBichos,Visitas...: abre um mundo plano e roda as cenas pedidas (br.galetocraft.teste.cena), uma depois da outra. */
@SuppressWarnings("UnstableApiUsage")
public class ModulosTesteCliente implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext contexto) {
		final String pedido = System.getenv("GALETO_MODULO");
		if (pedido == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		final String lingua = System.getenv().getOrDefault("GALETO_LINGUA", "pt_br");
		final var recarga = contexto.computeOnClient(mc -> {
			mc.options.languageCode = lingua;
			mc.getLanguageManager().setSelected(lingua);
			return mc.reloadResourcePacks();
		});
		contexto.waitFor(mc -> recarga.isDone() && mc.getOverlay() == null, 2400);
		final List<String> falhas = new ArrayList<>();
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			final var servidor = mundo.getServer();
			servidor.runCommand("gamerule spawn_mobs false");
			servidor.runCommand("gamerule advance_time false");
			servidor.runCommand("gamerule advance_weather false");
			for (String nome : pedido.split(",")) {
				try {
					final CenaNoJogo cena = (CenaNoJogo) Class.forName("br.galetocraft.teste.cena." + nome.trim() + "Cena").getDeclaredConstructor().newInstance();
					falhas.addAll(PalcoDeTeste.rodar(contexto, servidor, nome.trim(), cena));
				} catch (ReflectiveOperationException e) {
					falhas.add(nome + ": cena não encontrada (" + e + ")");
				}
			}
		}
		System.out.println("[CENAS] " + (falhas.isEmpty() ? "tudo certo" : falhas.size() + " erros:\n" + String.join("\n", falhas)));
		if (!falhas.isEmpty())
			throw new AssertionError(String.join("\n", falhas));
	}
}
