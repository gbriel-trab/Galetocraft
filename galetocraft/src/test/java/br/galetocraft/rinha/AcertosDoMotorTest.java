package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Suportes;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/** O que a revisão de todas as mecânicas achou de errado no motor da Rinha, um por um. */
class AcertosDoMotorTest {
	/** Garra Afiada: um ataque físico comum, sem efeito nenhum. */
	private static final String COMUM = "garra_afiada";
	private static final String SELO_ANTISSUTURA = "gc020a024", SILENCIO = "G136", ROUBA = "G141", ARRANCA = "G127", FENIX = "gc019o005", NINHO = "gc019a011";

	// ---------------------------------------------------------------- chefes

	@Test
	void oSilencioDoSeloTambemTravaODevorador() {
		final Cena c = new Cena("cocorrego", "nidharok", new Chefes.Abismo());
		final String dele = c.rinha.escolherGolpeIA().id();
		c.usa(dele);
		c.descansar();
		c.uso(SILENCIO);
		assertNotEquals(dele, c.rinha.escolherGolpeIA().id(), "o golpe travado não sai, nem do chefe");
		for (int i = 0; i < 4; i++)
			c.fimDaRodada();
		assertEquals(dele, c.rinha.escolherGolpeIA().id(), "e volta quando a trava acaba");
	}

	@Test
	void aConcentracaoNinguemTrava() {
		final Cena c = new Cena("cocorrego", "cocorak");
		c.usa("concentracao");
		c.uso(SILENCIO);
		assertTrue(c.ele().mods.isEmpty(), "não fica uma trava que não trava nada");
		assertTrue(c.narrou("essa ninguém trava"), "" + c.narracao);
	}

	@Test
	void oQueEDaLutaDoChefeNinguemRoubaNemArrancaNemVira() {
		final Cena c = new Cena("cocorrego", "nidharok", new Chefes.Abismo());
		final Modificador couro = c.ele().mods.stream().filter(m -> m.recebido == -50).findFirst().orElseThrow();
		assertNotNull(c.rinha.motivo(Cena.golpe(ROUBA), c.eu()), "não há bônus que se roube");
		c.uso(ARRANCA);
		assertTrue(c.ele().mods.contains(couro), "o couro é dele");
		assertFalse(couro.viravel());
		couro.virar();
		assertEquals(-50, couro.recebido);
		// os bônus que ele ganha lutando continuam à mercê de todo mundo
		final Modificador ganho = new Modificador("x", "X");
		ganho.dano = 25;
		c.ele().aplicarMod(ganho);
		c.uso(ROUBA);
		assertFalse(c.ele().mods.contains(ganho));
		assertTrue(c.eu().mods.contains(ganho) && c.ele().mods.contains(couro));
	}

	// ---------------------------------------------------------------- quem cai e volta

	@Test
	void quemVoltouPeloJuramentoPodeCairDeNovo() {
		final Cena c = new Cena("renacoco+cocorrego", "cocorak");
		final Combatente caido = c.meus.get(1);
		caido.hp = 0;
		caido.caiu = true;
		c.uso(FENIX);
		assertTrue(caido.vivo());
		assertFalse(caido.caiu, "a segunda queda também é um nocaute");
	}

	/** O pedido "Todos de pé" do velho recusa os Sais de Cheiro; o Juramento da Fênix faz o mesmo que eles. */
	@Test
	void soOJuramentoTrazDeVolta() {
		SimuladorRinha.ligarRegistros();
		assertTrue(Rinha.ressuscita(Suportes.get().efeito(FENIX)));
		for (String outro : List.of(SELO_ANTISSUTURA, SILENCIO, ROUBA, ARRANCA, NINHO))
			assertFalse(Rinha.ressuscita(Suportes.get().efeito(outro)), outro);
	}

	// ---------------------------------------------------------------- cura cortada

	@Test
	void comACuraCortadaOFrankocoGuardaACostura() {
		final Cena c = new Cena("frankoco", "cocorrego");
		c.usa(SELO_ANTISSUTURA);
		c.eu().hp = c.eu().hpMax * 2 / 5;
		c.usa(COMUM);
		assertTrue(c.eu().vivo());
		assertFalse(c.eu().remendoUsado, "não gasta à toa o que só vale uma vez");
		c.eu().mods.clear();
		c.usa(COMUM);
		assertTrue(c.eu().remendoUsado);
		assertTrue(c.eu().hp > c.eu().hpMax * 2 / 5);
	}

	@Test
	void comACuraCortadaORenacocoGuardaAsChamas() {
		final Cena c = new Cena("renacoco", "cocorrego");
		c.usa(SELO_ANTISSUTURA);
		c.eu().hp = c.eu().hpMax / 2;
		final int chamas = c.eu().chamas;
		c.fimDaRodada();
		assertEquals(chamas, c.eu().chamas);
		c.eu().mods.clear();
		c.fimDaRodada();
		assertEquals(chamas - 1, c.eu().chamas);
	}

	@Test
	void ninguemRecuperaZeroDeVigor() {
		final Cena c = new Cena("renacoco", "cocorrego");
		c.uso(NINHO);
		c.rinha.campo.invocar("santuario_raizes", 5);
		c.usa(SELO_ANTISSUTURA);
		c.eu().hp = c.eu().hpMax / 2;
		c.fimDaRodada();
		assertFalse(c.narracao.stream().anyMatch(n -> n.matches(".*\\D0 de Vigor.*")), "" + c.narracao);
	}

	// ---------------------------------------------------------------- lutas seguidas

	@Test
	void naFilaNinguemEAliadoDeNinguem() {
		SimuladorRinha.ligarRegistros();
		final RandomSource rnd = RandomSource.create(3);
		final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
		Stream.of("cocorion", "pirococo").forEach(e -> meus.add(SimuladorRinha.galeto(DadosGaletocraft.get().especie(e), 40, rnd, null)));
		Stream.of("quartzalo", "carangoco", "libeloco").forEach(e -> deles.add(SimuladorRinha.galeto(DadosGaletocraft.get().especie(e), 40, rnd, null)));
		final Rinha fila = new Rinha(meus, deles, rnd, 0, true, Lingua.PT, null, null, true), time = new Rinha(meus, deles, rnd, 0, true, Lingua.PT, null, null, false);
		assertEquals(List.of(fila.adv), fila.time(fila.adv), "quem espera não ajuda quem luta");
		assertEquals(meus, fila.time(fila.meu()));
		assertEquals(deles, time.time(time.adv));
	}

	// ---------------------------------------------------------------- acertos a mais

	@Test
	void oBumerangueSoDizQueBateuDuasVezesSeBateu() {
		final Cena cai = new Cena("taturico", "axococo+axococo", ItemDeRinha.BUMERANGUE), fica = new Cena("taturico", "axococo+axococo", ItemDeRinha.BUMERANGUE);
		fica.uso(COMUM);
		assertTrue(fica.narrou("bateu duas vezes"), "" + fica.narracao);
		cai.ele().hp = 1;
		cai.uso(COMUM);
		assertFalse(cai.narrou("bateu duas vezes"), "ele caiu no primeiro: " + cai.narracao);
	}

	/** Cerco das Pinças para na primeira falha, mas o acerto do Bumerangue não é da sequência dele. */
	@Test
	void oBumerangueVoltaMesmoSeASequenciaPara() {
		final String cerco = "O01405";
		assertTrue(Suportes.get().ataque(cerco).has("sequencia"));
		final int normal = new Cena("taturico", "axococo").uso(cerco);
		final Cena c = new Cena("taturico", "axococo", ItemDeRinha.BUMERANGUE);
		assertEquals(normal * 1.5, c.uso(cerco), 1);
		assertTrue(c.narrou("bateu duas vezes"), "" + c.narracao);
	}

	@Test
	void oDominoPassaASobraDaAsaDoVesperon() {
		final Cena mede = new Cena("vesperon", "axococo+axococo");
		final int espada = mede.uso(COMUM);
		final Cena c = new Cena("vesperon", "axococo+axococo", ItemDeRinha.DOMINO);
		c.eu().asa = true;
		c.ele().hp = espada + 1; // a espada o deixa com 1, e quem o derruba é a asa
		c.uso(COMUM);
		assertFalse(c.deles.getFirst().vivo());
		c.fimDaRodada();
		assertEquals(c.deles.get(1), c.ele());
		assertEquals(Math.ceil(espada * Novatos.ASA) - 1, c.ele().hpMax - c.ele().hp, 1, "o que sobrou da asa empurra o seguinte");
	}
}
