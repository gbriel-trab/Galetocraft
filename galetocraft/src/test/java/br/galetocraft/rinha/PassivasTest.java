package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos.Lingua;

/** Passivas de #001 a #018 na Rinha de ensaio: o que o texto promete é o que acontece. */
class PassivasTest {
	private static final String BASICO = "garra_afiada", MAGICO = "G048"; // Garra Afiada e Grão de Pedra: 0 de fôlego

	/** Dano do golpe com e sem preparo, sempre com todo mundo inteiro. */
	private static double razao(Cena sem, Cena com, String golpe) {
		return com.uso(golpe) / (double) sem.uso(golpe);
	}

	@Test
	void todaPassivaTemTexto() {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			assertFalse(DadosGaletocraft.get().especie(n).passivaDescricao().isBlank(), "#" + n);
	}

	@Test
	void chamaReencarnada() {
		final Cena c = new Cena("pirococo", "cocorak");
		c.eu().hp = 1;
		c.usa(BASICO);
		assertEquals(Cena.pct(c.eu(), 10), c.eu().hp);
		assertTrue(c.eu().renasceu);
		assertEquals(25, c.eu().danoCausado(false));
		for (int i = 0; i < 3; i++)
			c.uso("G006");
		assertEquals(0, c.eu().danoCausado(false));
		c.eu().hp = 1;
		c.usa(BASICO); // só uma vez por Rinha
		assertFalse(c.eu().vivo());
		// renasce também de veneno e de armadilha
		final Cena v = new Cena("pirococo", "cocorak");
		v.eu().hp = 1;
		v.eu().estado = "Envenenamento";
		v.fimDaRodada();
		assertTrue(v.eu().vivo() && v.eu().renasceu);
		final Cena a = new Cena("pirococo", "cocorak");
		a.usa("G055");
		a.eu().hp = 1;
		a.uso("G006");
		assertTrue(a.eu().vivo() && a.eu().renasceu); // só renasce quem caiu na armadilha
		// e da armadilha que o espera na entrada
		final Cena e = new Cena("cocorrego+pirococo", "cocorak");
		e.usa("G055");
		e.meus.get(1).hp = 1;
		e.rinha.acao(new RedeRinha.Acao("troca", 1, 0, 0, -1));
		assertTrue(e.meus.get(1).renasceu);
	}

	@Test
	void mareDeRefluxo() {
		final Cena c = new Cena("cocorrego", "taturico");
		c.eu().energia = 40;
		c.usa(BASICO);
		assertEquals(50, c.eu().energia);
		assertTrue(c.narrou("Maré de Refluxo −10%"));
		c.eu().hp /= 2;
		final int antes = c.eu().hp;
		c.fimDaRodada();
		assertEquals(antes, c.eu().hp); // sem chuva, sem cura
		c.rinha.campo.invocar("chuva");
		c.fimDaRodada();
		assertEquals(antes + Cena.pct(c.eu(), 5), c.eu().hp);
	}

	@Test
	void simbioseVenenosa() {
		final Cena c = new Cena("esporoco", "taturico");
		c.eu().hp /= 2;
		final int antes = c.eu().hp;
		c.fimDaRodada();
		assertEquals(antes, c.eu().hp);
		c.ele().estado = "Envenenamento";
		c.fimDaRodada();
		assertEquals(antes + Cena.pct(c.eu(), 10), c.eu().hp);
	}

	@Test
	void furiaDoDeserto() {
		final Cena c = new Cena("cocorak", "cocorrego");
		c.uso(BASICO);
		assertEquals(c.eu().hpMax - Cena.pct(c.eu(), 10), c.eu().hp);
		assertTrue(c.narrou("Fúria +25%"));
		c.uso("crina_poderosa"); // golpe mágico não paga
		assertEquals(c.eu().hpMax - Cena.pct(c.eu(), 10), c.eu().hp);
		c.rinha.campo.invocar("tempestade_areia");
		c.descansar();
		c.uso(BASICO);
		assertEquals(c.eu().hpMax, c.eu().hp); // na Tempestade de Areia, de graça
		c.rinha.campo.dissipar();
		c.eu().hp = 1; // nunca cai por causa da própria fúria
		c.uso(BASICO);
		assertEquals(1, c.eu().hp);
	}

	@Test
	void dancarinoDosVentos() {
		final Cena c = new Cena("cocorion", "taturico");
		final int normal = c.uso(BASICO);
		c.dado.valor = 0.29; // 25% da passiva + pelo menos 5%
		assertEquals(0, c.usa(BASICO));
		assertTrue(c.eu().bonusDanca);
		c.dado.valor = Cena.NUNCA;
		assertEquals(normal * 1.5, c.uso(BASICO), 1.01);
		assertFalse(c.eu().bonusDanca);
		c.dado.valor = 0.36;
		assertTrue(c.usa(BASICO) > 0);
	}

	@Test
	void senhorDaTempestade() {
		final Cena c = new Cena("cocorvolt", "cocorrego");
		c.uso("G076"); // um acerto só não basta
		assertNull(c.ele().estado);
		c.uso("estalo_voltaico");
		assertEquals("Paralisia", c.ele().estado);
		c.narracao.clear();
		c.uso("G076");
		assertTrue(c.narrou("Senhor da Tempestade +25%"));
	}

	@Test
	void carapacaReativa() {
		final Cena c = new Cena("taturico", "cocorion");
		c.usa(BASICO);
		assertTrue(c.narrou("Carapaça Reativa −25%"));
		c.narracao.clear();
		c.usa(MAGICO);
		assertFalse(c.narrou("Carapaça Reativa"));
	}

	@Test
	void memoriaDasBranquias() {
		final Cena c = new Cena("axococo", "taturico");
		final int dano = c.usa(BASICO), antes = c.eu().hp;
		assertEquals((int) Math.ceil(dano * 0.25), c.eu().reservaCura);
		c.uso("concentracao");
		assertEquals(antes + (int) Math.ceil(dano * 0.25), c.eu().hp);
		assertEquals(0, c.eu().reservaCura);
		c.rinha.campo.invocar("chuva");
		c.descansar();
		final int naChuva = c.usa(BASICO);
		assertEquals((int) Math.ceil(naChuva * 0.5), c.eu().reservaCura);
	}

	@Test
	void codigoLuminescente() {
		final Cena c = new Cena("vagalo+cocorak", "taturico");
		assertEquals(1, c.eu().luzes); // já entra com uma
		c.uso(BASICO);
		assertTrue(c.narrou("Luzes +25%"));
		assertEquals(2, c.eu().luzes);
		c.uso(BASICO);
		c.uso(BASICO);
		assertTrue(c.narrou("Luzes +75%"));
		assertEquals(3, c.eu().luzes); // para em 3
		c.uso("G094"); // Troca Ensaiada: quem entra leva as luzes
		assertEquals("cocorak", c.eu().id());
		assertEquals(75, c.eu().danoCausado(true));
		assertEquals(0, c.meus.get(0).luzes); // na reserva não acende
		c.uso(BASICO);
		c.uso(BASICO);
		assertEquals(0, c.eu().danoCausado(true));
	}

	@Test
	void sonarPredatorio() {
		final Cena c = new Cena("morcegalo+cocorak", "cocorion");
		assertTrue(Passivas.marcado(c.ele()));
		c.dado.valor = Cena.SEMPRE; // a presa não esquiva, nem com o Dançarino dos Ventos
		assertTrue(c.uso(BASICO) > 0);
		assertTrue(c.narrou("Presa Localizada +25%"));
		c.dado.valor = Cena.NUNCA;
		c.descansar();
		c.uso("G094"); // a marca é do bando: vale para quem entrar
		c.narracao.clear();
		c.uso(BASICO);
		assertTrue(c.narrou("Presa Localizada +25%"));
		c.descansar();
		for (int i = 0; i < 3; i++) {
			assertTrue(Passivas.marcado(c.ele()));
			c.fimDaRodada();
		}
		assertFalse(Passivas.marcado(c.ele()));
	}

	@Test
	void espinheiroTerritorial() {
		final Cena c = new Cena("espinhoco", "taturico+cocorak+pirococo");
		for (int i = 1; i <= 3; i++) {
			c.usa("G085");
			assertEquals(c.ele().hpMax - i * Cena.pct(c.ele(), 10), c.ele().hp);
		}
		c.descansar();
		c.usa(MAGICO);
		assertEquals(c.ele().hpMax, c.ele().hp); // só golpe físico
		c.usa("G094"); // quem entra por troca perde 5% por espinho
		assertEquals(c.ele().hpMax - Cena.pct(c.ele(), 15), c.ele().hp);
		// quem entra no lugar de um caído não é culpado
		final Cena k = new Cena("espinhoco", "taturico+cocorak");
		k.usa("G085");
		k.ele().hp = 0;
		k.fimDaRodada();
		assertEquals("cocorak", k.ele().id());
		assertEquals(k.ele().hpMax, k.ele().hp);
	}

	@Test
	void peleDeBrasa() {
		final Cena c = new Cena("salambrasa", "taturico");
		c.usa(MAGICO);
		assertNull(c.ele().estado);
		c.dado.valor = 0.24;
		c.usa(MAGICO); // todo golpe, físico ou mágico
		assertEquals("Queimadura", c.ele().estado);
	}

	@Test
	void quartzoEPincas() {
		final Cena q = new Cena("quartzalo", "taturico");
		q.uso(MAGICO);
		assertTrue(q.narrou("Quartzo +25%"));
		q.narracao.clear();
		q.uso("crina_poderosa");
		assertFalse(q.narrou("Quartzo"));

		final Cena c = new Cena("carangoco", "cocorrego");
		for (int i = 1; i <= 6; i++) {
			c.descansar();
			c.uso(BASICO);
			assertEquals(Math.min(50, i * 10), c.ele().danoRecebido(true, false));
			assertEquals(0, c.ele().danoRecebido(false, false));
		}
		for (int i = 0; i < 6; i++)
			c.fimDaRodada();
		assertEquals(50, c.ele().danoRecebido(true, false)); // até sair de campo
	}

	@Test
	void inducaoIncandescente() {
		final Cena c = new Cena("faiscoco+taturico", "cocorrego");
		assertTrue(c.eu().cargaTermo);
		c.uso(BASICO);
		assertTrue(c.eu().cargaTermo); // golpe de outro elemento não gasta
		c.eu().energia = 50;
		c.uso("G006");
		assertTrue(c.narrou("Carga Termoelétrica +50%"));
		assertEquals(60, c.eu().energia);
		assertFalse(c.eu().cargaTermo); // quem gastou nesta ação não recarrega nela
		c.uso("G006");
		assertTrue(c.eu().cargaTermo);
		c.uso("G006");
		assertFalse(c.eu().cargaTermo);
		c.usa(BASICO);
		assertTrue(c.eu().cargaTermo); // levou um golpe
		c.descansar();
		c.uso("G094");
		c.uso("G094");
		assertEquals("faiscoco", c.eu().id());
		assertFalse(c.eu().cargaTermo); // só a primeira entrada dá carga
	}

	@Test
	void vooDeRemansoCustaMetade() {
		final Cena c = new Cena("libeloco", "cocorak");
		assertEquals(20, c.eu().custo(Cena.golpe("G118")));
		assertEquals(10, c.eu().custo(Cena.golpe("G067")));
		assertEquals(30, c.eu().custo(Cena.golpe("G058"))); // ataque, inteiro
		c.uso("G105");
		assertEquals(80, c.eu().energia);
	}

	@Test
	void barragemReforcada() {
		final Cena c = new Cena("castoroco", "taturico");
		final int primeiro = c.usa(BASICO);
		assertEquals(primeiro * 0.75, c.usa(BASICO), 1);
		c.narracao.clear();
		c.usa(MAGICO); // trocou o tipo: passa inteiro, e agora ele aprende o mágico
		assertFalse(c.narrou("Barragem Reforçada"));
		c.descansar();
		c.narracao.clear();
		c.usa(MAGICO);
		assertTrue(c.narrou("Barragem Reforçada −25%"));
		c.descansar();
		assertEquals(primeiro, c.usa(BASICO));
	}

	@Test
	void escamasDeBrasa() {
		for (String estado : new String[] { "Queimadura", "Envenenamento" }) {
			final Cena sem = new Cena("mariposoco", "taturico"), com = new Cena("mariposoco", "taturico");
			com.ele().estado = estado;
			assertEquals(1.5, razao(sem, com, "crina_poderosa"), 0.1, estado);
			final Cena fs = new Cena("mariposoco", "taturico"), fc = new Cena("mariposoco", "taturico");
			fc.ele().estado = estado;
			assertEquals(1, razao(fs, fc, BASICO), 1e-9); // só golpe mágico
		}
	}

	/** O teto da soma dos golpes não esmaga as passivas: elas multiplicam à parte. */
	@Test
	void agilidadeTemTeto() {
		final Cena c = new Cena("libeloco", "taturico");
		c.uso("G105");
		c.uso("G099");
		c.descansar();
		c.rinha.campo.invocar("ventania");
		c.uso("G118");
		c.uso("gc019a017");
		assertEquals(c.eu().atr(Atributo.VELOCIDADE) * 2, c.eu().atrEfetivo(Atributo.VELOCIDADE), 1);
		assertNotNull(c.eu().efeitosAtivos(Lingua.PT));
	}
}
