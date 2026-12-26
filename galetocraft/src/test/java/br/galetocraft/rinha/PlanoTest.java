package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Regras;

/** Os planos infalíveis do Trio no motor de verdade: cada um muda uma regra só, a que está escrita na tela. */
class PlanoTest {
	private static final String MEUS = "cocorak+pirococo+cocorvolt", DELES = "libeloco+espinhoco+frankoco";

	private static Cena cena(Plano p) {
		return new Cena(MEUS, DELES, p.chefe());
	}

	/** Uma rodada inteira com o golpe mais fraco dos dois lados. Devolve se o deles agiu. */
	private static boolean rodada(Cena c) {
		c.eu().energia = c.ele().energia = Regras.ENERGIA_MAX;
		final boolean[] agiu = { false };
		c.rinha.escolhaAdv = null;
		c.narracao.clear();
		final int antes = c.eu().hp;
		c.rinha.acao(new RedeRinha.Acao("golpe", c.eu().golpes.indexOf(c.eu().golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow()), 0, 0, -1));
		agiu[0] = c.eu().hp < antes || c.narracao.stream().noneMatch(n -> n.contains("não se mexe") || n.contains("cochila em pé"));
		return agiu[0];
	}

	@Test
	void aMoitaFicaParadaSoNaPrimeiraRodada() {
		final Cena c = cena(Plano.MOITA);
		assertTrue(c.rinha.chefe.quieto(c.rinha));
		assertNotNull(c.rinha.chefe.aviso(c.rinha));
		assertFalse(rodada(c), "a moita não se mexe: " + c.narracao);
		assertEquals(2, c.rinha.turno());
		assertFalse(c.rinha.chefe.quieto(c.rinha));
		assertNull(c.rinha.chefe.aviso(c.rinha));
		assertTrue(rodada(c), "na segunda ele luta: " + c.narracao);
	}

	@Test
	void aRedeCaiuNosTresDeles() {
		final Cena c = cena(Plano.REDE);
		for (Combatente x : c.deles)
			assertEquals(Regras.ENERGIA_MAX / 2, x.folegoAoEntrar, x.id());
		for (Combatente x : c.meus)
			assertEquals(new Cena(MEUS, DELES).meus.getFirst().folegoAoEntrar, x.folegoAoEntrar, "os meus entram como sempre");
	}

	@Test
	void noRodizioElesTrocamEmTodaRodada() {
		final Cena c = cena(Plano.RODIZIO);
		final List<String> campo = new ArrayList<>(List.of(c.ele().id()));
		for (int i = 0; i < 4; i++) {
			c.fimDaRodada();
			campo.add(c.ele().id());
		}
		assertEquals(List.of("libeloco", "espinhoco", "frankoco", "libeloco", "espinhoco"), campo);
		assertTrue(c.narrou("O apito toca"));
		c.deles.get(0).hp = c.deles.get(2).hp = 0;
		final Combatente fica = c.ele();
		c.fimDaRodada();
		assertSame(fica, c.ele(), "sem outro de pé, ninguém troca");
		assertNull(c.rinha.chefe.aviso(c.rinha));
	}

	@Test
	void aClaqueGritaParaOLadoErradoENinguemALevaParaCasa() {
		final Cena c = cena(Plano.CLAQUE), comum = new Cena(MEUS, DELES);
		assertTrue(c.rinha.torcida(true).acesa(), "a Torcida começa cheia");
		assertFalse(comum.rinha.torcida(true).acesa());
	}

	@Test
	void aCantigaPegaDeTresEmTresRodadas() {
		final Cena c = cena(Plano.CANTIGA);
		final List<Boolean> quieto = new ArrayList<>();
		for (int i = 0; i < 7; i++) {
			quieto.add(c.rinha.chefe.quieto(c.rinha));
			c.descansar();
			c.fimDaRodada();
		}
		assertEquals(List.of(false, false, true, false, false, true, false), quieto);
	}

	@Test
	void doisDelesJaSaoRegrasDoJogoEOsOutrosNaoTemMote() {
		assertSame(Mote.DEVAGAR, Plano.SABAO.mote());
		assertSame(Mote.CHUVA, Plano.REGADOR.mote());
		for (Plano p : Plano.values())
			if (p != Plano.SABAO && p != Plano.REGADOR)
				assertNull(p.mote(), p.id());
	}
}
