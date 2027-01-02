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

/** As passivas de #001 a #006 e as oito divididas na Rinha de ensaio: o que o texto promete é o que acontece. */
class PassivasTest {
	private static final String BASICO = "garra_afiada", MAGICO = "G048"; // Garra Afiada e Grão de Pedra: 0 de fôlego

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
		final int um = c.usa(BASICO), dois = c.usa(MAGICO), guardado = c.eu().mare;
		assertEquals((int) Math.ceil(um * 0.25) + (int) Math.ceil(dois * 0.25), guardado, "guarda um quarto de cada pancada");
		final int normal = new Cena("cocorrego", "taturico").uso(BASICO);
		assertEquals(normal + guardado, c.uso(BASICO), "o próximo ataque leva tudo junto");
		assertTrue(c.narrou("Maré de Refluxo +" + guardado), "" + c.narracao);
		assertEquals(0, c.eu().mare);
		c.descansar();
		assertEquals(normal, c.uso(BASICO), 1, "e a maré baixou");
		// o golpe que não acerta não gasta a maré, e sair de campo a perde
		c.usa(BASICO);
		final int cheia = c.eu().mare;
		c.ele().ilusao = true;
		c.uso(BASICO);
		assertEquals(cheia, c.eu().mare);
		c.eu().sairDeCampo();
		assertEquals(0, c.eu().mare);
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
		// os golpes de Planta dela envenenam de vez em quando
		final Cena v = new Cena("esporoco", "cocorak");
		v.dado.valor = 0.24;
		v.uso("crina_poderosa"); // Neutro
		assertNull(v.ele().estado);
		v.uso("G034"); // Planta
		assertEquals("Envenenamento", v.ele().estado);
		final Cena outro = new Cena("oleana", "cocorak");
		outro.dado.valor = 0.24;
		outro.uso("G034");
		assertNull(outro.ele().estado, "é dela, não do golpe");
	}

	@Test
	void furiaDoDeserto() {
		final Cena c = new Cena("cocorak", "cocorrego");
		c.uso(BASICO);
		assertEquals(c.eu().hpMax - Cena.pct(c.eu(), 5), c.eu().hp);
		assertTrue(c.narrou("Fúria +50%"), "" + c.narracao);
		c.uso("crina_poderosa"); // golpe mágico não paga
		assertEquals(c.eu().hpMax - Cena.pct(c.eu(), 5), c.eu().hp);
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
		c.uso(BASICO); // só golpe Elétrico chama nuvem
		assertEquals(0, c.eu().nuvens);
		c.descansar();
		final int chama = c.uso("G076");
		assertEquals(1, c.eu().nuvens);
		assertNull(c.ele().estado);
		c.descansar();
		assertEquals(chama + Cena.pct(c.ele(), 10), c.uso("G076"), 1, "o segundo acerto derruba o raio: mais 10% do Vigor");
		assertTrue(c.narrou("O raio caiu em"), "" + c.narracao);
		assertEquals("Paralisia", c.ele().estado);
		assertEquals(0, c.eu().nuvens);
		c.uso("G076");
		c.eu().sairDeCampo();
		assertEquals(0, c.eu().nuvens);
		// o raio também derruba
		final Cena fim = new Cena("cocorvolt", "cocorrego");
		fim.eu().nuvens = 1;
		final int pancada = new Cena("cocorvolt", "cocorrego").uso("G076");
		fim.ele().hp = pancada + 1;
		fim.uso("G076");
		assertFalse(fim.ele().vivo(), "" + fim.narracao);
	}

	// ---------------------------------------------------------------- as oito que os Caipiras, os Raçudos e as primeiras formas dividem

	/** As divididas têm um texto só, e ninguém com uma passiva só dele divide. */
	@Test
	void quemDivideEQuemTemASua() {
		final java.util.Map<String, java.util.Set<String>> quem = new java.util.TreeMap<>();
		for (var e : DadosGaletocraft.get().especies()) {
			quem.computeIfAbsent(e.passivaId(), k -> new java.util.TreeSet<>()).add(e.passiva() + ": " + e.passivaDescricao());
			final boolean simples = "Comum".equals(e.raridade()) || "Raro".equals(e.raridade());
			assertEquals(simples && !"kintsugema".equals(e.id()), !e.passivaId().equals(e.id()), e.id());
		}
		quem.forEach((id, textos) -> assertEquals(1, textos.size(), id + " tem mais de um texto: " + textos));
		assertEquals(8, quem.keySet().stream().filter(id -> DadosGaletocraft.get().especie(id) == null).count(), "as divididas");
	}

	@Test
	void cascaGrossa() {
		for (String id : new String[] { "taturico", "carangoco", "cisneve", "cinerim", "dunico" }) {
			final Cena c = new Cena(id, "cocorion");
			c.usa(BASICO);
			assertTrue(c.narrou("Casca Grossa −50%"), id);
			assertEquals(0.5, Passivas.fatorDano(Lingua.PT, Cena.golpe(BASICO), c.ele(), c.eu(), 0, new java.util.ArrayList<>()), 1e-9);
			assertEquals(1, Passivas.fatorDano(Lingua.PT, Cena.golpe(MAGICO), c.ele(), c.eu(), 0, new java.util.ArrayList<>()), 1e-9);
			c.narracao.clear();
			c.usa(MAGICO);
			assertFalse(c.narrou("Casca Grossa"), id);
		}
	}

	@Test
	void espinhos() {
		for (String id : new String[] { "espinhoco", "quartzalo" }) {
			final Cena c = new Cena(id, "taturico");
			for (int i = 1; i <= 3; i++) {
				c.usa("G085");
				assertEquals(c.ele().hpMax - i * Cena.pct(c.ele(), 10), c.ele().hp, id);
			}
			c.descansar();
			c.usa(MAGICO);
			assertEquals(c.ele().hpMax, c.ele().hp, "só golpe físico");
		}
	}

	@Test
	void sangueQuente() {
		for (String id : new String[] { "salambrasa", "esporacus", "martelion" }) {
			final Cena c = new Cena(id, "cocorrego");
			c.eu().hp = c.eu().hpMax / 2 + 1;
			final int frio = c.uso(BASICO);
			assertFalse(c.narrou("Sangue Quente"), id);
			c.descansar();
			c.eu().hp = c.eu().hpMax / 2 - 1;
			assertEquals(frio * 1.5, c.uso(BASICO), 2, id);
			assertTrue(c.narrou("Sangue Quente +50%"), id);
			c.descansar();
			c.narracao.clear();
			c.uso(BASICO); // curou, esfriou
			assertFalse(c.narrou("Sangue Quente"), id);
		}
	}

	@Test
	void pequenoValente() {
		for (String id : new String[] { "garnaparte", "vagalo", "corvino" }) {
			final Cena maior = new Cena(id, "cocorrego");
			maior.uso(BASICO);
			assertTrue(maior.narrou("Pequeno Valente +50%"), id);
			final Cena menor = new Cena(id, "ventisco"); // 1,9 kg: o mais leve de todos
			menor.uso(BASICO);
			assertFalse(menor.narrou("Pequeno Valente"), id);
			final Cena igual = new Cena(id, id);
			igual.uso(BASICO);
			assertFalse(igual.narrou("Pequeno Valente"), id);
		}
	}

	// ---------------------------------------------------------------- o resguardo dos golpes de apoio

	/** Quem usa um golpe de apoio recebe metade do dano até agir de novo; a Concentração é descanso, e não protege. */
	@Test
	void apoioResguardaAteAgirDeNovo() {
		final Cena c = new Cena("vagalo", "taturico");
		c.comResguardo = true;
		final int cheio = c.usa(BASICO);
		c.descansar();
		c.uso("G011");
		assertTrue(c.eu().resguardado);
		assertTrue(c.eu().efeitosAtivos(Lingua.PT).contains("Resguardo: metade do dano até agir de novo"), "" + c.eu().efeitosAtivos(Lingua.PT));
		assertEquals(cheio * 0.5, c.usa(BASICO), 1, "o primeiro golpe");
		assertTrue(c.narrou("resguardo −50%"), "" + c.narracao);
		assertEquals(cheio * 0.5, c.usa(BASICO), 1, "e o segundo, se ele ainda não agiu");
		c.descansar();
		c.uso(BASICO);
		assertEquals(cheio, c.usa(BASICO), 1, "agiu, passou");
		c.uso("G011");
		c.uso("concentracao");
		assertFalse(c.eu().resguardado, "a Concentração não protege");
		c.uso("G011");
		c.eu().sairDeCampo();
		c.eu().entrar();
		assertFalse(c.eu().resguardado, "nem quem saiu e voltou");
	}

	/** Numa luta que não acaba, chega uma hora em que apoio não protege mais. */
	@Test
	void naLutaCompridaOResguardoAcaba() {
		final Cena c = new Cena("vagalo", "taturico");
		c.comResguardo = true;
		while (c.rinha.turno() < br.galetocraft.dados.Regras.RESGUARDO_ATE) {
			c.descansar();
			c.fimDaRodada();
		}
		c.descansar();
		c.uso("G011");
		assertTrue(c.eu().resguardado, "na rodada " + c.rinha.turno());
		c.fimDaRodada();
		c.descansar();
		c.uso("G011");
		assertFalse(c.eu().resguardado, "na rodada " + c.rinha.turno());
	}

	/** O adversário que faz a conta sabe do resguardo. */
	@Test
	void aContaDoAdversarioSabeDoResguardo() {
		final Cena c = new Cena("vagalo", "cocorrego");
		final double antes = Comandante.dano(c.rinha, c.ele(), c.eu(), Cena.golpe(BASICO));
		c.eu().resguardado = true;
		assertEquals(antes * 0.5, Comandante.dano(c.rinha, c.ele(), c.eu(), Cena.golpe(BASICO)), 1e-6);
	}

	@Test
	void oportunista() {
		for (String id : new String[] { "morcegalo", "mariposoco", "ventisco" }) {
			final Cena c = new Cena(id, "cocorrego");
			final int inteiro = c.uso(BASICO);
			assertFalse(c.narrou("Oportunista"), id);
			c.ele().hp = c.ele().hpMax / 2 - 1;
			assertEquals(inteiro * 1.5, c.uso(BASICO), 2, id);
			assertTrue(c.narrou("Oportunista +50%"), id);
		}
	}

	@Test
	void bicadaDupla() {
		for (String id : new String[] { "libeloco", "faiscoco", "trovim" }) {
			final Cena c = new Cena(id, "cocorrego");
			c.dado.valor = 0.51;
			final int uma = c.uso("crina_poderosa");
			c.descansar();
			c.dado.valor = 0.49;
			assertEquals(uma * 1.5, c.uso("crina_poderosa"), 2, id + ": a segunda bicada leva metade do dano");
			assertTrue(c.eu().passivaAgiu, id);
		}
	}

	@Test
	void curaLigeira() {
		for (String id : new String[] { "axococo", "marulino", "oleana" }) {
			final Cena c = new Cena(id, "taturico");
			c.eu().passivaAgiu = false;
			c.fimDaRodada();
			assertFalse(c.eu().passivaAgiu, id + " inteiro não tem o que curar");
			c.eu().hp /= 2;
			final int antes = c.eu().hp;
			c.fimDaRodada();
			assertEquals(antes + Cena.pct(c.eu(), 5), c.eu().hp, id);
		}
	}

	@Test
	void ossoDuro() {
		for (String id : new String[] { "castoroco", "tartugalo" }) {
			final Cena c = new Cena(id, "cocorak");
			c.eu().hp = 2;
			c.usa(BASICO);
			assertEquals(1, c.eu().hp, id);
			assertTrue(c.narrou("Osso Duro"), id);
			c.usa(BASICO); // só uma vez por Rinha
			assertFalse(c.eu().vivo(), id);
		}
		final Cena porUmFio = new Cena("castoroco", "cocorak"); // já com 1 de Vigor, o golpe não tira nada e ele fica em pé
		porUmFio.eu().hp = 1;
		porUmFio.usa("garra_afiada");
		porUmFio.fimDaRodada();
		assertEquals(1, porUmFio.eu().hp);
		assertTrue(porUmFio.narrou("Osso Duro"));
		final Cena chuva = new Cena("castoroco", "cocorak"); // golpe de três batidas: o osso segura o golpe inteiro, não só a primeira
		chuva.eu().hp = 2;
		chuva.usa("G038");
		assertEquals(1, chuva.eu().hp);
		chuva.usa(BASICO); // e no golpe seguinte ele cai
		assertFalse(chuva.eu().vivo());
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
