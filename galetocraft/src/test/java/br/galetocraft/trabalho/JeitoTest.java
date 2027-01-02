package br.galetocraft.trabalho;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.Animacoes;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.trabalho.base.AcessoBaseTeste;
import br.galetocraft.trabalho.obraprima.ObraPrima;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** O jeito de cada um, a toada, a obra-prima e o galeto do dia. */
class JeitoTest {
	private static UUID com(Jeito j) {
		final Random r = new Random(7);
		UUID id = new UUID(r.nextLong(), r.nextLong());
		while (Jeito.de(id) != j)
			id = new UUID(r.nextLong(), r.nextLong());
		return id;
	}

	private static Guardado galeto(String especie, Jeito j) {
		return new Guardado(com(j), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(1), 20));
	}

	@Test
	void osOitoJeitosSaemPorIgualESaoParaSempre() {
		final Map<Jeito, Integer> n = new EnumMap<>(Jeito.class);
		final Random r = new Random(1);
		for (int i = 0; i < 8000; i++) {
			final UUID id = new UUID(r.nextLong(), r.nextLong());
			assertEquals(Jeito.de(id), Jeito.de(UUID.fromString(id.toString())));
			n.merge(Jeito.de(id), 1, Integer::sum);
		}
		assertEquals(8, n.size());
		n.forEach((j, q) -> assertTrue(q > 850 && q < 1150, j + ": " + q));
	}

	@Test
	void todoGaletoTemOsGestosDoOficio() {
		for (Especie e : DadosGaletocraft.get().especies()) {
			for (Jeito j : Jeito.values())
				assertTrue(Animacoes.de(e.id()).tem(j.mania), e.id() + " não tem " + j.mania);
			for (String c : List.of("trabalho_mestre", "obra_prima", "aplaudir"))
				assertTrue(Animacoes.de(e.id()).tem(c), e.id() + " não tem " + c);
			assertEquals(Labuta.PANCADA_INTEIRA, Animacoes.de(e.id()).ticks("trabalho_mestre"), e.id());
			assertEquals(ObraPrima.CENA, Animacoes.de(e.id()).ticks("obra_prima"), e.id());
		}
	}

	@Test
	void aToadaEncheMaisDepressaComCompanhia() {
		final int so = Toada.enche(Jeito.LIGEIRO, false, false, false), junto = Toada.enche(Jeito.LIGEIRO, true, false, false), comGente = Toada.enche(Jeito.LIGEIRO, false, true, false),
				comAmigao = Toada.enche(Jeito.LIGEIRO, true, false, true);
		assertTrue(so > 0 && junto > so && comGente > so && comAmigao > junto, so + " " + junto + " " + comGente + " " + comAmigao);
		assertEquals(2 * so, Toada.enche(Jeito.CANTADOR, false, false, false));
		assertEquals(Toada.emenda() + 1, Toada.emenda(Jeito.CAPRICHOSO));
		assertEquals(Toada.emenda(), Toada.emenda(Jeito.LIGEIRO));
	}

	/** Dois que trabalham perto batem no mesmo compasso: um no tempo, o outro no contratempo. */
	@Test
	void todosBatemNoMesmoCompasso() {
		for (int id : new int[] { 4, 5, 10, 11 }) {
			int vezes = 0;
			for (long t = 100; t < 100 + Toada.COMPASSO; t++) {
				vezes += Toada.vez(t, id) ? 1 : 0;
				assertEquals(Toada.vez(t, id), Toada.vez(t + Toada.COMPASSO, id), "o compasso não muda");
				assertEquals(Toada.vez(t, id), Toada.vez(t, id + 2), "pares com pares, ímpares com ímpares");
				assertFalse(Toada.vez(t, id) && Toada.vez(t, id + 1), "no tempo de um, o outro espera");
			}
			assertEquals(1, vezes, "uma batida por compasso");
		}
	}

	@Test
	void oLigeiroTrabalhaDezPorCentoMaisRapido() {
		final Guardado um = galeto("castoroco", Jeito.LIGEIRO), outro = galeto("castoroco", Jeito.AMIGAO);
		assertEquals(1.1, Talentos.ritmo(um, Talento.OBRA) / Talentos.ritmo(outro, Talento.OBRA), 1e-9);
	}

	@Test
	void aObraPrimaEUmaSoPorOficioEFicaGuardada() {
		Guardado g = galeto("castoroco", Jeito.AMIGAO);
		assertNull(Talentos.deveObraPrima(g));
		g = g.comMemoria(g.memoria().comServicos(Talento.OBRA, Talentos.PARA_APRENDER));
		assertTrue(Talentos.aprendeu(g, Talento.OBRA));
		assertEquals(Talento.OBRA, Talentos.deveObraPrima(g));
		final int antes = g.memoria().servicos(Talento.OBRA);
		g = g.comMemoria(g.memoria().fezObraPrima(Talento.OBRA));
		assertNull(Talentos.deveObraPrima(g));
		assertEquals(antes, g.memoria().servicos(Talento.OBRA), "fazer a peça não mexe na conta dos serviços");
		final Memoria volta = Memoria.CODEC.parse(JsonOps.INSTANCE, Memoria.CODEC.encodeStart(JsonOps.INSTANCE, g.memoria()).getOrThrow()).getOrThrow();
		assertTrue(volta.comObraPrima(Talento.OBRA));
		assertFalse(volta.comObraPrima(Talento.LENHA));
	}

	@Test
	void oGaletoDoDiaNaoSeRepeteSeOutroTrabalhou() {
		final UUID a = new UUID(0, 1), b = new UUID(0, 2), c = new UUID(0, 3);
		assertEquals(a, AcessoBaseTeste.doDia(Map.of(a, 50, b, 20, c, 5), null));
		assertEquals(b, AcessoBaseTeste.doDia(Map.of(a, 50, b, 20, c, 5), a), "quem foi ontem dá a vez");
		assertEquals(a, AcessoBaseTeste.doDia(Map.of(a, 50), a), "só ele trabalhou: é ele de novo");
		assertNull(AcessoBaseTeste.doDia(Map.of(), a));
	}
}
