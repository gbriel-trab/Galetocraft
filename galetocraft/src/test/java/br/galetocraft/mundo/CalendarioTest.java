package br.galetocraft.mundo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.galetocraft.mundo.Calendario.Evento;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

/** O calendário dos eventos: um de cada vez, cada um a cada cinco dias, e sempre com dias livres no meio. */
class CalendarioTest {
	private static final long[] MUNDOS = { 0, 1, -1, 42, 9_876_543_210L, Long.MIN_VALUE, Long.MAX_VALUE, -7_777_777_777L };

	@Test
	void cadaEventoVoltaDeCincoEmCincoDias() {
		for (long mundo : MUNDOS)
			for (Evento e : Evento.values()) {
				final List<Long> dias = LongStream.range(Calendario.COMECA, 200).filter(d -> Calendario.de(d, mundo) == e).boxed().toList();
				assertTrue(dias.size() >= 38, e + " em " + mundo + ": " + dias.size());
				for (int i = 1; i < dias.size(); i++)
					assertEquals(Calendario.CICLO, dias.get(i) - dias.get(i - 1), e + " em " + mundo);
			}
	}

	@Test
	void nosPrimeirosDiasNaoHaEventoETodoCicloTemDoisDiasLivres() {
		for (long mundo : MUNDOS) {
			for (long d = 1; d < Calendario.COMECA; d++) {
				assertNull(Calendario.de(d, mundo));
				assertTrue(Calendario.livre(d, mundo));
			}
			for (long d = Calendario.COMECA; d < 100; d++) {
				final long daqui = d;
				assertEquals(2, IntStream.range(0, Calendario.CICLO).filter(i -> Calendario.livre(daqui + i, mundo)).count(), "a partir do dia " + d);
				assertFalse(Calendario.livre(d, mundo) && Calendario.de(d, mundo) != null, "dia livre com evento: " + d);
			}
		}
	}

	/** O dia do evento muda de um mundo para o outro: quem começa um mundo novo não sabe de cor. */
	@Test
	void cadaMundoTemOsSeusDias() {
		final HashSet<Long> quando = new HashSet<>();
		for (long mundo = 0; mundo < 5; mundo++) {
			final long m = mundo << 7;
			quando.add(LongStream.range(Calendario.COMECA, 20).filter(d -> Calendario.de(d, m) == Evento.REVOADA).findFirst().orElseThrow());
		}
		assertEquals(5, quando.size());
	}

	@Test
	void aVezEhAMesmaODiaInteiroEAndaDeUmEmUm() {
		for (long mundo : MUNDOS) {
			final List<Long> vezes = LongStream.range(Calendario.COMECA, 120).filter(d -> Calendario.de(d, mundo) == Evento.REVOADA).map(d -> Calendario.vez(d, mundo)).boxed().toList();
			for (int i = 1; i < vezes.size(); i++)
				assertEquals(1, vezes.get(i) - vezes.get(i - 1));
		}
	}

	@Test
	void oRodizioPassaPorTodosAntesDeRepetirENuncaRepeteEmSeguida() {
		for (long mundo : MUNDOS)
			for (int n : new int[] { 2, 3, 8, 11 }) {
				final List<Integer> l = new ArrayList<>();
				for (long vez = 0; vez < 40L * n; vez++)
					l.add(Calendario.rodizio(vez, mundo, "revoada", n));
				for (int i = 1; i < l.size(); i++)
					assertNotEquals(l.get(i - 1), l.get(i), n + " em " + mundo + ", na vez " + i);
				for (int volta = 0; volta < 40; volta++)
					assertEquals(n, new HashSet<>(l.subList(volta * n, volta * n + n)).size(), n + " em " + mundo + ", na volta " + volta);
			}
		assertEquals(0, Calendario.rodizio(77, 5, "so_um", 1));
	}

	/** Dois rodízios do mesmo mundo não andam juntos. */
	@Test
	void cadaRodizioTemASuaOrdem() {
		final List<Integer> a = IntStream.range(0, 66).map(v -> Calendario.rodizio(v, 42, "revoada", 11)).boxed().toList(), b = IntStream.range(0, 66).map(v -> Calendario.rodizio(v, 42, "trio", 11)).boxed().toList();
		assertNotEquals(a, b);
	}

	@Test
	void aLuaCheiaSoValeDeNoite() {
		for (long hora : new long[] { 0, 6000, 12_000, 12_522, 23_478, 23_999 })
			assertFalse(LuaCheia.noite(hora), "hora " + hora);
		for (long hora : new long[] { 12_523, 18_000, 23_477 })
			assertTrue(LuaCheia.noite(hora), "hora " + hora);
	}
}
