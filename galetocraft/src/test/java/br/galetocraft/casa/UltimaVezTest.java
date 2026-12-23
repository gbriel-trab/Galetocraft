package br.galetocraft.casa;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

/** Quantos dias o dono passou longe do poleiro, e quantos moradores vêm recebê-lo. */
class UltimaVezTest {
	private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
	private static final long DIA = 24000;

	private static long as(String quando) {
		return LocalDateTime.parse(quando).atZone(FUSO).toInstant().toEpochMilli();
	}

	/** Esteve em casa no dia 5, às 6000, com o mundo vivido há 100 mil ticks, em 10 de março às 20h. */
	private static final UltimaVez ERA = new UltimaVez(5 * DIA + 6000, 100_000, as("2026-03-10T20:00"), 0);

	private static int noJogo(long hora, long passaram) {
		return ERA.diasLonge(hora, ERA.vividos() + passaram, ERA.deVerdade() + 60_000, FUSO);
	}

	private static int deVerdade(String quando) {
		return ERA.diasLonge(ERA.hora() + 20, ERA.vividos() + 20, as(quando), FUSO);
	}

	@Test
	void diasDoJogo() {
		assertEquals(0, noJogo(5 * DIA + 11000, 5000), "voltou no mesmo dia");
		assertEquals(1, noJogo(6 * DIA + 10, 9000), "dormiu fora e voltou de manhã");
		assertEquals(3, noJogo(8 * DIA + 1000, 40_000), "três noites dormidas fora contam, mesmo com menos ticks vividos");
		assertEquals(7, noJogo(12 * DIA + 6000, 7 * DIA), "uma semana");
	}

	@Test
	void umaBeiradaDeNoiteNaoEUmDia() {
		final UltimaVez tarde = new UltimaVez(5 * DIA + 23000, 100_000, 0, 0);
		assertEquals(0, tarde.diasLonge(6 * DIA + 1000, 102_000, 0, FUSO), "saiu antes de clarear e voltou logo depois");
		assertEquals(1, tarde.diasLonge(6 * DIA + 5000, 106_000, 0, FUSO), "seis horas do jogo depois, já conta");
	}

	@Test
	void quemDormeEmCasaNaoFoiALugarNenhum() {
		final UltimaVez noite = new UltimaVez(5 * DIA + 12600, 100_000, 0, 0);
		assertEquals(0, noite.diasLonge(6 * DIA, 100_010, 0, FUSO), "a cama pulou a noite ao lado do poleiro");
	}

	@Test
	void relogioDoMundoQueVoltaOuPara() {
		assertEquals(0, noJogo(1000, 5000), "/time set para trás não dá festa");
		assertEquals(2, noJogo(1000, 2 * DIA + 10), "mas os ticks vividos contam assim mesmo");
		assertEquals(3, noJogo(ERA.hora(), 3 * DIA), "com o relógio parado também");
	}

	@Test
	void diasDeVerdade() {
		assertEquals(0, deVerdade("2026-03-10T23:59"), "mesma noite");
		assertEquals(0, deVerdade("2026-03-11T01:30"), "jogou na virada da meia-noite: não passou um dia fora");
		assertEquals(1, deVerdade("2026-03-11T02:00"), "seis horas depois e a data virou");
		assertEquals(1, deVerdade("2026-03-11T19:00"));
		assertEquals(3, deVerdade("2026-03-13T08:00"));
		assertEquals(7, deVerdade("2026-03-17T08:00"), "uma semana sem abrir o jogo");
		assertEquals(0, deVerdade("2025-01-01T00:00"), "relógio do computador para trás");
		assertEquals(0, ERA.diasLonge(ERA.hora(), ERA.vividos(), Long.MIN_VALUE / 2, FUSO), "nem com o relógio quebrado");
	}

	@Test
	void contaOMaiorDosDois() {
		assertEquals(4, ERA.diasLonge(7 * DIA + 6000, 100_000 + 2 * DIA, as("2026-03-14T20:00"), FUSO));
		assertEquals(6, ERA.diasLonge(11 * DIA + 6000, 100_000 + 6 * DIA, as("2026-03-11T20:00"), FUSO));
	}

	@Test
	void aFestaDevidaEsperaECresce() {
		final UltimaVez passou = ERA.agora(8 * DIA + 6000, 100_000 + 3 * DIA, ERA.deVerdade(), FUSO);
		assertEquals(3, passou.devidos());
		assertEquals(3, passou.agora(8 * DIA + 6010, passou.vividos() + 10, ERA.deVerdade(), FUSO).devidos(), "ainda não chegou perto: continua devida");
		assertEquals(3, passou.agora(9 * DIA + 6000, passou.vividos() + DIA, ERA.deVerdade(), FUSO).devidos(), "um passeio curto não a diminui");
		assertEquals(7, passou.agora(15 * DIA + 6000, passou.vividos() + 7 * DIA, ERA.deVerdade(), FUSO).devidos());
		assertEquals(0, passou.comDevidos(0).agora(8 * DIA + 6010, passou.vividos() + 10, ERA.deVerdade(), FUSO).devidos(), "feita a festa, só na próxima volta");
	}

	@Test
	void quantosVem() {
		assertEquals(0, Saudade.quantos(0));
		assertEquals(1, Saudade.quantos(1));
		assertEquals(1, Saudade.quantos(2));
		assertEquals(3, Saudade.quantos(3));
		assertEquals(3, Saudade.quantos(6));
		assertEquals(Integer.MAX_VALUE, Saudade.quantos(7));
		assertEquals(Integer.MAX_VALUE, Saudade.quantos(400));
	}
}
