package br.galetocraft.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraft.world.phys.Vec3;

/** As contas do canto da manhã: quem entra, de quanto em quanto tempo e a que altura. A ordem no mundo está em FilaDeCantosCena. */
class FilaDeCantosTest {
	private static Vec3 em(double x, double z) {
		return new Vec3(x, 0, z);
	}

	@Test
	void umDeCadaVezEmUnsDezSegundos() {
		for (int n = 1; n <= FilaDeCantos.N.cantores(); n++) {
			int t = 0;
			for (int faltam = n - 1; faltam > 0; faltam--) {
				assertTrue(FilaDeCantos.passo(t, faltam) >= 20, n + " cantores: um por cima do outro");
				t += FilaDeCantos.passo(t, faltam);
			}
			assertTrue(t <= 200, n + " cantores passam de dez segundos: " + t);
		}
		assertTrue(FilaDeCantos.passo(0, 2) > FilaDeCantos.passo(0, 7), "com pouca gente, mais espaço entre os cantos");
		assertTrue(FilaDeCantos.passo(100, 3) < FilaDeCantos.passo(0, 3), "quem entra no meio aperta o passo");
		assertEquals(FilaDeCantos.N.menor(), FilaDeCantos.passo(0, 100));
		assertEquals(FilaDeCantos.N.menor(), FilaDeCantos.passo(400, 1), "já passou da hora: sem demora, mas sem atropelo");
	}

	@Test
	void comMuitaGenteEntramOsMaisEspalhados() {
		// nove amontoados ao norte e um em cada um dos outros três lados
		final List<Vec3> todos = new ArrayList<>();
		for (int i = 0; i < 9; i++)
			todos.add(em(i * 0.5, -50));
		todos.add(em(40, 0));
		todos.add(em(-40, 0));
		todos.add(em(0, 40));
		final List<Integer> entram = FilaDeCantos.espalhados(todos, List.of(), 4);
		assertEquals(4, new HashSet<>(entram).size());
		assertTrue(entram.containsAll(List.of(9, 10, 11)), "um de cada lado: " + entram);
		assertEquals(0, entram.getFirst(), "começa pelo mais longe");
	}

	@Test
	void quemJaEstaCertoOcupaOLugarDele() {
		final List<Vec3> dois = List.of(em(10, 0), em(-10, 0));
		assertEquals(List.of(1), FilaDeCantos.espalhados(dois, List.of(em(11, 0)), 1), "a visita já canta daquele lado");
		assertEquals(List.of(), FilaDeCantos.espalhados(dois, List.of(em(0, 0)), 0));
		assertEquals(List.of(), FilaDeCantos.espalhados(dois, List.of(em(0, 0)), -2), "só as visitas já encheram a fila");
		assertEquals(2, FilaDeCantos.espalhados(dois, List.of(), 8).size(), "com pouca gente entram todos");
		assertEquals(2, FilaDeCantos.espalhados(List.of(em(1, 1), em(1, 1)), List.of(), 8).size(), "dois no mesmo lugar não travam a escolha");
	}

	@Test
	void amigosJuntosSaoUmaRodaSo() {
		final List<List<Integer>> r = FilaDeCantos.juntar(List.of(0, 200, 60, 120, 500), (a, b) -> Math.abs(a - b) < 64);
		assertEquals(3, r.size(), r.toString());
		assertTrue(r.stream().anyMatch(l -> new HashSet<>(l).equals(new HashSet<>(List.of(0, 60, 120)))), "0, 60 e 120 se emendam: " + r);
	}

	@Test
	void maisBaixoAoLonge() {
		double antes = 1;
		for (int d = 0; d <= 64; d += 8) {
			final double a = FilaDeCantos.altura(d);
			assertTrue(a < antes && a >= 0.2, "a " + d + " blocos: " + a);
			antes = a;
		}
		assertEquals(FilaDeCantos.altura(64), FilaDeCantos.altura(90), 1e-9);
	}
}
