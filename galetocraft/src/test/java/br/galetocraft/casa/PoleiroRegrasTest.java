package br.galetocraft.casa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.casa.PoleiroRegras.Hora;
import br.galetocraft.mestre.Plumas;
import org.junit.jupiter.api.Test;

class PoleiroRegrasTest {
	private static List<UUID> galetos(int quantos) {
		return IntStream.range(0, quantos).mapToObj(i -> new UUID(i * 7919L, i)).toList();
	}

	@Test
	void tresVagasMaisUmaPorMestreAteDez() {
		assertEquals(3, PoleiroRegras.vagas(0));
		assertEquals(4, PoleiroRegras.vagas(1));
		assertEquals(10, PoleiroRegras.vagas(Plumas.MESTRES.size()));
		assertEquals(10, PoleiroRegras.vagas(50));
	}

	@Test
	void oVencedorMudaDeUmDiaParaOOutroETodosTemAVez() {
		for (int n = 2; n <= 6; n++) {
			final List<UUID> todos = galetos(n);
			final Set<UUID> venceram = new HashSet<>();
			for (long dia = 0; dia < n; dia++) {
				final List<UUID> hoje = PoleiroRegras.naVara(todos, dia, 3);
				assertEquals(Math.min(3, n), hoje.size());
				assertEquals(hoje.size(), new HashSet<>(hoje).size(), "ninguém em duas varas");
				assertNotEquals(hoje.get(0), PoleiroRegras.naVara(todos, dia + 1, 3).get(0), n + " galetos, dia " + dia);
				assertEquals(hoje, PoleiroRegras.naVara(todos.reversed(), dia, 3), "a ordem do Plantel não muda o resultado");
				venceram.add(hoje.get(0));
			}
			assertEquals(new HashSet<>(todos), venceram);
		}
	}

	@Test
	void sozinhoFicaComOTopoESemVaraNinguemSobe() {
		assertEquals(galetos(1), PoleiroRegras.naVara(galetos(1), 5, 3));
		assertEquals(List.of(), PoleiroRegras.naVara(galetos(4), 5, 0));
		assertEquals(List.of(), PoleiroRegras.naVara(List.of(), 5, 3));
		assertEquals(1, PoleiroRegras.naVara(galetos(4), 5, 1).size());
	}

	@Test
	void asHorasDoDia() {
		assertEquals(Hora.DIA, PoleiroRegras.hora(0));
		assertEquals(Hora.DIA, PoleiroRegras.hora(6000));
		assertEquals(Hora.TARDE, PoleiroRegras.hora(11500));
		assertEquals(Hora.NOITE, PoleiroRegras.hora(18000));
		assertEquals(Hora.NOITE, PoleiroRegras.hora(24000 * 5 + 22000));
		assertEquals(Hora.DIA, PoleiroRegras.hora(23500));
		assertTrue(PoleiroRegras.daTempoDeDisputar(11300));
		assertFalse(PoleiroRegras.daTempoDeDisputar(12650));
		assertFalse(PoleiroRegras.daTempoDeDisputar(18000));
	}

	@Test
	void osPequenosCabemNaVaraEOsGrandalhoesNao() {
		// larguras e alturas de ModEntidades
		assertTrue(PoleiroRegras.cabeNaVara(0.75, 1.2), "Taturico");
		assertTrue(PoleiroRegras.cabeNaVara(0.95, 1.5), "Carangocó");
		assertTrue(PoleiroRegras.cabeNaVara(0.93, 1.75), "Esporocó");
		assertFalse(PoleiroRegras.cabeNaVara(1.65, 3.5), "Cocórak");
		assertFalse(PoleiroRegras.cabeNaVara(1.3, 2.88), "Frankocó");
		assertFalse(PoleiroRegras.cabeNaVara(0.85, 2.44), "Sirenocó");
	}
}
