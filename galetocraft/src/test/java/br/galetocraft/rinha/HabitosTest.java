package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Habito;
import br.galetocraft.galo.Individuo;

/** Como o adversário joga (22/12): o hábito de cada espécie, o kit automático, a troca do Mestre e a Têmpera da vitória. */
class HabitosTest {
	/** O adversário escolhe e usa o golpe da IA. Devolve o id. */
	private static String joga(Cena c) {
		final Golpe g = c.rinha.escolherGolpeIA();
		c.rinha.executar(c.ele(), c.eu(), g, false, false, 0);
		return g.id();
	}

	@Test
	void todaEspecieTemHabito() {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			if (e.primeiraForma()) { // ficha provisória: o hábito vem com a de verdade
				assertNull(e.habito(), e.nome());
				continue;
			}
			assertNotNull(e.habito(), e.nome());
			assertFalse(e.habito().texto().isBlank(), e.nome());
			final Cena c = new Cena("cocorak", e.id());
			for (Habito.Regra r : e.habito().regras()) {
				MotorSuporte.condicao(r.quando(), c.ele(), c.eu(), c.rinha.campo); // condição que o motor conhece
				assertTrue(r.golpes().isEmpty() ? r.usa() != null : r.golpes().stream().anyMatch(id -> c.ele().golpes.stream().anyMatch(g -> g.id().equals(id))),
						e.nome() + ": no nível 50 o kit não tem o golpe do hábito " + r);
			}
		}
	}

	@Test
	void wukocoComOBastaoNoMaximoPerdeUmaRodadaSeGabando() {
		final Cena c = new Cena("cocorrego", "wukoco");
		c.ele().bastao = 2;
		assertTrue(c.rinha.vaiSeGabar());
		final int meu = c.eu().hp;
		c.rinha.acao(new RedeRinha.Acao("golpe", c.eu().golpes.indexOf(c.eu().golpes.stream().filter(Combatente::concentracao).findFirst().orElseThrow()), 0, 0, -1));
		assertTrue(c.narrou("ficou se gabando"), "" + c.narracao);
		assertEquals(meu, c.eu().hp);
		assertFalse(c.rinha.vaiSeGabar(), "uma vez só");
		final Golpe forte = c.rinha.escolherGolpeIA();
		assertTrue(Rinha.ofensivo(forte), forte.nome());
	}

	@Test
	void corveuRefazAIlusaoEKarakantoArmaOPalco() {
		final Cena c = new Cena("cocorrego", "corveu");
		assertTrue(Rinha.ofensivo(c.rinha.escolherGolpeIA()), "com a ilusão de pé, ele ataca");
		c.ele().ilusao = false;
		assertEquals("gc031o003", joga(c));
		assertTrue(c.ele().ilusao);
		final Cena k = new Cena("cocorrego", "karakanto");
		assertFalse(Rinha.ofensivo(k.rinha.escolherGolpeIA()), "primeiro a armadilha");
		joga(k);
		k.ele().energia = 100;
		assertTrue(Rinha.ofensivo(k.rinha.escolherGolpeIA()), "com ela no chão, ataca");
	}

	@Test
	void alectarionPrimeiroEstudaDepoisJuntaParaOMaisForte() {
		final Cena c = new Cena("salambrasa", "alectarion");
		assertEquals("gc032o004", joga(c), "o Véu de Penas, contra quem ele ainda não conhece");
		assertEquals(1, c.ele().adaptado.get(Elemento.FOGO));
		c.ele().energia = 100;
		assertEquals("gc032o005", joga(c), "e aí a Oitava Volta");
	}

	@Test
	void indomadoLevaAtaquesDeVerdade() {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			for (int nivel : new int[] { 5, 12, 25, 50 }) {
				final List<Golpe> kit = Aprendizado.get().equipados(n, nivel);
				final long ataques = kit.stream().filter(Rinha::ofensivo).count();
				final String quem = "#" + n + " no nível " + nivel + ": " + kit.stream().map(Golpe::nome).toList();
				assertTrue(ataques >= (nivel == 50 ? 2 : nivel >= 12 ? 2 : 1), quem);
				assertEquals(kit.size(), kit.stream().map(Golpe::id).distinct().count(), quem);
				assertTrue(kit.size() <= 5, quem);
			}
	}

	@Test
	void axococoChamaAChuvaAntesDeTudo() {
		final Cena c = new Cena("cocorak", "axococo");
		assertEquals("G025", joga(c));
		assertTrue(c.rinha.campo.ativo("chuva"));
		assertNotEquals("G025", joga(c));
	}

	@Test
	void cocorakJuntaFolegoParaOGolpeMaisCaro() {
		final Cena c = new Cena("taturico", "cocorak");
		assertEquals("sepultamento_do_deserto", c.rinha.escolherGolpeIA().id());
		c.ele().energia = 40;
		assertEquals("concentracao", c.rinha.escolherGolpeIA().id());
	}

	@Test
	void cocorregoSeProtegeDoGolpeQueLevou() {
		final Cena c = new Cena("cocorak", "cocorrego");
		c.uso("G044");
		assertEquals("revide_das_mares", c.rinha.escolherGolpeIA().id());
		final Cena m = new Cena("pirococo", "cocorrego");
		m.uso("G007");
		assertEquals("G026", m.rinha.escolherGolpeIA().id());
	}

	@Test
	void carangocoRepeteAteVoceTrocar() {
		final Cena c = new Cena("cocorak+taturico", "carangoco");
		c.eu().acoesEmCampo = 1;
		final String primeiro = joga(c);
		c.ele().energia = 100;
		c.dado.valor = Cena.SEMPRE;
		assertEquals(primeiro, c.rinha.escolherGolpeIA().id());
		c.eu().acoesEmCampo = 0; // acabou de entrar: ele esquece e sorteia de novo
		assertNotEquals(primeiro, c.rinha.escolherGolpeIA().id());
	}

	@Test
	void sirenocoCantaAMelodiaInteira() {
		final Cena c = new Cena("cocorak", "sirenoco");
		for (int i = 0; i < 3; i++) {
			c.descansar();
			joga(c);
		}
		assertTrue(c.narrou("A melodia encantou"), "" + c.narracao);
	}

	@Test
	void renacocoSeCuraAbaixoDaMetade() {
		final Cena c = new Cena("cocorak", "renacoco");
		assertTrue(Rinha.ofensivo(c.rinha.escolherGolpeIA()));
		c.ele().hp = c.ele().hpMax * 2 / 5;
		final int antes = c.ele().hp;
		joga(c);
		assertTrue(c.ele().hp > antes);
	}

	@Test
	void renacocoTemTresChamasPorRinha() {
		final Cena c = new Cena("cocorak", "renacoco");
		c.ele().hp = c.ele().hpMax / 2;
		for (int i = 0; i < 3; i++) {
			final int antes = c.ele().hp;
			c.fimDaRodada();
			assertTrue(c.ele().hp > antes, "chama " + (i + 1));
		}
		final int fim = c.ele().hp;
		c.fimDaRodada();
		assertEquals(fim, c.ele().hp);
	}

	@Test
	void mestreTrocaQuandoEstaEmDesvantagem() {
		final Cena c = new Cena("cocorrego", "pirococo+esporoco"); // Água × Fogo, com uma Planta na reserva
		assertTrue(c.rinha.vantagem(c.deles.get(0)) < 0 && c.rinha.vantagem(c.deles.get(1)) > 0);
		assertEquals(-1, c.rinha.trocaDoMestre(), "só depois de agir uma vez");
		c.ele().acoesEmCampo = 1;
		c.ele().preso = 2;
		assertEquals(-1, c.rinha.trocaDoMestre(), "preso não troca");
		c.ele().preso = 0;
		c.deles.get(1).hp = 0;
		assertEquals(-1, c.rinha.trocaDoMestre(), "sem reserva viva");
		c.deles.get(1).hp = c.deles.get(1).hpMax;
		assertEquals(1, c.rinha.trocaDoMestre());

		final int vigor = c.deles.get(0).hp;
		final int ataque = c.eu().golpes.indexOf(c.eu().golpes.stream().filter(Rinha::ofensivo).findFirst().orElseThrow());
		c.rinha.acao(new RedeRinha.Acao("golpe", ataque, 1, -1, -1));
		assertEquals("esporoco", c.ele().id());
		assertEquals(vigor, c.deles.get(0).hp, "quem saiu não leva o golpe");
		assertTrue(c.ele().hp < c.ele().hpMax, "quem entrou leva");
		assertEquals(-1, c.rinha.trocaDoMestre(), "com vantagem, fica");
	}

	/** O duelista uiva antes de tudo; com a asa acordada, vem com o mais forte. */
	@Test
	void oVesperonUivaEDepoisBate() {
		final Cena c = new Cena("cocorak", "vesperon");
		final Combatente v = c.ele();
		assertEquals("gc041o004", c.rinha.escolherGolpeIA().id());
		v.asa = true;
		assertTrue(Rinha.ofensivo(c.rinha.escolherGolpeIA()));
	}

	@Test
	void trioDoMestreTemUmCoringaENaoRepeteGaleto() {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final List<Especie> todas = java.util.stream.IntStream.rangeClosed(1, d.totalEspecies()).mapToObj(d::especie).toList();
		for (Aprendizado.Mestre m : Aprendizado.get().mestres())
			for (int semente = 0; semente < 30; semente++) {
				final List<Especie> time = m.parceiros().isEmpty() ? todas : m.parceiros().stream().map(d::especie).toList();
				final List<Especie> trio = br.galetocraft.mestre.Mestres.trio(m, time, todas, net.minecraft.util.RandomSource.create(semente));
				final String quem = m.nome() + ": " + trio.stream().map(Especie::nome).toList();
				assertEquals(3, trio.stream().distinct().count(), quem);
				if (m.parceiros().isEmpty())
					continue;
				assertTrue(time.containsAll(trio.subList(0, 2)), quem);
				final Elemento meu = Elemento.deNome(m.elemento());
				assertFalse(trio.get(2).elementos().contains(meu), quem);
				assertTrue(java.util.Arrays.stream(Elemento.values()).anyMatch(x -> d.multiplicador(x, meu) > 1
						&& trio.get(2).elementos().stream().anyMatch(y -> d.multiplicador(y, x) > 1)), quem);
			}
	}

	@Test
	void indomadoSozinhoNaoTroca() {
		final Cena c = new Cena("cocorrego", "pirococo");
		c.ele().acoesEmCampo = 1;
		assertEquals(-1, c.rinha.trocaDoMestre());
	}

	@Test
	void vitoriaDaTemperaAQuemLutou() {
		final Cena c = new Cena("cocorrego+taturico", "pirococo+cocorak");
		final Atributo a = c.deles.get(0).especie.maiorAtributo(), b = c.deles.get(1).especie.maiorAtributo();
		assertEquals(Atributo.ATAQUE_MAGICO, a);
		final int antes = c.eu().individuo.tempera(a);
		final String aviso = c.rinha.darTempera(c.rinha.advs);
		assertTrue(aviso.contains("+10 em Ataque Mágico"), aviso);
		assertEquals(antes + 10, c.eu().individuo.tempera(a));
		assertEquals(10, c.eu().individuo.tempera(b));
		assertEquals(0, c.meus.get(1).individuo.tempera(b), "quem ficou na reserva não ganha");
		for (int i = 0; i < 20; i++)
			c.rinha.darTempera(c.rinha.advs);
		assertEquals(Individuo.TEMPERA_MAXIMA, c.eu().individuo.tempera(a));
		assertNull(c.rinha.darTempera(c.rinha.advs), "no máximo, não há aviso");
	}
}
