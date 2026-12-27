package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;

/** As passivas e os golpes exclusivos de #025 a #029 na Rinha de ensaio; e, no fim, a fita com o nome da passiva em todas as espécies. */
class NovatosTest {
	private static final String BASICO = "garra_afiada", MAGICO = "G048"; // Garra Afiada e Grão de Pedra: 0 de fôlego
	private static final String PRENDE = "G142";

	private static double razao(Cena sem, Cena com, String golpe) {
		return com.uso(golpe) / (double) sem.uso(golpe);
	}

	// ---------------------------------------------------------------- Garnaparte

	@Test
	void oImperadorCresceDianteDosMaisPesados() {
		final Cena leve = new Cena("garnaparte", "cocorion"); // 3,8 kg contra os 4 dele
		leve.uso(BASICO);
		assertFalse(leve.narrou("Complexo de Imperador"));
		final Cena maior = new Cena("garnaparte", "pirococo"); // 5,8 kg
		maior.uso(BASICO);
		assertTrue(maior.narrou("Complexo de Imperador +25%"), "" + maior.narracao);
		final Cena dobro = new Cena("garnaparte", "cocorrego"); // 8 kg: o dobro certinho
		dobro.uso(MAGICO);
		assertTrue(dobro.narrou("Complexo de Imperador +50%"), "" + dobro.narracao);
	}

	@Test
	void avanteContaQuemEstaDePe() {
		final Cena so = new Cena("garnaparte", "cocorak"), com = new Cena("garnaparte+taturico+vagalo", "cocorak");
		assertEquals(1.2, razao(so, com, "gc025o005"), 0.05);
		final Cena caidos = new Cena("garnaparte+taturico+vagalo", "cocorak");
		caidos.meus.get(1).hp = caidos.meus.get(2).hp = 0;
		assertEquals(1, razao(new Cena("garnaparte", "cocorak"), caidos, "gc025o005"), 1e-9);
	}

	// ---------------------------------------------------------------- Karakanto

	@Test
	void oTerceiroFioFechaATeia() {
		final Cena c = new Cena("karakanto", "taturico");
		c.uso(BASICO);
		assertEquals(1, c.ele().fios);
		c.uso("gc026o003"); // o Ferrão de Laca prende dois de uma vez
		assertEquals(0, c.ele().fios);
		assertTrue(c.eu().protecoes.stream().anyMatch(p -> p.fonte.equals("fios_invisiveis")));
		final Cena sem = new Cena("karakanto", "taturico");
		c.descansar();
		final int inteiro = sem.usa(BASICO), preso = c.usa(BASICO);
		assertEquals(inteiro * 0.5, preso, 1);
		assertTrue(c.ele().hp < c.ele().hpMax, "metade volta para quem bateu");
		c.descansar();
		assertEquals(inteiro, c.usa(BASICO), "a teia vale por um golpe só");
	}

	@Test
	void osFiosSaemComQuemSai() {
		final Cena c = new Cena("karakanto", "taturico+cocorak");
		c.uso("gc026o003");
		assertEquals(2, c.ele().fios);
		c.usa("G094"); // Troca Ensaiada
		assertEquals("cocorak", c.ele().id());
		assertEquals(0, c.deles.get(0).fios);
		assertEquals(0, c.ele().fios);
	}

	// ---------------------------------------------------------------- Alvorante

	@Test
	void aHoraViraACadaRodadaEOSolPara() {
		final Cena c = new Cena("alvorante", "taturico");
		assertEquals(Novatos.Hora.ALVORADA, c.eu().hora);
		c.uso(BASICO);
		assertTrue(c.narrou("Alvorada +25%"), "" + c.narracao);
		c.narracao.clear();
		c.usa(BASICO);
		assertFalse(c.narrou("Eclipse −25%"));
		c.fimDaRodada();
		assertEquals(Novatos.Hora.ECLIPSE, c.eu().hora);
		c.narracao.clear();
		c.usa(BASICO);
		assertTrue(c.narrou("Eclipse −25%"), "" + c.narracao);
		c.narracao.clear();
		c.uso(BASICO);
		assertFalse(c.narrou("Alvorada"));
		c.fimDaRodada();
		assertEquals(Novatos.Hora.ALVORADA, c.eu().hora);
		c.uso("gc027o004"); // Sol Parado
		for (int i = 0; i < 3; i++) {
			c.fimDaRodada();
			assertEquals(Novatos.Hora.ALVORADA, c.eu().hora, "rodada " + (i + 1) + " com o Sol parado");
		}
		c.fimDaRodada();
		assertEquals(Novatos.Hora.ECLIPSE, c.eu().hora);
	}

	@Test
	void quemEntraNoMeioDaRodadaGanhaAlvoradaInteira() {
		final Cena c = new Cena("taturico+alvorante", "cocorak");
		c.uso("G094");
		assertEquals("alvorante", c.eu().id());
		assertEquals(Novatos.Hora.ALVORADA, c.eu().hora);
		c.fimDaRodada();
		assertEquals(Novatos.Hora.ALVORADA, c.eu().hora);
		c.fimDaRodada();
		assertEquals(Novatos.Hora.ECLIPSE, c.eu().hora);
	}

	@Test
	void cadaGolpeDoAlvoranteTemAHoraDele() {
		final Cena dia = new Cena("alvorante", "cocorak"), noite = new Cena("alvorante", "cocorak");
		noite.fimDaRodada();
		dia.descansar();
		noite.descansar();
		assertEquals(1.25 * 1.5, razao(noite, dia, "gc027o003"), 0.12); // a hora e o golpe
		// contra quem aguenta: no Cocórak ela derrubava dos dois jeitos
		final Cena dia2 = new Cena("alvorante", "sirenoco"), noite2 = new Cena("alvorante", "sirenoco");
		noite2.fimDaRodada();
		final int claro = dia2.uso("gc027o005"), escuro = noite2.uso("gc027o005");
		assertTrue(noite2.ele().vivo() && dia2.ele().vivo(), claro + " e " + escuro);
		assertEquals(1.5 / 1.25, escuro / (double) claro, 0.08);
	}

	// ---------------------------------------------------------------- Esporacus

	@Test
	void partidosOsTresElosNadaOPrende() {
		final Cena c = new Cena("esporacus", "taturico");
		c.uso(BASICO);
		c.usa(BASICO);
		assertEquals(2, c.eu().elos);
		assertFalse(Novatos.livre(c.eu()));
		c.eu().preso = 3;
		c.narracao.clear();
		c.uso(BASICO);
		assertTrue(Novatos.livre(c.eu()));
		assertEquals(0, c.eu().preso, "se soltou");
		assertFalse(c.narrou("Quebra-Correntes +25%"), "o bônus é do golpe seguinte");
		c.uso(BASICO);
		assertTrue(c.narrou("Quebra-Correntes +25%"), "" + c.narracao);
		assertEquals(Novatos.ELOS, c.eu().elos);
		final Cena preso = new Cena("esporacus", "taturico"), livre = new Cena("esporacus", "taturico");
		livre.eu().elos = Novatos.ELOS;
		for (Cena x : new Cena[] { preso, livre })
			x.usa(PRENDE);
		assertTrue(preso.eu().preso > 0);
		assertEquals(0, livre.eu().preso, "livre, nada o prende");
	}

	@Test
	void oEspetoDaFugaVingaQuemCaiu() {
		final Cena so = new Cena("esporacus+taturico+vagalo", "cocorrego"), um = new Cena("esporacus+taturico+vagalo", "cocorrego");
		um.meus.get(2).hp = 0;
		assertEquals(1.25, razao(so, um, "gc028o005"), 0.07);
	}

	// ---------------------------------------------------------------- Kintsugema

	@Test
	void cadaGolpeQueAguentaViraOuro() {
		final Cena c = new Cena("kintsugema", "taturico");
		for (int i = 1; i <= 7; i++) {
			c.descansar();
			c.usa(BASICO);
			assertEquals(Math.min(Novatos.EMENDAS_MAX, i), c.eu().emendas);
		}
		c.narracao.clear();
		c.descansar();
		c.usa(MAGICO);
		assertTrue(c.narrou("Emendas de Ouro −50%"), "" + c.narracao);
		final Cena sem = new Cena("kintsugema", "cocorak"), com = new Cena("kintsugema", "cocorak");
		com.eu().emendas = 4;
		assertEquals(2, razao(sem, com, "gc029o005"), 0.1); // +25% por emenda, até +100%
		assertEquals(0, com.eu().emendas, "a maré leva as emendas");
	}

	@Test
	void aGuardaValePorDuasEmendas() {
		final Cena c = new Cena("kintsugema", "taturico");
		final int inteiro = new Cena("kintsugema", "taturico").usa(BASICO);
		c.uso("gc029o004");
		assertEquals(inteiro * 0.5, c.usa(BASICO), 1);
		assertEquals(2, c.eu().emendas);
		c.usa(BASICO);
		assertEquals(3, c.eu().emendas);
	}

	// ---------------------------------------------------------------- a fita com o nome da passiva

	/** Como fazer cada passiva agir. Espécie nova sem linha aqui faz a prova falhar: a fita dela tem de aparecer. */
	private static final Map<String, Consumer<Cena>> AGE = Map.ofEntries(
			Map.entry("pirococo", c -> {
				c.eu().hp = 1;
				c.usa(BASICO);
			}),
			Map.entry("cocorrego", c -> {
				c.eu().energia = 40;
				c.usa(BASICO);
			}),
			Map.entry("esporoco", c -> {
				c.eu().hp /= 2;
				c.ele().estado = "Envenenamento";
				c.fimDaRodada();
			}),
			Map.entry("cocorak", c -> c.uso(BASICO)),
			Map.entry("cocorion", c -> {
				c.dado.valor = 0.29;
				c.usa(BASICO);
			}),
			Map.entry("cocorvolt", c -> c.uso("estalo_voltaico")),
			Map.entry("taturico", c -> c.usa(BASICO)),
			Map.entry("axococo", c -> {
				c.usa(BASICO);
				c.uso("concentracao");
			}),
			Map.entry("vagalo", c -> c.uso(BASICO)),
			Map.entry("morcegalo", c -> c.uso(BASICO)),
			Map.entry("espinhoco", c -> c.usa(BASICO)),
			Map.entry("salambrasa", c -> {
				c.dado.valor = 0.24;
				c.usa(MAGICO);
			}),
			Map.entry("quartzalo", c -> c.uso(MAGICO)),
			Map.entry("carangoco", c -> c.uso(BASICO)),
			Map.entry("faiscoco", c -> c.uso("G006")),
			Map.entry("libeloco", c -> c.uso("G105")),
			Map.entry("castoroco", c -> {
				c.usa(BASICO);
				c.usa(BASICO);
			}),
			Map.entry("mariposoco", c -> {
				c.ele().estado = "Queimadura";
				c.uso("crina_poderosa");
			}),
			Map.entry("renacoco", c -> {
				c.eu().hp /= 2;
				c.fimDaRodada();
			}),
			Map.entry("frankoco", c -> {
				c.eu().hp = c.eu().hpMax / 4;
				c.usa(BASICO);
			}),
			Map.entry("cabacoco", c -> c.uso("gc021o003")),
			Map.entry("sirenoco", c -> c.uso("ORIG_ARPEJO")),
			Map.entry("quetzalcoco", c -> c.eu().passivaAgiu = new Cena("quetzalcoco", "taturico").eu().passivaAgiu), // ao entrar
			Map.entry("wukoco", c -> c.uso(BASICO)),
			Map.entry("garnaparte", c -> c.uso(BASICO)),
			Map.entry("karakanto", c -> c.uso(BASICO)),
			Map.entry("alvorante", Cena::fimDaRodada),
			Map.entry("esporacus", c -> c.uso(BASICO)),
			Map.entry("kintsugema", c -> c.usa(BASICO)));

	/** Os iniciais de Gelo e de Escuridão entraram antes de o dono do jogo escolher a passiva deles. */
	private static final Set<String> SEM_PASSIVA = Set.of("cisnevao", "corveu");

	@Test
	void todaPassivaAvisaQuandoAge() {
		final Set<String> mudas = new HashSet<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			final String id = DadosGaletocraft.get().especie(n).id();
			assertEquals(SEM_PASSIVA.contains(id), "Passiva a escolher".equals(DadosGaletocraft.get().especie(n).passiva()), id);
			if (SEM_PASSIVA.contains(id))
				continue;
			assertTrue(AGE.containsKey(id), "falta dizer como a passiva de " + id + " age");
			final Cena c = new Cena(id, "taturico".equals(id) ? "cocorak" : "taturico");
			c.eu().passivaAgiu = false; // o que ela fez ao entrar já teve a fita dela
			AGE.get(id).accept(c);
			if (!c.eu().passivaAgiu)
				mudas.add(id);
		}
		assertEquals(Set.of(), mudas, "passivas que agem sem avisar");
	}

	/** Quem não fez nada não ganha fita: a guarda de um golpe que não machuca ninguém. */
	@Test
	void semMotivoAFitaNaoDesce() {
		for (String id : List.of("pirococo", "esporoco", "quartzalo", "faiscoco", "garnaparte", "kintsugema", "esporacus", "karakanto")) {
			final Cena c = new Cena(id, "vagalo");
			c.eu().passivaAgiu = false;
			c.uso("concentracao");
			assertFalse(c.eu().passivaAgiu, id);
		}
	}
}
