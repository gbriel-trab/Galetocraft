package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;

/** A altura das ruas no morro. */
class NivelTest {
	private static final int COMPRIDO = 21, MAR = 63;

	private static int[] rua(int partida, IntUnaryOperator chao) {
		final int[] r = Nivel.passos(partida, IntStream.range(0, COMPRIDO + Nivel.ADIANTE).map(chao).toArray(), COMPRIDO, MAR);
		assertEquals(partida, r[0], "a rua sai na altura da praça");
		for (int t = 1; t < r.length; t++)
			assertTrue(Math.abs(r[t] - r[t - 1]) <= 1, "um bloco de cada vez: " + Arrays.toString(r));
		return r;
	}

	@Test
	void noPlanoElaNaoSobeNemDesce() {
		assertTrue(Arrays.stream(rua(70, t -> 70)).allMatch(y -> y == 70));
		assertTrue(Arrays.stream(rua(70, t -> 70 + t % 2)).allMatch(y -> y == 70), "um calombo aqui e outro ali não fazem degrau");
	}

	@Test
	void naLadeiraMansaElaAcompanhaOChao() {
		final int[] r = rua(70, t -> 70 + t / 4);
		for (int t = 0; t < COMPRIDO; t++)
			assertTrue(Math.abs(r[t] - (70 + t / 4)) <= 1, Arrays.toString(r));
	}

	@Test
	void noBarrancoElaComecaASubirAntes() {
		final int[] r = rua(70, t -> t < 12 ? 70 : 80);
		assertTrue(r[11] > 72, "ainda embaixo ela já subiu: " + Arrays.toString(r));
		assertEquals(80, r[COMPRIDO - 1], 3, "e no fim está quase em cima: " + Arrays.toString(r));
		for (int t = 1; t < COMPRIDO; t++)
			assertTrue(r[t] >= r[t - 1], "quem sobe não desce à toa: " + Arrays.toString(r));
	}

	@Test
	void elaNuncaDesceParaDentroDoMar() {
		assertTrue(Arrays.stream(rua(66, t -> t < 5 ? 66 : 40)).allMatch(y -> y >= MAR));
		assertEquals(58, rua(58, t -> 58)[COMPRIDO - 1], "a não ser que a vila já esteja mais baixa que ele");
	}

	@Test
	void oPassoEOLugarConcordam() {
		final BlockPos canto = new BlockPos(-37, 70, 812);
		for (Rotation giro : Rotation.values())
			for (int t = 0; t < COMPRIDO; t++)
				for (int x = 0; x < Nivel.LARGURA; x++) {
					final BlockPos p = Nivel.lugar(canto, giro, COMPRIDO, x, t);
					assertEquals(t, Nivel.passo(canto, giro, COMPRIDO, p.getX(), p.getZ()), giro + " " + x + " " + t);
				}
	}

	/** O desenhista das vilas (ferramentas/) faz esta mesma conta em Python: o que se vê lá é o que nasce no jogo. */
	@Test
	void oDesenhistaFazAMesmaConta() throws IOException, InterruptedException {
		final Path ferramentas = Path.of("../ferramentas");
		assumeTrue(Files.exists(ferramentas.resolve("vilas/estrada.py")) && ConferirVilasTest.temPython(), "sem python3 nesta máquina");
		final Process p = new ProcessBuilder("python3", "-m", "vilas.estrada").directory(ferramentas.toFile()).redirectErrorStream(true).start();
		final String saida = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		assertEquals(0, p.waitFor(), saida);
		int quantas = 0;
		for (String linha : saida.lines().toList()) {
			final int[] daqui = numeros(linha.split("=")[0]), dela = numeros(linha.split("=")[1]);
			assertArrayEquals(dela, Nivel.passos(daqui[0], Arrays.copyOfRange(daqui, 2, daqui.length), dela.length, daqui[1]), linha);
			quantas++;
		}
		assertTrue(quantas >= 40, "vieram " + quantas);
	}

	private static int[] numeros(String s) {
		return Arrays.stream(s.trim().split(" ")).mapToInt(Integer::parseInt).toArray();
	}
}
