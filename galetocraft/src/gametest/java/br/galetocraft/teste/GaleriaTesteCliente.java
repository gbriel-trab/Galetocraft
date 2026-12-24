package br.galetocraft.teste;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.galetocraft.registro.ModEntidades;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Galeria de todas as espécies no jogo: para cada uma, três exemplares parados (frente, lado e costas) diante da
 * câmera, um print de dia e um à noite (partes que brilham); no fim, todas juntas lado a lado.
 * <p>
 * O enquadramento segue a altura de cada espécie (tabela oficial em ferramentas/dimensoes.py): os comuns têm ~1 bloco
 * e ficam num degrau, para a câmera não olhar de cima; os míticos vão de 1,75 a 3 blocos.
 * <p>
 * GALETO_GALERIA=esporoco,cocorak limita a algumas espécies (padrão: todas). Não roda no modo benchmark.
 */
@SuppressWarnings("UnstableApiUsage")
public class GaleriaTesteCliente implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext contexto) {
		if (System.getenv("GALETO_BENCH") != null || System.getenv("GALETO_JOGABILIDADE") != null || System.getenv("GALETO_SUPORTES") != null
				|| System.getenv("GALETO_VIDA") != null || System.getenv("GALETO_MODULO") != null || System.getenv("GALETO_DEDICADO") != null
				|| System.getenv("GALETO_ANTIGO") != null || System.getenv("GALETO_ENTRADA") != null)
			return;

		final List<String> especies = new ArrayList<>();
		final Map<String, Double> altura = new HashMap<>();
		final String filtro = System.getenv("GALETO_GALERIA");

		ModEntidades.GALOS.forEach(tipo -> {
			especies.add(ModEntidades.id(tipo));
			altura.put(ModEntidades.id(tipo), (double) tipo.getHeight());
		});
		if (filtro != null && !filtro.isBlank())
			especies.removeIf(id -> !List.of(filtro.toLowerCase(Locale.ROOT).split(",")).contains(id));

		TesteLeve.preparar(contexto, 1920, 1080);
		contexto.runOnClient(mc -> mc.options.hideGui = true);   // prints sem a interface

		if (System.getenv("GALETO_PISCADA") != null) {
			piscada(contexto, especies);
			return;
		}
		if (System.getenv("GALETO_FILME") != null) {
			filme(contexto, especies, altura);
			return;
		}

		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			final TestServerContext servidor = mundo.getServer();
			servidor.runCommand("weather clear");

			// a tela "Escolha seu primeiro galeto" abre ao entrar: um print dela confere a pose dos galetos nas telas
			// (o modelo é aberto, em T; quem fecha as asas é o idle, que agora anda com o relógio do mundo)
			contexto.waitTicks(40);
			contexto.takeScreenshot("tela_inicial");

			for (String id : especies) {
				final double h = altura.getOrDefault(id, 2.0);
				// vão entre os exemplares e distância da câmera pelo tamanho; o Cocórak (3 blocos, largo) e a
				// Salambrasa (comprida) têm valores próprios
				final double vao = id.equals("cocorak") ? 5.5 : id.equals("salambrasa") ? 2.5
						: Math.max(1.8, Math.min(5.0, 1.3 * h + 0.6));
				final double camera = id.equals("cocorak") ? -3.5 : id.equals("salambrasa") ? 0.6 : 4 - (0.45 * (2 * vao + 1.4 * h) + 0.8);
				final boolean degrau = h < 1.5;
				final double y = degrau ? -59 : -60;

				// manda os galos da cena anterior para o fundo do mundo (matar deixaria a fumaça de morte no print)
				servidor.runCommand("tp @e[type=!player] 0 -400 0");
				servidor.runCommand("fill -12 -60 1 12 -60 12 air");
				servidor.runCommand("fill -12 -61 1 12 -61 12 grass_block replace dirt");   // a grama coberta pelo degrau vira terra
				if (degrau)
					servidor.runCommand("fill -12 -60 1 12 -60 12 grass_block");
				servidor.runCommand("time set noon");
				servidor.runCommand(String.format(Locale.ROOT, "tp @p 0 -60 %.1f 0 %d", camera, degrau ? 4 : 8));
				servidor.runCommand(String.format(Locale.ROOT, "summon galetocraft:%s 0 %.0f 3.5 {Rotation:[180f,0f],NoAI:1b}", id, y));
				servidor.runCommand(String.format(Locale.ROOT, "summon galetocraft:%s %.1f %.0f 4 {Rotation:[90f,0f],NoAI:1b}", id, -vao, y));
				servidor.runCommand(String.format(Locale.ROOT, "summon galetocraft:%s %.1f %.0f 4 {Rotation:[0f,0f],NoAI:1b}", id, vao, y));

				contexto.waitTicks(30);
				TesteLeve.esperarMundo(contexto, mundo);
				contexto.runOnClient(mc -> mc.setScreen(null));   // a tela "Escolha seu primeiro galeto" abre ao entrar e cobria o print
				contexto.waitTicks(2);
				contexto.takeScreenshot("galeria_" + id + "_dia");

				// o golpe em 3 quadros (preparo, corte e volta), os clipes próprios da espécie no impacto, o sono e o desmaio
				tocar(servidor, br.galetocraft.entidade.GaloEntity.ACAO_ATAQUE);
				for (int k = 0; k < 3; k++) {
					contexto.waitTicks(k == 0 ? 6 : 4);
					contexto.takeScreenshot(String.format(Locale.ROOT, "galeria_%s_ataque_%d", id, k));
				}
				contexto.waitTicks(14);
				for (Map.Entry<String, Integer> c : ESPECIAIS.entrySet()) {
					if (!br.galetocraft.dados.Animacoes.de(id).tem(c.getKey()))
						continue;
					tocar(servidor, c.getKey());
					contexto.waitTicks(c.getValue());
					contexto.takeScreenshot("galeria_" + id + "_" + c.getKey());
					contexto.waitTicks(Math.max(1, br.galetocraft.dados.Animacoes.de(id).ticks(c.getKey()) - c.getValue() + 4));
				}
				paraTodos(servidor, g -> g.setDormindo(true));
				contexto.waitTicks(20);
				contexto.takeScreenshot("galeria_" + id + "_dormindo");
				paraTodos(servidor, g -> g.setDormindo(false));
				contexto.waitTicks(10);
				paraTodos(servidor, g -> g.desmaiar(true));
				contexto.waitTicks(38);
				contexto.takeScreenshot("galeria_" + id + "_desmaio");
				paraTodos(servidor, g -> g.desmaiar(false));

				servidor.runCommand("time set midnight");
				contexto.waitTicks(10);
				contexto.runOnClient(mc -> mc.setScreen(null));
				contexto.waitTicks(2);
				contexto.takeScreenshot("galeria_" + id + "_noite");
			}

			// todas juntas, em fila, viradas um pouco para a câmera; cada uma ocupa um espaço proporcional à altura
			servidor.runCommand("tp @e[type=!player] 0 -400 0");
			servidor.runCommand("fill -12 -60 1 12 -60 12 air");
			servidor.runCommand("fill -12 -61 1 12 -61 12 grass_block replace dirt");   // a grama coberta pelo degrau vira terra
			servidor.runCommand("time set noon");
			final List<String> todas = List.copyOf(especies);
			final double[] larg = todas.stream().mapToDouble(id -> 0.75 * altura.getOrDefault(id, 2.0) + 0.5).toArray();
			double x = -Arrays.stream(larg).sum() / 2;

			for (int i = 0; i < todas.size(); i++) {
				x += larg[i] / 2;
				servidor.runCommand(String.format(Locale.ROOT, "summon galetocraft:%s %.2f -60 8 {Rotation:[200f,0f],NoAI:1b}", todas.get(i), x));
				x += larg[i] / 2;
			}

			servidor.runCommand("tp @p 0 -58.5 -5 0 6");
			contexto.waitTicks(30);
			TesteLeve.esperarMundo(contexto, mundo);
			contexto.runOnClient(mc -> mc.setScreen(null));
			contexto.waitTicks(2);
			contexto.takeScreenshot("galeria_todos");
		}
	}

	/** Clipes próprios de algumas espécies → tick bom para a foto. */
	private static final Map<String, Integer> ESPECIAIS = new java.util.TreeMap<>(Map.of("protecao", 24, "cura", 40, "costura_tectonica", 30,
			"veredito_da_porta_fechada", 44, "canto", 45, "tempestade", 34, "bastao", 22, "apresentacao", 34));

	private static void paraTodos(TestServerContext servidor, java.util.function.Consumer<br.galetocraft.entidade.GaloEntity> acao) {
		servidor.runOnServer(sv -> sv.overworld().getEntitiesOfClass(br.galetocraft.entidade.GaloEntity.class,
				new net.minecraft.world.phys.AABB(-20, -70, -5, 20, -50, 20)).forEach(acao));
	}

	private static void tocar(TestServerContext servidor, String clipe) {
		paraTodos(servidor, g -> g.tocar(clipe));
	}

	/**
	 * GALETO_FILME=1: um galeto de cada espécie, meio de lado, com um print a cada 2 ticks (10 quadros por segundo): respira,
	 * ataca e toca os clipes próprios. Os prints "filme_id_000" viram vídeo com o ffmpeg.
	 */
	private static void filme(ClientGameTestContext contexto, List<String> especies, Map<String, Double> altura) {
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			final TestServerContext servidor = mundo.getServer();
			servidor.runCommand("weather clear");
			servidor.runCommand("time set noon");
			servidor.runCommand("gamerule spawn_mobs false");
			servidor.runCommand("kill @e[type=!player]");
			for (String id : especies) {
				final double h = altura.getOrDefault(id, 2.0);
				// de perto; quem tem cauda ou asas compridas precisa de mais espaço
				final double dist = 1.15 * h + switch (id) {
					case "quetzalcoco" -> 2.6;
					case "cocorak", "libeloco", "wukoco" -> 1.6;
					default -> 1.0;
				};
				servidor.runCommand("tp @e[type=!player] 0 -400 0");
				servidor.runCommand(String.format(Locale.ROOT, "tp @p 0 -60 %.2f 0 %.1f", 4 - dist, Math.toDegrees(Math.atan2(1.62 - 0.5 * h, dist))));
				servidor.runCommand(String.format(Locale.ROOT, "summon galetocraft:%s 0 -60 4 {Rotation:[145f,0f],NoAI:1b}", id));
				contexto.waitTicks(20);
				TesteLeve.esperarMundo(contexto, mundo);
				contexto.runOnClient(mc -> mc.setScreen(null));
				contexto.waitTicks(4);
				int n = quadros(contexto, id, 0, 8);
				tocar(servidor, br.galetocraft.entidade.GaloEntity.ACAO_ATAQUE);
				n = quadros(contexto, id, n, 12);
				for (String c : ESPECIAIS.keySet())
					if (!c.equals("apresentacao") && br.galetocraft.dados.Animacoes.de(id).tem(c)) {
						tocar(servidor, c);
						n = quadros(contexto, id, n, br.galetocraft.dados.Animacoes.de(id).ticks(c) / 2 + 2);
					}
			}
		}
	}

	private static int quadros(ClientGameTestContext contexto, String id, int n, int quantos) {
		for (int k = 0; k < quantos; k++) {
			contexto.waitTicks(2);
			contexto.takeScreenshot(String.format(Locale.ROOT, "filme_%s_%03d", id, n + k));
		}
		return n + quantos;
	}

	/**
	 * GALETO_PISCADA=1: close do rosto de cada espécie, de frente e com a câmera na altura dos olhos, com um print a
	 * cada 2 ticks durante um ciclo inteiro do idle (4 s = 80 ticks). A piscada dura 0,2 s (4 ticks), então pelo
	 * menos um print pega o olho fechado. Fecha qualquer tela aberta (ex.: a escolha do primeiro galeto) antes.
	 * Altura dos olhos e distância vêm do .geo.json de cada uma (olho em y ≈ 47 u no Cocórrego, 38 no Pirococó,
	 * 32 na Esporocó; a frente da cabeça 0,7 / 0,35 / 0,45 bloco à frente do centro).
	 */
	private static void piscada(ClientGameTestContext contexto, List<String> especies) {
		// id -> {degrau sob a câmera (blocos), z da câmera, inclinação (graus, negativo = olha para cima)}
		final Map<String, double[]> cena = Map.of(
				"cocorrego", new double[] {1, 1.0, -9},
				"pirococo", new double[] {1, 1.35, 7},
				"esporoco", new double[] {0, 1.25, -11});
		try (TestSingleplayerContext mundo = contexto.worldBuilder().create()) {
			TesteLeve.esperarMundo(contexto, mundo);
			final TestServerContext servidor = mundo.getServer();
			servidor.runCommand("weather clear");
			servidor.runCommand("time set noon");
			for (String id : especies) {
				final double[] c = cena.get(id);
				if (c == null)
					continue;
				servidor.runCommand("tp @e[type=!player] 0 -400 0");
				servidor.runCommand("fill -2 -60 -1 2 -59 2 air");
				if (c[0] > 0)
					servidor.runCommand("fill -1 -60 0 1 -60 1 stone");
				servidor.runCommand(String.format(Locale.ROOT, "tp @p 0 %.1f %.2f 0 %.0f", -60 + c[0], c[1], c[2]));
				servidor.runCommand(String.format(Locale.ROOT, "summon galetocraft:%s 0 -60 3.5 {Rotation:[180f,0f],NoAI:1b}", id));
				contexto.runOnClient(mc -> mc.setScreen(null));
				contexto.waitTicks(20);
				TesteLeve.esperarMundo(contexto, mundo);
				for (int k = 0; k < 42; k++) {
					contexto.runOnClient(mc -> mc.setScreen(null));
					contexto.takeScreenshot(String.format(Locale.ROOT, "piscada_%s_%02d", id, k));
					contexto.waitTicks(2);
				}
			}
		}
	}
}
