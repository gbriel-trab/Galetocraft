package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A conta que o adversário esperto faz antes de escolher o golpe tem de bater com o que acontece na hora do golpe. */
class ComandanteTest {
	@Test
	void aContaOlhaOFolegoComoNaHoraDoGolpe() {
		// Quebra-Cais: +50% se o adversário tiver mais fôlego
		bonus("G019", 80, 81, true);
		bonus("G019", 80, 80, false);
		bonus("G019", 100, 100, false);
		// Espinho de Pressão: +50% se o adversário tiver menos fôlego
		bonus("G064", 80, 79, true);
		bonus("G064", 80, 80, false);
		bonus("G064", 80, 100, false);
		// Pluma Vazia (custa 30): +50% se sobrar menos de 50
		bonus("N017", 79, 100, true);
		bonus("N017", 80, 100, false);
	}

	/** Quem já tem Plumas encontra Mestres que pensam mais; quem está começando, os de sempre. */
	@Test
	void comMaisPlumasOsMestresPensamMais() {
		assertEquals(Comandante.MESTRE, Comandante.comPlumas(0));
		assertEquals(Comandante.MESTRE, Comandante.comPlumas(2));
		double antes = 0;
		for (int plumas = 3; plumas <= br.galetocraft.mestre.Plumas.MESTRES.size(); plumas++) {
			final double agora = Comandante.comPlumas(plumas).esperteza();
			assertTrue(agora >= antes && agora > 0 && agora <= 0.5, plumas + " Plumas: " + agora);
			antes = agora;
		}
		assertTrue(antes > Comandante.comPlumas(3).esperteza(), "e no fim mais do que no meio");
	}

	/** O bônus vale (ou não) nos dois lugares: na conta e na luta. */
	private static void bonus(String golpe, int meuFolego, int folegoDele, boolean vale) {
		final double[] agora = medir(golpe, meuFolego, folegoDele), sem = medir(golpe, 100, "G019".equals(golpe) ? 10 : 100);
		final String quando = golpe + " com " + meuFolego + " contra " + folegoDele;
		assertEquals(vale ? 1.5 : 1, agora[0] / sem[0], 0.02, "na conta: " + quando);
		assertEquals(vale ? 1.5 : 1, agora[1] / sem[1], 0.06, "na luta: " + quando);
	}

	/** O dano que ele espera e o que o golpe tira de verdade. */
	private static double[] medir(String golpe, int meuFolego, int folegoDele) {
		final Cena c = new Cena("taturico", "vagalo");
		c.eu().energia = meuFolego;
		c.ele().energia = folegoDele;
		c.ele().hp = 5000; // para o golpe não parar no Vigor que resta
		final double conta = Comandante.dano(c.rinha, c.eu(), c.ele(), Cena.golpe(golpe));
		assertEquals(meuFolego, c.eu().energia, "fazer a conta não gasta fôlego");
		return new double[] { conta, c.uso(golpe) };
	}
}
