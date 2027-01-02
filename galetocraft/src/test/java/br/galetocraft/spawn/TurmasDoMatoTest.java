package br.galetocraft.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import net.minecraft.util.RandomSource;

/** As turmas do mato: minoria, só para quem já leva três galetos e passou do começo, e nunca de raro. */
class TurmasDoMatoTest {
	private static final DadosGaletocraft D = DadosGaletocraft.get();
	private static final int CHEGADAS = 20_000;

	private static int[] chegadas(String especie, int galetos, int nivel) {
		final RandomSource rnd = RandomSource.create(4);
		final int[] vezes = new int[3];
		for (int i = 0; i < CHEGADAS; i++)
			vezes[TurmasDoMato.companheiros(D.especie(especie), galetos, nivel, rnd)]++;
		return vezes;
	}

	@Test
	void amaioriaAindaChegaSozinha() {
		final int[] caipira = chegadas("taturico", 3, 20), racudo = chegadas("faiscoco", 5, 50);
		assertEquals(0.75, caipira[0] / (double) CHEGADAS, 0.01);
		assertEquals(caipira[1], caipira[2], CHEGADAS * 0.01, "metade das turmas é de três");
		assertEquals(0.80, racudo[0] / (double) CHEGADAS, 0.01);
	}

	@Test
	void quemEstaComecandoNaoEncontraTurma() {
		assertEquals(CHEGADAS, chegadas("taturico", 2, 40)[0], "com dois galetos");
		assertEquals(CHEGADAS, chegadas("taturico", 5, TurmasDoMato.NIVEL - 1)[0], "abaixo do nível");
	}

	@Test
	void raroNaoAndaEmTurma() {
		for (String e : new String[] { "frankoco", "renacoco", "quetzalcoco", "cinerim" })
			assertEquals(CHEGADAS, chegadas(e, 5, 50)[0], e);
	}

	@Test
	void oChefeEOMaisForteEOsOutrosFicamPerto() {
		final RandomSource rnd = RandomSource.create(4);
		for (Especie e : D.especies())
			for (int chefe = NiveisDoMato.faixaDa(e).de(); chefe <= NiveisDoMato.faixaDa(e).ate(); chefe++)
				for (int i = 0; i < 20; i++) {
					final int n = TurmasDoMato.nivel(e, chefe, rnd);
					assertTrue(n <= chefe && n >= chefe - TurmasDoMato.MAIS_FRACOS && n >= NiveisDoMato.faixaDa(e).de(), e.id() + ": chefe no " + chefe + ", ele no " + n);
				}
	}
}
