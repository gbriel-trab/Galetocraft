package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.ItemDeRinha.Uso;
import br.galetocraft.itens.Numeros;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/** Comida, marmita e adereço no motor de verdade: o que cada um faz, quantas vezes, e onde não vale. */
class AgradosTest {
	private static final String GOLPE = "garra_afiada";

	/** Uma Rinha em que o outro lado só descansa: a conta da rodada é só a do jogador. Na mochila, duas de cada comida. */
	private static Cena calma(String meus, String deles, ItemDeRinha... agrados) {
		final Cena c = new Cena(meus, deles, agrados);
		c.rinha.escolhaAdv = r -> Cena.golpe("concentracao");
		for (ItemDeRinha i : ItemDeRinha.values())
			if (i.uso == Uso.COMIDA)
				c.rinha.despensa.put(i, 2);
		return c;
	}

	private static void dar(Cena c, ItemDeRinha comida) {
		c.rinha.acao(new RedeRinha.Acao("item", comida.ordinal(), 0, 0, -1));
	}

	private static void golpear(Cena c) {
		c.rinha.acao(new RedeRinha.Acao("golpe", c.eu().golpes.indexOf(c.eu().golpes.stream().filter(g -> Rinha.ofensivo(g) && c.eu().podeUsar(g)
				&& c.rinha.prioridade(g, c.ele()) == 0).findFirst().orElseThrow()), 0, 0, -1));
	}

	private static void trocar(Cena c, int quem) {
		c.rinha.acao(new RedeRinha.Acao("troca", quem, 0, 0, -1));
	}

	/** A comida foi recusada: a rodada é a mesma, a mochila também, e o motivo é este. */
	private static void naoDa(Cena c, ItemDeRinha comida, String porque) {
		assertEquals("rinha.item.nao." + porque, c.rinha.comidaBloqueada(comida));
		final int turno = c.rinha.turno(), tinha = c.rinha.despensa.get(comida);
		dar(c, comida);
		assertEquals(turno, c.rinha.turno(), "gastou a vez");
		assertEquals(tinha, c.rinha.despensa.get(comida), "gastou a comida");
	}

	// ------------------------------------------------------------------ comida

	@Test
	void aBroaDevolveMetadeDoVigorEGastaAVez() {
		final Cena c = calma("taturico", "axococo");
		c.eu().hp = Cena.pct(c.eu(), 30);
		final int turno = c.rinha.turno(), antes = c.eu().hp;
		dar(c, ItemDeRinha.BROA_DE_FUBA);
		assertEquals(antes + Cena.pct(c.eu(), Numeros.BROA_VIGOR), c.eu().hp);
		assertEquals(turno + 1, c.rinha.turno());
		assertEquals(1, c.rinha.despensa.get(ItemDeRinha.BROA_DE_FUBA));
	}

	@Test
	void oCaldoEncheOFolegoSemGastarAVez() {
		final Cena c = calma("taturico", "axococo");
		c.eu().energia = 5;
		c.ele().energia = 50;
		final int turno = c.rinha.turno();
		dar(c, ItemDeRinha.CALDO_DE_CANA);
		assertEquals(100, c.eu().energia);
		assertEquals(turno, c.rinha.turno(), "a rodada é a mesma");
		assertEquals(50, c.ele().energia, "o outro lado nem se mexeu");
		golpear(c);
		assertEquals(turno + 1, c.rinha.turno(), "e ele ainda golpeia");
	}

	@Test
	void oChaLivraCuraEProtege() {
		final Cena c = calma("taturico", "axococo");
		c.eu().estado = "Tontura";
		c.eu().hp = Cena.pct(c.eu(), 40);
		final int antes = c.eu().hp;
		dar(c, ItemDeRinha.CHA_DE_BOLDO);
		assertNull(c.eu().estado);
		assertEquals(antes + Cena.pct(c.eu(), Numeros.CHA_VIGOR), c.eu().hp);
		for (int rodada = 1; rodada <= Numeros.CHA_RODADAS; rodada++) {
			c.usa("G013"); // Chamusca garantida
			assertNull(c.eu().estado, "rodada " + rodada);
			c.fimDaRodada();
		}
		c.usa("G013");
		assertEquals("Queimadura", c.eu().estado, "passou o efeito do Chá");
	}

	@Test
	void duasComidasPorRinhaENuncaIguais() {
		final Cena c = calma("taturico", "axococo");
		c.eu().hp = 1;
		c.eu().energia = 0;
		dar(c, ItemDeRinha.BROA_DE_FUBA);
		naoDa(c, ItemDeRinha.BROA_DE_FUBA, "repete");
		dar(c, ItemDeRinha.CALDO_DE_CANA);
		c.eu().estado = "Tontura";
		naoDa(c, ItemDeRinha.CHA_DE_BOLDO, "limite");
	}

	@Test
	void quemNaoPrecisaNaoGasta() {
		final Cena c = calma("taturico", "axococo");
		naoDa(c, ItemDeRinha.BROA_DE_FUBA, "vigor");
		naoDa(c, ItemDeRinha.CALDO_DE_CANA, "folego");
		assertNull(c.rinha.comidaBloqueada(ItemDeRinha.CHA_DE_BOLDO), "o Chá protege até quem está inteiro");
		final Modificador m = new Modificador("teste", "teste");
		m.imuneEstado = "*";
		m.rodadas = 5;
		c.eu().mods.add(m);
		naoDa(c, ItemDeRinha.CHA_DE_BOLDO, "protegido");
		m.semCura = true;
		c.eu().hp = 1;
		naoDa(c, ItemDeRinha.BROA_DE_FUBA, "cura");
		c.rinha.despensa.put(ItemDeRinha.CHA_DE_BOLDO, 0);
		naoDa(c, ItemDeRinha.CHA_DE_BOLDO, "tem");
	}

	/** Um pedido torto (outro item, um número que não existe) ou na hora de escolher quem entra não faz nada. */
	@Test
	void pedidoTortoNaoDaDeComer() {
		final Cena c = calma("taturico+cocorrego", "axococo", ItemDeRinha.GUIZO);
		final int turno = c.rinha.turno();
		for (int indice : new int[] { -1, ItemDeRinha.GUIZO.ordinal(), 99 })
			c.rinha.acao(new RedeRinha.Acao("item", indice, 0, 0, -1));
		assertEquals(turno, c.rinha.turno());
		c.eu().hp = 1;
		c.rinha.escolhaAdv = r -> Cena.golpe(GOLPE);
		golpear(c);
		assertTrue(c.rinha.trocaObrigatoria());
		dar(c, ItemDeRinha.CHA_DE_BOLDO);
		assertTrue(c.rinha.trocaObrigatoria());
		assertEquals(2, c.rinha.despensa.get(ItemDeRinha.CHA_DE_BOLDO));
	}

	/** Voltar ao topo com a Broa não é volta por cima, nem sobra de Vigor. */
	@Test
	void oVigorDaComidaNaoViraFacanha() {
		final Cena c = calma("taturico", "axococo+axococo");
		c.eu().hp = Cena.pct(c.eu(), Math.round((float) Feitos.VIRADA_DE * 100) - 2);
		c.rinha.feitos.olhar(c.meus);
		dar(c, ItemDeRinha.BROA_DE_FUBA);
		c.rinha.feitos.olhar(c.meus);
		assertFalse(c.rinha.feitos.fatos(c.rinha).contains(EventosRinha.Fato.FOLGADO));
		c.ele().hp = 1;
		c.eu().energia = 100;
		c.uso(GOLPE);
		assertFalse(c.rinha.feitos.de(c.eu(), c.meus, true, false).contains(Facanha.VOLTA_POR_CIMA));
		c.eu().hp = c.eu().hpMax; // o resto ele recuperou sozinho
		assertTrue(c.rinha.feitos.de(c.eu(), c.meus, true, false).contains(Facanha.VOLTA_POR_CIMA));
		assertEquals(Cena.pct(c.eu(), Numeros.BROA_VIGOR), c.eu().vigorDeComida);
	}

	// ------------------------------------------------------------------ marmita

	@Test
	void cadaUmComeAMarmitaQuandoEntraEmCampo() {
		final int cheio = Cena.galeto("taturico").hpMax, oOutro = Cena.galeto("cocorrego").hpMax;
		final Cena c = calma("taturico+cocorrego", "axococo", ItemDeRinha.ANGU_REFORCADO, ItemDeRinha.ANGU_REFORCADO);
		assertTrue(c.eu().comeu);
		assertEquals(Math.round(cheio * (1 + Numeros.ANGU_VIGOR / 100f)), c.eu().hpMax);
		assertEquals(c.eu().hpMax, c.eu().hp);
		assertFalse(c.meus.get(1).comeu, "o da reserva ainda não entrou");
		assertEquals(oOutro, c.meus.get(1).hpMax);
		trocar(c, 1);
		assertTrue(c.eu().comeu);
		assertEquals(Math.round(oOutro * (1 + Numeros.ANGU_VIGOR / 100f)), c.eu().hpMax);
		final int maximo = c.meus.get(0).hpMax;
		trocar(c, 0);
		assertEquals(maximo, c.eu().hpMax, "voltar não come de novo");
	}

	@Test
	void aPimentaArdeSoNoPrimeiroAcerto() {
		final int normal = new Cena("taturico", "axococo").uso(GOLPE);
		final Cena c = new Cena("taturico", "axococo", ItemDeRinha.PIMENTA_MALAGUETA);
		c.dado.valor = Cena.SEMPRE;
		assertEquals(0, c.uso(GOLPE), "esquivou");
		assertEquals(1, Agrados.restam(c.eu()), "errar não gasta a Pimenta");
		c.dado.valor = Cena.NUNCA;
		c.descansar();
		assertEquals(normal * (1 + Numeros.PIMENTA_DANO / 100.0), c.uso(GOLPE), 1);
		assertEquals(0, Agrados.restam(c.eu()));
		c.descansar();
		assertEquals(normal, c.uso(GOLPE));
	}

	@Test
	void aRapaduraDaMaisFolegoPorRodada() {
		for (ItemDeRinha i : new ItemDeRinha[] { null, ItemDeRinha.RAPADURA }) {
			final Cena c = new Cena("taturico", "axococo", i);
			c.eu().energia = 10;
			c.fimDaRodada();
			assertEquals(10 + (i == null ? Regras.ENERGIA_REGEN : Numeros.RAPADURA_FOLEGO), c.eu().energia);
		}
	}

	// ------------------------------------------------------------------ adereço

	/** Contra um mais rápido: enquanto o Guizo toca, o meu derruba o outro antes de apanhar. */
	@Test
	void oGuizoFazOsPrimeirosAtaquesSairemNaFrente() {
		final Cena c = new Cena("taturico", "faiscoco+faiscoco+faiscoco+faiscoco+faiscoco", ItemDeRinha.GUIZO);
		c.rinha.escolhaAdv = r -> Cena.golpe(GOLPE);
		for (int ataque = 1; ataque <= Numeros.GUIZO_ATAQUES + 1; ataque++) {
			c.descansar();
			c.ele().hp = 1;
			c.rinha.torcida(false).empurrar(-Torcida.PONTA); // embalado, ele também sairia na frente
			assertTrue(c.ele().atrEfetivo(Atributo.VELOCIDADE) > c.eu().atrEfetivo(Atributo.VELOCIDADE), "ele é o mais rápido");
			c.narracao.clear();
			golpear(c);
			final boolean naFrente = ataque <= Numeros.GUIZO_ATAQUES;
			assertEquals(naFrente, c.eu().hp == c.eu().hpMax, "ataque " + ataque);
			assertEquals(naFrente, c.narrou("Guizo"), "ataque " + ataque);
		}
	}

	/** Quem já sairia na frente não ouve o Guizo, mas ele conta do mesmo jeito. */
	@Test
	void oGuizoSoTocaQuandoFazDiferenca() {
		final Cena c = new Cena("faiscoco", "taturico+taturico", ItemDeRinha.GUIZO);
		c.rinha.escolhaAdv = r -> Cena.golpe(GOLPE);
		golpear(c);
		assertFalse(c.narrou("Guizo"));
		assertEquals(Numeros.GUIZO_ATAQUES - 1, Agrados.restam(c.eu()));
	}

	@Test
	void oChapeuAmorteceSoOPrimeiroGolpe() {
		final int normal = new Cena("taturico", "axococo").usa(GOLPE);
		final Cena c = new Cena("taturico", "axococo", ItemDeRinha.CHAPEU_DE_PALHA);
		assertEquals(normal * (1 + Numeros.CHAPEU_DANO / 100.0), c.usa(GOLPE), 1);
		c.descansar();
		assertEquals(normal, c.usa(GOLPE));
	}

	/** COMBATE.md: o Guizo conta o ataque "mesmo que erre", e o Chapéu amortece "o primeiro golpe que acertar nele". */
	@Test
	void errarGastaOGuizoEPoupaOChapeu() {
		final Cena guizo = new Cena("taturico", "axococo", ItemDeRinha.GUIZO), chapeu = new Cena("taturico", "axococo", ItemDeRinha.CHAPEU_DE_PALHA);
		guizo.dado.valor = chapeu.dado.valor = Cena.SEMPRE;
		assertEquals(List.of(0, 0), List.of(guizo.uso(GOLPE), chapeu.usa(GOLPE)), "os dois esquivaram");
		assertEquals(List.of(Numeros.GUIZO_ATAQUES - 1, 1), List.of(Agrados.restam(guizo.eu()), Agrados.restam(chapeu.eu())), "quantas vezes ainda valem");
	}

	@Test
	void oLencoBarraOPrimeiroEstado() {
		final Cena c = new Cena("taturico", "axococo", ItemDeRinha.LENCO_NO_PESCOCO);
		c.usa("G013");
		assertNull(c.eu().estado);
		assertTrue(c.narrou("Lenço"));
		c.descansar();
		c.usa("G129");
		assertEquals("Tontura", c.eu().estado, "só o primeiro");
	}

	@Test
	void aBotinaCorrePulaArmadilhaENaoFicaPresa() {
		final int normal = Cena.galeto("taturico").atrEfetivo(Atributo.VELOCIDADE);
		final Cena c = new Cena("taturico", "axococo", ItemDeRinha.BOTINA);
		assertEquals(normal * (1 + Numeros.BOTINA_AGILIDADE / 100.0), c.eu().atrEfetivo(Atributo.VELOCIDADE), 1);
		c.usa("G055"); // Ninho de Pedregulhos
		c.descansar();
		c.uso(GOLPE);
		assertEquals(c.eu().hpMax, c.eu().hp, "passou por cima");
		assertTrue(c.narrou("Botina"));
		c.usa("G137"); // Lama de Passagem
		assertEquals(0, c.eu().preso);
	}

	@Test
	void aMatracaChamaATorcidaUmaVezPorLado() {
		final Cena c = calma("taturico+cocorrego", "axococo", ItemDeRinha.MATRACA, ItemDeRinha.MATRACA);
		assertEquals(Numeros.MATRACA_TORCIDA, c.rinha.torcida(true).valor());
		assertEquals(0, Agrados.restam(c.meus.get(1)), "a do outro já ficou para a próxima Rinha");
		final int antes = c.rinha.torcida(true).valor();
		trocar(c, 1);
		assertTrue(c.rinha.torcida(true).valor() < antes + Numeros.MATRACA_TORCIDA);
		// na reserva, ela toca quando ele entra
		final Cena d = calma("taturico+cocorrego", "axococo", null, ItemDeRinha.MATRACA);
		assertEquals(0, d.rinha.torcida(true).valor());
		trocar(d, 1);
		assertTrue(d.rinha.torcida(true).valor() >= Numeros.MATRACA_TORCIDA);
	}

	@Test
	void comATorcidaCheiaAMatracaEspera() {
		final Cena c = new Cena("taturico", "axococo");
		c.eu().agrado = ItemDeRinha.MATRACA;
		final SuportesTest.Teste t = new SuportesTest.Teste();
		assertEquals(0, Agrados.matraca(c.eu(), c.meus, Torcida.PONTA, t));
		assertEquals(1, Agrados.restam(c.eu()));
		assertEquals(20, Agrados.matraca(c.eu(), c.meus, Torcida.PONTA - 20, t), "nunca passa da ponta");
	}

	// ------------------------------------------------------------------ onde vale

	@Test
	void ondeOsAgradosValem() {
		assertTrue(Agrados.valem(null), "no mato e contra o rival");
		assertEquals(List.of(Desafio.Tipo.TREINO, Desafio.Tipo.GALISTA, Desafio.Tipo.REVANCHE, Desafio.Tipo.DONO, Desafio.Tipo.CHEFAO, Desafio.Tipo.MUTIRAO,
				Desafio.Tipo.INSONE, Desafio.Tipo.RUINA, Desafio.Tipo.APRENDIZ, Desafio.Tipo.CASA, Desafio.Tipo.TRIO),
				Arrays.stream(Desafio.Tipo.values()).filter(t -> Agrados.valem(new Desafio(t, "Zeca", "Zeca", List.of(guardado(null))))).toList(),
				"escada, espantalho, Noite, Copa e o velho do Fim são só galeto contra galeto");
	}

	/** O que o galeto do outro lado leva fica guardado: só a Rinha entrega o agrado, e só a quem é do jogador. */
	@Test
	void oAdversarioNuncaUsaItem() {
		final Guardado g = guardado(ItemDeRinha.GUIZO);
		assertEquals(ItemDeRinha.GUIZO, g.leva());
		assertNull(new Combatente(DadosGaletocraft.get().especie(g.especie()), g.individuo(), g).agrado);
	}

	private static Guardado guardado(@Nullable ItemDeRinha leva) {
		return new Guardado(UUID.randomUUID(), "taturico", Cena.galeto("taturico").individuo).comAgrado(leva);
	}

	/** Todo item da Rinha tem nome e dica nas duas línguas. */
	@Test
	void todosTemTexto() {
		for (var l : Lingua.values())
			for (ItemDeRinha i : ItemDeRinha.values()) {
				final var textos = l.textos();
				assertNotNull(textos.get("item.galetocraft." + i.id), i.id);
				assertNotNull(textos.get("item.galetocraft." + i.id + ".dica"), i.id);
				assertFalse(i.nome(l).equals(i.id));
			}
	}

	@Test
	void oLacoSoAjudaCaipira() {
		for (String quem : List.of("taturico", "faiscoco")) { // um Caipira e um Raçudo
			final Combatente sem = new Cena(quem, "castoroco").eu(), com = new Cena(quem, "castoroco", ItemDeRinha.LACO_DO_NINHO).eu();
			for (Atributo a : Atributo.values()) {
				final boolean ajuda = quem.equals("taturico") && a != Atributo.HP && a != Atributo.VELOCIDADE;
				assertEquals(sem.atrEfetivo(a) * (ajuda ? 1.3 : 1), com.atrEfetivo(a), 1, quem + " " + a);
			}
		}
	}
}
