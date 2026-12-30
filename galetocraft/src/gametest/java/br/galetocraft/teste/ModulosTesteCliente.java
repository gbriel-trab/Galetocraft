package br.galetocraft.teste;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import br.galetocraft.teste.cena.CenaNoJogo;
import br.galetocraft.teste.cena.PalcoDeTeste;
import br.galetocraft.teste.cena.SegundaPessoa;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl;
import net.fabricmc.fabric.impl.client.gametest.threading.ThreadingImpl;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * GALETO_MODULO=SemBichos,Visitas...: abre um mundo plano e roda as cenas pedidas (br.galetocraft.teste.cena), uma depois da outra.
 * GALETO_MUNDO=normal: no lugar do plano, um mundo com biomas e relevo (sempre a mesma semente), para as cenas que pedem isso.
 * GALETO_MUNDO=inteiro: o mesmo, com as construções também, que o mundo de teste não tem.
 */
@SuppressWarnings("UnstableApiUsage")
public class ModulosTesteCliente implements FabricClientGameTest {
	private static final long COMECOU = System.nanoTime();
	/** GALETO_ATE=600: depois destes segundos nenhuma cena nova começa (o script corta a abertura em 15 minutos). */
	private static final long ATE = Long.parseLong(System.getenv().getOrDefault("GALETO_ATE", "100000")) * 1_000_000_000L;

	@Override
	public void runTest(ClientGameTestContext contexto) {
		final String pedido = System.getenv("GALETO_MODULO") == null && System.getenv("GALETO_DEDICADO") != null ? "" : System.getenv("GALETO_MODULO");
		if (pedido == null)
			return;
		TesteLeve.preparar(contexto, 854, 480);
		final List<String> falhas = new ArrayList<>();
		if ("SegundaPessoa".equals(pedido))
			falhas.addAll(SegundaPessoa.rodar(contexto));
		else if (!pedido.isBlank())
			try (TestSingleplayerContext mundo = contexto.worldBuilder().adjustSettings(ModulosTesteCliente::tipoDeMundo).create()) {
				TesteLeve.esperarMundo(contexto, mundo);
				rodar(contexto, mundo.getServer(), pedido, falhas);
			}
		if (System.getenv("GALETO_DEDICADO") != null)
			noDedicado(contexto, System.getenv("GALETO_DEDICADO"), falhas);
		Pinceladas.contar();
		Pinceladas.demais().forEach(t -> falhas.add("[Pinceladas] tela pesada demais: " + t));
		System.out.println("[CENAS] " + (falhas.isEmpty() ? "tudo certo" : falhas.size() + " erros:\n" + String.join("\n", falhas)));
		if (!falhas.isEmpty())
			throw new AssertionError(String.join("\n", falhas));
	}

	private static void tipoDeMundo(WorldCreationUiState criador) {
		final String mundo = System.getenv().getOrDefault("GALETO_MUNDO", "plano");
		if (!mundo.equals("plano"))
			criador.setWorldType(new WorldCreationUiState.WorldTypeEntry(
					criador.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
		criador.setGenerateStructures(mundo.equals("inteiro"));
	}

	/**
	 * GALETO_DEDICADO=Reentrada,Sincronia...: estas cenas rodam num servidor dedicado (depois das de GALETO_MODULO), com o jogador
	 * entrando pela rede. No mundo de um jogador os pacotes passam de mão em mão sem virar bytes; aqui cada um é escrito e lido de
	 * verdade. O servidor só sobe com o contrato do Minecraft aceito (https://aka.ms/MinecraftEULA): pedir esta opção é aceitar, e só
	 * vale para a pasta de teste.
	 */
	private static void noDedicado(ClientGameTestContext contexto, String pedido, List<String> falhas) {
		final Properties p = new Properties();
		p.setProperty("server-port", String.valueOf(26000 + ProcessHandle.current().pid() % 3000));
		p.setProperty("view-distance", "5");
		p.setProperty("simulation-distance", "5");
		p.setProperty("max-players", "5");
		p.setProperty("max-tick-time", "-1");
		p.setProperty("pause-when-empty-seconds", "-1");
		try {
			Files.writeString(Path.of("eula.txt"), "eula=true\n");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		try (TestDedicatedServerContext servidor = subir(contexto, p)) {
			Rede.entrar(contexto, servidor);
			rodar(contexto, servidor, pedido, falhas);
			Rede.sair();
		}
	}

	/** O teste do Fabric só espera 10 segundos pelo servidor; numa máquina ocupada ele demora mais e chega do mesmo jeito. */
	private static TestDedicatedServerContext subir(ClientGameTestContext contexto, Properties p) {
		final AtomicReference<MinecraftServer> subiu = new AtomicReference<>();
		ServerLifecycleEvents.SERVER_STARTING.register(subiu::set);
		try {
			return contexto.worldBuilder().createServer(p);
		} catch (RuntimeException e) {
			if (!(e.getCause() instanceof TimeoutException))
				throw e;
			contexto.waitFor(mc -> subiu.get() != null && ThreadingImpl.isServerRunning && ThreadingImpl.serverCanAcceptTasks, 2400);
			return new TestDedicatedServerContextImpl(contexto, (DedicatedServer) subiu.get());
		}
	}

	private static void rodar(ClientGameTestContext contexto, TestServerContext servidor, String pedido, List<String> falhas) {
		servidor.runCommand("gamerule spawn_mobs false");
		servidor.runCommand("gamerule advance_time false");
		servidor.runCommand("gamerule advance_weather false");
		for (String nome : pedido.split(",")) {
			if (System.nanoTime() - COMECOU > ATE) {
				System.out.println("[CENAS] não deu tempo: " + nome);
				falhas.add(nome + ": não deu tempo de rodar");
				continue;
			}
			try {
				final CenaNoJogo cena = (CenaNoJogo) Class.forName("br.galetocraft.teste.cena." + nome.trim() + "Cena").getDeclaredConstructor().newInstance();
				falhas.addAll(PalcoDeTeste.rodar(contexto, servidor, nome.trim(), cena));
			} catch (ReflectiveOperationException e) {
				falhas.add(nome + ": cena não encontrada (" + e + ")");
			}
		}
	}
}
