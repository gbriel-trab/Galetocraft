package br.galetocraft.casa;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import br.galetocraft.desafio.Escada;
import org.junit.jupiter.api.Test;

/**
 * Gravar num bloco com memória na beira de um pedaço de mundo olha o bloco vizinho e, se o pedaço dele ainda está nascendo, espera: nessa
 * espera outros pedaços ficam prontos, e com eles chegam outros poleiros. Foi assim que um servidor com vinte jogadores chegando a vinte
 * vilas caiu (ConcurrentModificationException em Moradores.tick).
 */
class MoradoresTest {
	@Test
	void umPoleiroPodeChegarNoMeioDaVolta() throws ReflectiveOperationException {
		chegaMaisUmNoMeio(Moradores.class, "POLEIROS");
	}

	@Test
	void umaEscadaTambem() throws ReflectiveOperationException {
		chegaMaisUmNoMeio(Escada.class, "NO_MUNDO");
	}

	@SuppressWarnings("unchecked")
	private static void chegaMaisUmNoMeio(Class<?> dono, String campo) throws ReflectiveOperationException {
		final var f = dono.getDeclaredField(campo);
		f.setAccessible(true);
		final Set<Object> carregados = (Set<Object>) f.get(null);
		carregados.add("um");
		carregados.add("dois");
		int voltas = 0;
		for (Object x : carregados) {
			carregados.add("chegou com " + x);
			voltas++;
		}
		final int todos = carregados.size();
		carregados.clear();
		assertEquals(2, voltas, "a volta passa só por quem estava lá no começo");
		assertEquals(4, todos, "e quem chegou no meio fica para a próxima");
	}
}
