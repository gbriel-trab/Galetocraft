package br.galetocraft.trabalho;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

import com.mojang.serialization.JsonOps;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** Quem sabe trabalhar em quê: todo galeto tem serventia, e todo trabalho tem quem o faça desde o começo do jogo. */
class TalentosTest {
	private static Guardado galeto(String especie, int nivel) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return new Guardado(UUID.randomUUID(), especie, Individuo.novo(e, RandomSource.create(1), nivel));
	}

	@Test
	void todaEspecieTrabalhaESoALendaNasceComQuatro() {
		for (Especie e : DadosGaletocraft.get().especies()) {
			final var t = Talentos.de(e.id());
			assertTrue(!t.isEmpty() && t.size() <= 3, e.id() + ": " + t);
			final boolean lenda = Regras.lendario(e.raridade());
			t.values().forEach(n -> assertTrue(n >= 1 && n <= (lenda ? 4 : 3), e.id() + ": " + t));
			assertEquals(lenda, t.containsValue(4), e.id());
			// o primeiro é o melhor: é ele que aparece quando só cabe um
			assertEquals(t.values().stream().sorted(java.util.Comparator.reverseOrder()).toList(), List.copyOf(t.values()), e.id());
		}
	}

	@Test
	void todoTrabalhoTemUmCaipiraQueOFaca() {
		for (Talento t : Talento.values())
			assertTrue(StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false)
					.anyMatch(e -> e.raridade().equals("Comum") && Talentos.nivel(e.id(), t) > 0),
					"nenhum Caipira faz " + t.id());
	}

	@Test
	void oCastorocoEoMelhorDosComunsNaObra() {
		assertEquals(3, Talentos.nivel("castoroco", Talento.OBRA));
		assertEquals(Talento.OBRA, Talentos.de("castoroco").keySet().iterator().next());
		assertEquals("castoroco", Talentos.melhor(List.of(galeto("carangoco", 50), galeto("castoroco", 1), galeto("vagalo", 90)), Talento.OBRA).especie());
	}

	@Test
	void oRitmoEONivelDoTalentoMaisUmPorCentoPorNivelDoGaleto() {
		assertEquals(3, Talentos.ritmo(3, 0), 1e-9);
		assertEquals(3 * 1.5, Talentos.ritmo(3, 50), 1e-9);
		assertEquals(0, Talentos.ritmo(galeto("vagalo", 50), Talento.OBRA), 1e-9);
	}

	@Test
	void quemTrabalhaBastanteAprendeUmNivelUmaVezSo() {
		Guardado g = galeto("carangoco", 10);
		assertEquals(1, Talentos.nivel(g, Talento.OBRA));
		g = g.comMemoria(g.memoria().comServicos(Talento.OBRA, Talentos.PARA_APRENDER - 1));
		assertFalse(Talentos.aprendeu(g, Talento.OBRA));
		g = g.comMemoria(g.memoria().comServicos(Talento.OBRA, 1));
		assertEquals(2, Talentos.nivel(g, Talento.OBRA));
		g = g.comMemoria(g.memoria().comServicos(Talento.OBRA, 10 * Talentos.PARA_APRENDER));
		assertEquals(2, Talentos.nivel(g, Talento.OBRA));
		// o que a espécie não sabe, ninguém ensina
		g = g.comMemoria(g.memoria().comServicos(Talento.FOGO, Talentos.PARA_APRENDER));
		assertEquals(0, Talentos.nivel(g, Talento.FOGO));
	}

	@Test
	void osServicosFicamSalvosEGaletoDeAntesComecaDoZero() {
		final Memoria m = Memoria.NOVA.comServicos(Talento.MINA, 12).comServicos(Talento.MINA, 3).comServicos(Talento.CARGA, 1).comRinha(true).comFavorito(true);
		final var json = Memoria.CODEC.encodeStart(JsonOps.INSTANCE, m).getOrThrow();
		assertEquals(m, Memoria.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertEquals(15, m.servicos(Talento.MINA));
		assertEquals(0, m.servicos(Talento.OBRA));
		json.getAsJsonObject().remove("servicos");
		assertEquals(0, Memoria.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().servicos(Talento.MINA));
	}
}
