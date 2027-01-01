package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.texto.Textos.Lingua;
import org.jspecify.annotations.Nullable;

/** Os trinta itens de combate que se acham pelo mundo: uma regra para cada um, com o número que está escrito nele. */
class ItensDeCombateTest {
	/** Taturico é de Terra e Axococó é de Água: Planta é forte no Axococó, Água é forte no Taturico e Fogo é fraco nos dois. */
	private static final String MEU = "taturico+cocorrego", DELE = "axococo+axococo", COMUM = "garra_afiada", FORTE = "G029", MOLHA = "G015", FRACO = "G001", MAGICO = "G092";

	/** Uma Rinha em que o outro lado só descansa, com duas unidades de cada item de usar. */
	private static Cena cena(@Nullable ItemDeRinha... leva) {
		final Cena c = new Cena(MEU, DELE, leva);
		c.rinha.escolhaAdv = r -> Cena.golpe("concentracao");
		for (ItemDeRinha i : ItemDeRinha.values())
			if (i.uso == ItemDeRinha.Uso.COMIDA)
				c.rinha.despensa.put(i, 2);
		return c;
	}

	private static void acao(Cena c, String tipo, int indice, int banco) {
		c.rinha.acao(new RedeRinha.Acao(tipo, indice, 0, banco, -1));
	}

	private static void usar(Cena c, ItemDeRinha i) {
		usar(c, i, -1);
	}

	private static void usar(Cena c, ItemDeRinha i, int banco) {
		assertNull(c.rinha.comidaBloqueada(i), i.id);
		acao(c, "item", i.ordinal(), banco);
		assertEquals(1, c.rinha.despensa.get(i), i.id + " gasta");
	}

	private static void naoUsa(Cena c, ItemDeRinha i, String porque) {
		assertEquals("rinha.item.nao." + porque, c.rinha.comidaBloqueada(i));
		final int rodada = c.rinha.turno(), tinha = c.rinha.despensa.get(i);
		acao(c, "item", i.ordinal(), 1);
		assertEquals(List.of(rodada, tinha), List.of(c.rinha.turno(), c.rinha.despensa.get(i)), i.id + " não gasta nada");
	}

	private static void golpear(Cena c) {
		acao(c, "golpe", c.eu().golpes.indexOf(c.eu().golpes.stream().filter(g -> Rinha.ofensivo(g) && c.eu().podeUsar(g)
				&& c.rinha.prioridade(g, c.ele()) == 0).findFirst().orElseThrow()), -1);
	}

	private static int dano(@Nullable ItemDeRinha leva, String golpe) {
		return cena(leva).uso(golpe);
	}

	private static double mais(int porcento) {
		return 1 + porcento / 100.0;
	}

	// ------------------------------------------------------------------ para carregar

	@Test
	void oCantilBebeSozinhoUmaVez() {
		final Cena c = cena(ItemDeRinha.CANTIL);
		c.eu().hp = Cena.pct(c.eu(), 26);
		c.usa("G085");
		final int depois = c.eu().hp;
		assertTrue(depois > Cena.pct(c.eu(), Numeros.CANTIL_VIGOR), "caiu para menos de um quarto e bebeu: " + depois);
		assertTrue(c.narrou("Cantil"));
		assertEquals(0, Agrados.restam(c.eu()));
		c.eu().hp = Cena.pct(c.eu(), 20);
		c.fimDaRodada();
		assertEquals(Cena.pct(c.eu(), 20), c.eu().hp, "só uma vez por Rinha");
	}

	@Test
	void oCantilEsperaEnquantoHaVigor() {
		final Cena c = cena(ItemDeRinha.CANTIL);
		c.eu().hp = Cena.pct(c.eu(), 30);
		c.fimDaRodada();
		assertEquals(Cena.pct(c.eu(), 30), c.eu().hp);
		assertEquals(1, Agrados.restam(c.eu()));
	}

	/** Com a asa do Vésperon acordada nenhuma cura funciona: o item que cura não se gasta nem diz que curou. */
	@Test
	void comAAsaAcordadaNadaSeGastaParaCurar() {
		for (ItemDeRinha i : new ItemDeRinha[] { ItemDeRinha.CANTIL, ItemDeRinha.CHIFRE_DE_BANQUETE, ItemDeRinha.CUIA }) {
			final Cena c = new Cena("vesperon", DELE, i);
			c.rinha.escolhaAdv = r -> Cena.golpe("concentracao");
			c.rinha.despensa.put(ItemDeRinha.BROA_DE_FUBA, 2);
			c.eu().asa = true;
			c.eu().hp = Cena.pct(c.eu(), 20);
			final int antes = c.eu().hp;
			c.fimDaRodada();
			c.uso("concentracao");
			c.ele().hp = 1;
			c.uso(COMUM);
			assertEquals(antes, c.eu().hp, i.id);
			assertFalse(c.ele().vivo() && c.ele().hp == 1, "o ataque valeu");
			if (i == ItemDeRinha.CANTIL)
				assertEquals(1, Agrados.restam(c.eu()), "o gole fica para depois");
			assertEquals("rinha.item.nao.cura", c.rinha.comidaBloqueada(ItemDeRinha.BROA_DE_FUBA));
		}
	}

	@Test
	void oTaikoBateForteNoTerceiro() {
		final int normal = dano(null, COMUM);
		final Cena c = cena(ItemDeRinha.TAIKO);
		for (int ataque = 1; ataque <= 6; ataque++) {
			c.descansar();
			assertEquals(ataque % Numeros.TAIKO_CADA == 0, Agrados.armado(c.eu()), "a figura pulsa antes da batida forte");
			assertEquals(normal * (ataque % Numeros.TAIKO_CADA == 0 ? mais(Numeros.TAIKO_DANO) : 1), c.uso(COMUM), 1, "ataque " + ataque);
		}
	}

	@Test
	void oEspelhoDevolveOEstado() {
		final Cena c = cena(ItemDeRinha.ESPELHO_DE_OBSIDIANA);
		c.usa("G129");
		assertEquals(List.of("Tontura", "Tontura"), List.of(c.eu().estado, c.ele().estado));
		final Cena sem = cena();
		sem.usa("G129");
		assertNull(sem.ele().estado);
		// quem se queima sozinho não tem a quem devolver
		final Cena culpa = cena(ItemDeRinha.ESPELHO_DE_OBSIDIANA);
		culpa.eu().hp = 1;
		culpa.uso("gc019a015"); // Descanso na Brasa: ele mesmo fica com Chamusca
		assertEquals("Queimadura", culpa.eu().estado);
		assertNull(culpa.ele().estado);
	}

	@Test
	void oChifreDevolveVigorAQuemDerruba() {
		for (ItemDeRinha i : new ItemDeRinha[] { null, ItemDeRinha.CHIFRE_DE_BANQUETE }) {
			final Cena c = cena(i);
			c.eu().hp = Cena.pct(c.eu(), 40);
			c.ele().hp = 1;
			golpear(c);
			assertEquals(c.deles.get(1), c.ele(), "o primeiro caiu");
			assertEquals(Cena.pct(c.eu(), 40) + (i == null ? 0 : c.eu().hpMax * Numeros.CHIFRE_VIGOR / 100.0), c.eu().hp, 1);
		}
	}

	@Test
	void osAntolhosPrendemNoPrimeiroGolpe() {
		assertEquals(dano(null, COMUM) * mais(Numeros.ANTOLHOS_DANO), dano(ItemDeRinha.ANTOLHOS, COMUM), 1);
		final Cena c = cena(ItemDeRinha.ANTOLHOS);
		assertNull(Agrados.naoDeixa(Lingua.PT, c.eu(), Cena.golpe(FORTE)), "ainda pode escolher");
		c.uso(COMUM);
		assertNull(Agrados.naoDeixa(Lingua.PT, c.eu(), Cena.golpe(COMUM)));
		assertNotNull(Agrados.naoDeixa(Lingua.PT, c.eu(), Cena.golpe(FORTE)));
		assertNotNull(Agrados.naoDeixa(Lingua.PT, c.eu(), Cena.golpe("G011")));
		acao(c, "troca", 1, -1);
		acao(c, "troca", 0, -1);
		assertNull(Agrados.naoDeixa(Lingua.PT, c.eu(), Cena.golpe(FORTE)), "saiu de campo: escolhe de novo");
		final Cena descanso = cena(ItemDeRinha.ANTOLHOS);
		descanso.uso("concentracao");
		assertNull(descanso.eu().soEste, "Concentração não conta como o golpe escolhido");
	}

	@Test
	void oPonchoProtegeESoAtaca() {
		assertEquals(cena().usa(COMUM) * mais(Numeros.PONCHO_DANO), cena(ItemDeRinha.PONCHO).usa(COMUM), 1);
		final Cena c = cena(ItemDeRinha.PONCHO);
		assertNotNull(Agrados.naoDeixa(Lingua.PT, c.eu(), Cena.golpe("G055")));
		assertNull(Agrados.naoDeixa(Lingua.PT, c.eu(), Cena.golpe(COMUM)));
	}

	@Test
	void aAmpulhetaDobraOClima() {
		for (ItemDeRinha i : new ItemDeRinha[] { null, ItemDeRinha.AMPULHETA }) {
			final Cena c = cena(i);
			c.uso("G025"); // Chuva
			int rodadas = 0;
			while (c.rinha.campo.ativo("chuva") && rodadas < 50) {
				c.fimDaRodada();
				c.descansar();
				rodadas++;
			}
			assertEquals(i == null ? Numeros.AMPULHETA_RODADAS / 2 : Numeros.AMPULHETA_RODADAS, rodadas);
		}
		// santuário não é clima
		final Cena c = cena(ItemDeRinha.AMPULHETA);
		c.uso("G039");
		assertFalse(c.narrou("Ampulheta"));
	}

	@Test
	void aSombrinhaAbrigaDoClima() {
		// na Chuva, golpe de Fogo sai fraco e golpe de Água sai forte
		final int seco = dano(null, FRACO), molhado, guardado;
		Cena c = cena();
		c.uso("G025");
		molhado = c.uso(FRACO);
		c = cena(ItemDeRinha.SOMBRINHA);
		c.uso("G025");
		guardado = c.uso(FRACO);
		assertTrue(molhado < seco, molhado + " < " + seco);
		assertEquals(seco, guardado);
		final int agua = cena().usa("G015");
		c = cena(ItemDeRinha.SOMBRINHA);
		c.usa("G025");
		assertEquals(agua, c.usa("G015"), "a Chuva não ajuda quem bate nele");
		// nem Areia, Nevasca e Ventania; só o Ensolarado passa pelo papel
		for (String clima : List.of("chuva", "tempestade_areia", "nevasca", "ventania"))
			assertTrue(Agrados.abrigado(c.ele(), c.eu(), clima, 0.25) && Agrados.abrigado(c.eu(), c.ele(), clima, -0.25), clima);
		assertFalse(Agrados.abrigado(c.ele(), c.eu(), "ensolarado", 0.25));
		assertFalse(Agrados.abrigado(c.ele(), c.eu(), "santuario_raizes", 0.25), "santuário não é clima");
		assertFalse(Agrados.abrigado(c.eu(), c.ele(), "chuva", 0.25), "o que ajuda os golpes dele continua ajudando");
	}

	@Test
	void aLunetaMostraOGolpeEEleNaoMudaDeIdeia() {
		final Cena c = cena(ItemDeRinha.LUNETA);
		c.rinha.escolhaAdv = null;
		c.eu().hpMax = c.ele().hpMax = 9999; // para ninguém cair no meio
		for (int rodada = 0; rodada < 8; rodada++) {
			c.descansar();
			c.dado.valor = rodada % 2 == 0 ? Cena.SEMPRE : Cena.NUNCA;
			final Golpe g = c.rinha.escolhaDele().golpe();
			c.dado.valor = rodada % 2 == 0 ? 0.6 : 0.3;
			c.ele().ultimoGolpe = null;
			golpear(c);
			assertEquals(g.id(), c.ele().ultimoGolpe, "rodada " + rodada + ": " + c.narracao);
		}
		assertTrue(Agrados.espia(c.eu()));
		assertFalse(Agrados.espia(cena().eu()), "sem a Luneta, ninguém sabe");
	}

	@Test
	void comOsOculosNinguemEsquiva() {
		for (ItemDeRinha i : new ItemDeRinha[] { null, ItemDeRinha.OCULOS_DE_AVIADOR }) {
			final Cena c = cena(i);
			c.dado.valor = Cena.SEMPRE;
			assertEquals(i != null, c.uso(COMUM) > 0);
		}
	}

	@Test
	void oDominoEmpurraASobra() {
		for (ItemDeRinha i : new ItemDeRinha[] { null, ItemDeRinha.DOMINO }) {
			final Cena c = cena(i);
			c.ele().hp = 1;
			c.uso(COMUM);
			c.fimDaRodada();
			assertEquals(c.deles.get(1), c.ele());
			assertEquals(i == null ? 0 : dano(i, COMUM) - 1, c.ele().hpMax - c.ele().hp, "tudo o que passou do Vigor do primeiro");
		}
	}

	/** Se a sobra derruba também o segundo, o resto ainda vai para o terceiro. */
	@Test
	void oDominoDerrubaEmFila() {
		final Cena c = new Cena("taturico", "axococo+axococo+axococo", ItemDeRinha.DOMINO);
		c.rinha.escolhaAdv = r -> Cena.golpe("concentracao");
		c.deles.get(0).hp = c.deles.get(1).hp = 1;
		golpear(c);
		assertFalse(c.deles.get(1).vivo());
		assertEquals(c.deles.get(2), c.ele());
		assertTrue(c.ele().hp < c.ele().hpMax);
	}

	@Test
	void oBumerangueVaiEVolta() {
		final int normal = dano(null, COMUM);
		final Cena c = cena(ItemDeRinha.BUMERANGUE);
		assertTrue(Agrados.armado(c.eu()));
		assertEquals(normal * (1 + Regras.FRACAO_SEGUNDO_GOLPE), c.uso(COMUM), 1);
		c.descansar();
		assertEquals(normal, c.uso(COMUM), "só o primeiro depois de entrar");
		acao(c, "troca", 1, -1);
		acao(c, "troca", 0, -1);
		c.descansar();
		assertTrue(Agrados.armado(c.eu()), "entrou de novo: vale de novo");
	}

	@Test
	void aMascaraDisfarcaUmaVez() {
		final Cena sem = cena(), c = cena(ItemDeRinha.MASCARA_DE_BAILE);
		final int forte = sem.usa(MOLHA);
		c.usa(COMUM);
		assertEquals(1, Agrados.restam(c.eu()), "golpe comum não gasta a Máscara");
		c.descansar();
		assertEquals(forte / 2.0, c.usa(MOLHA), 1);
		assertTrue(c.narrou("Máscara"));
		c.descansar();
		assertEquals(forte, c.usa(MOLHA));
	}

	@Test
	void aCaixinhaPassaOEmbalo() {
		final Cena c = cena(ItemDeRinha.CAIXINHA_DE_MUSICA);
		c.eu().hp = 1;
		c.rinha.escolhaAdv = r -> Cena.golpe(COMUM);
		golpear(c);
		assertTrue(c.rinha.trocaObrigatoria());
		acao(c, "troca", 1, -1);
		assertEquals(c.meus.get(1), c.eu());
		assertTrue(c.eu().musica);
		final int torcida = c.rinha.torcida(true).valor();
		c.narracao.clear();
		c.rinha.escolhaAdv = r -> Cena.golpe("concentracao");
		golpear(c);
		assertTrue(c.narrou("Embalo") || c.narrou("EMBALO"), "" + c.narracao);
		assertFalse(c.eu().musica, "vale para um ataque");
		assertTrue(c.rinha.torcida(true).valor() >= torcida, "e não gasta a Torcida");
	}

	@Test
	void asBombinhasEstouramEmQuemDerrubou() {
		final Cena c = cena(ItemDeRinha.BOMBINHAS);
		c.eu().hp = 1;
		c.rinha.escolhaAdv = r -> Cena.golpe(COMUM);
		c.usa(COMUM);
		assertFalse(c.eu().vivo());
		c.fimDaRodada();
		assertEquals(c.ele().hpMax - Cena.pct(c.ele(), Numeros.BOMBINHAS_VIGOR), c.ele().hp);
		assertTrue(c.rinha.trocaObrigatoria());
		assertEquals(1, c.narracao.stream().filter(n -> n.contains("Taturico") && n.contains("não pode mais lutar")).count(), "a queda é contada uma vez: " + c.narracao);
	}

	/** Os dois caem juntos no estouro: o próximo dele entra, e o meu ainda escolhe quem vai. */
	@Test
	void asBombinhasPodemLevarOsDois() {
		final Cena c = cena(ItemDeRinha.BOMBINHAS);
		c.eu().hp = c.ele().hp = 1;
		c.usa(COMUM);
		c.fimDaRodada();
		assertEquals(c.deles.get(1), c.ele());
		assertTrue(c.ele().vivo());
		assertTrue(c.rinha.trocaObrigatoria());
	}

	@Test
	void oGongoAssustaACadaEntrada() {
		final Cena c = cena(null, ItemDeRinha.GONGO);
		c.ele().energia = 60;
		c.rinha.escolhaAdv = r -> Cena.golpe("G085"); // de graça
		acao(c, "troca", 1, -1);
		assertEquals(60 + Numeros.GONGO_FOLEGO + Regras.ENERGIA_REGEN, c.ele().energia);
		assertTrue(c.narrou("GONG"));
	}

	@Test
	void oCataventoTrocaDeGraca() {
		final Cena c = cena(null, ItemDeRinha.CATAVENTO);
		final int rodada = c.rinha.turno();
		acao(c, "troca", 1, -1);
		assertEquals(c.meus.get(1), c.eu());
		assertEquals(rodada, c.rinha.turno(), "a rodada é a mesma");
		golpear(c);
		assertEquals(rodada + 1, c.rinha.turno());
		acao(c, "troca", 0, -1);
		assertEquals(rodada + 2, c.rinha.turno(), "quem não leva troca como sempre");
		acao(c, "troca", 1, -1);
		assertEquals(rodada + 3, c.rinha.turno(), "só uma vez por Rinha");
	}

	@Test
	void aAncoraAjudaQuemBatePorUltimo() {
		final int normal = dano(null, COMUM);
		final Cena c = cena(ItemDeRinha.ANCORA);
		assertEquals(normal, c.uso(COMUM), "bateu primeiro");
		c.descansar();
		c.usa("G085");
		c.descansar();
		assertEquals(normal * mais(Numeros.ANCORA_DANO), c.uso(COMUM), 1);
	}

	@Test
	void aCuiaCuraNaConcentracao() {
		for (ItemDeRinha i : new ItemDeRinha[] { null, ItemDeRinha.CUIA }) {
			final Cena c = cena(i);
			c.eu().hp = Cena.pct(c.eu(), 50);
			c.eu().energia = 10;
			c.uso("concentracao");
			assertEquals(Cena.pct(c.eu(), 50) + (i == null ? 0 : c.eu().hpMax * Numeros.CUIA_VIGOR / 100.0), c.eu().hp, 1);
		}
	}

	@Test
	void oTrevoDobraASorte() {
		for (ItemDeRinha i : new ItemDeRinha[] { null, ItemDeRinha.TREVO }) {
			final Cena c = cena(i);
			c.dado.valor = 0.4; // entre os 25% de sempre e os 50% do Trevo
			c.uso("G006");
			assertEquals(i == null ? null : "Queimadura", c.ele().estado);
		}
	}

	@Test
	void aPedraAfiaOGolpeFraco() {
		assertEquals(dano(null, FRACO) * 2.0, dano(ItemDeRinha.PEDRA_DE_AMOLAR, FRACO), 2);
		assertEquals(dano(null, FORTE), dano(ItemDeRinha.PEDRA_DE_AMOLAR, FORTE));
		assertEquals(dano(null, COMUM), dano(ItemDeRinha.PEDRA_DE_AMOLAR, COMUM));
	}

	@Test
	void aMoedaUsaAMaiorForca() {
		final Cena c = cena();
		final int fisico = c.eu().atrEfetivo(Atributo.ATAQUE_FISICO), magico = c.eu().atrEfetivo(Atributo.ATAQUE_MAGICO);
		assertNotEquals(fisico, magico);
		final String pior = fisico > magico ? MAGICO : "G085", melhor = fisico > magico ? "G085" : MAGICO;
		c.eu().agrado = ItemDeRinha.MOEDA_DE_DUAS_CARAS;
		assertEquals(fisico > magico ? Atributo.ATAQUE_FISICO : Atributo.ATAQUE_MAGICO, Agrados.forca(c.eu(), fisico > magico ? Atributo.ATAQUE_MAGICO : Atributo.ATAQUE_FISICO));
		assertTrue(dano(ItemDeRinha.MOEDA_DE_DUAS_CARAS, pior) > dano(null, pior) * 1.3);
		assertEquals(dano(null, melhor), dano(ItemDeRinha.MOEDA_DE_DUAS_CARAS, melhor));
	}

	@Test
	void aPipaVoaComOFolegoCheio() {
		final int normal = dano(null, COMUM);
		final Cena c = cena(ItemDeRinha.PIPA);
		assertEquals(normal * mais(Numeros.PIPA_DANO), c.uso(COMUM), 1);
		c.descansar();
		c.eu().energia = 90;
		assertEquals(normal, c.uso(COMUM));
	}

	// ------------------------------------------------------------------ de usar na Rinha

	@Test
	void osSaisAcordamQuemCaiu() {
		final Cena c = cena();
		naoUsa(c, ItemDeRinha.SAIS_DE_CHEIRO, "ninguem_caiu");
		final Combatente caido = c.meus.get(1);
		caido.hp = 0;
		caido.caiu = true;
		caido.estado = "Queimadura";
		final int rodada = c.rinha.turno();
		usar(c, ItemDeRinha.SAIS_DE_CHEIRO, 1);
		assertEquals(Cena.pct(caido, Numeros.SAIS_VIGOR), caido.hp);
		assertNull(caido.estado);
		assertEquals(rodada + 1, c.rinha.turno(), "gasta a vez");
		acao(c, "troca", 1, -1);
		assertEquals(caido, c.eu(), "e ele pode voltar a lutar");
	}

	@Test
	void aSopaCuraQuemEsperaNoBanco() {
		final Cena c = new Cena("taturico+cocorrego+faiscoco", DELE);
		c.rinha.escolhaAdv = r -> Cena.golpe("concentracao");
		c.rinha.despensa.put(ItemDeRinha.SOPA_DE_PEDRA, 2);
		naoUsa(c, ItemDeRinha.SOPA_DE_PEDRA, "banco");
		c.eu().hp = 1; // quem está em campo não conta
		naoUsa(c, ItemDeRinha.SOPA_DE_PEDRA, "banco");
		c.meus.get(1).hp = 10;
		c.meus.get(2).hp = 10;
		usar(c, ItemDeRinha.SOPA_DE_PEDRA, 2);
		assertEquals(10, c.meus.get(1).hp);
		assertEquals(10 + c.meus.get(2).hpMax * Numeros.SOPA_VIGOR / 100.0, c.meus.get(2).hp, 1);
	}

	@Test
	void oDiscoObrigaARepetir() {
		final Cena c = cena();
		c.rinha.escolhaAdv = null;
		naoUsa(c, ItemDeRinha.DISCO_RISCADO, "sem_golpe");
		final Golpe ultimo = c.ele().golpes.stream().filter(g -> !Rinha.ofensivo(g)).findFirst().orElse(c.ele().golpes.getFirst());
		c.ele().ultimoGolpe = ultimo.id();
		final int rodada = c.rinha.turno();
		usar(c, ItemDeRinha.DISCO_RISCADO);
		assertEquals(rodada, c.rinha.turno(), "não gasta a vez");
		assertEquals(ultimo.id(), c.rinha.escolhaDele().golpe().id());
		golpear(c);
		assertEquals(ultimo.id(), c.ele().ultimoGolpe);
		assertFalse(c.ele().disco, "só na próxima rodada");
	}

	@Test
	void oLimaoViraTudo() {
		final Cena c = cena();
		naoUsa(c, ItemDeRinha.LIMAO_EM_CONSERVA, "sem_mudanca");
		final int defesa = c.ele().atrEfetivo(Atributo.DEFESA_FISICA), agilidade = c.ele().atrEfetivo(Atributo.VELOCIDADE);
		final Modificador m = new Modificador("teste", "teste");
		m.pct.put(Atributo.DEFESA_FISICA, 50);
		m.pct.put(Atributo.VELOCIDADE, -25);
		m.dano = 50;
		m.rodadas = 9;
		c.ele().mods.add(m);
		usar(c, ItemDeRinha.LIMAO_EM_CONSERVA);
		assertEquals(defesa * 0.5, c.ele().atrEfetivo(Atributo.DEFESA_FISICA), 1);
		assertEquals(agilidade * 1.25, c.ele().atrEfetivo(Atributo.VELOCIDADE), 1);
		assertEquals(-50, m.dano);
	}

	@Test
	void oQuebraQueixoTiraOSuportePorTresRodadas() {
		final Cena c = cena();
		final Golpe suporte = Cena.golpe("G014"), ataque = Cena.golpe(COMUM);
		usar(c, ItemDeRinha.QUEBRA_QUEIXO); // não gasta a vez: já vale nesta rodada
		for (int rodada = 1; rodada <= Numeros.QUEIXO_RODADAS; rodada++) {
			assertNotNull(c.rinha.motivo(suporte, c.ele()), "rodada " + rodada);
			assertNull(c.rinha.motivo(ataque, c.ele()));
			c.fimDaRodada();
		}
		c.ele().hp = 1; // com o Vigor cheio, o Reacender não teria o que fazer
		assertNull(c.rinha.motivo(suporte, c.ele()), "acabou");
	}

	@Test
	void aTintaFazErrarMetade() {
		for (double sorte : new double[] { 0.4, 0.6 }) {
			final Cena c = cena();
			final int rodada = c.rinha.turno();
			usar(c, ItemDeRinha.TINTA_DE_LULA);
			assertEquals(rodada, c.rinha.turno(), "não gasta a vez");
			c.dado.valor = sorte;
			assertEquals(sorte < Numeros.TINTA_ERRA / 100.0, c.usa(COMUM) > 0, "sorte " + sorte);
			c.dado.valor = 0.6;
			c.descansar();
			assertTrue(c.usa(COMUM) > 0, "só o próximo ataque");
		}
	}

	@Test
	void oGengibrePagaOProximoGolpe() {
		final Cena c = cena();
		c.eu().energia = 5;
		assertFalse(c.eu().podeUsar(Cena.golpe("G047")));
		usar(c, ItemDeRinha.GENGIBRE);
		assertTrue(c.eu().podeUsar(Cena.golpe("G047")), "um golpe de 60 com 5 de Fôlego");
		assertTrue(c.uso("G047") > 0);
		assertEquals(5, c.eu().energia);
		assertFalse(c.eu().gengibre);
		usar(cena(), ItemDeRinha.GENGIBRE); // o limite é por Rinha
	}

	// ------------------------------------------------------------------ todos

	@Test
	void osTrintaSaoSoDeQuemProcura() {
		final List<ItemDeRinha> so = Arrays.stream(ItemDeRinha.values()).filter(ItemDeRinha::exclusivo).toList();
		assertEquals(30, so.size());
		assertEquals(23, so.stream().filter(i -> i.uso == ItemDeRinha.Uso.ADERECO).count());
		assertEquals(7, so.stream().filter(i -> i.uso == ItemDeRinha.Uso.COMIDA).count());
	}

	/** Os que a pessoa nunca achou não ocupam lugar no menu ITENS. */
	@Test
	void oMenuSoMostraOQueSeTem() {
		final Cena c = new Cena(MEU, DELE);
		assertEquals(List.of(ItemDeRinha.BROA_DE_FUBA, ItemDeRinha.CALDO_DE_CANA, ItemDeRinha.CHA_DE_BOLDO), c.rinha.noMenu());
		c.rinha.despensa.put(ItemDeRinha.GENGIBRE, 1);
		assertTrue(c.rinha.noMenu().contains(ItemDeRinha.GENGIBRE));
		acao(c, "item", ItemDeRinha.GENGIBRE.ordinal(), -1);
		assertEquals(0, c.rinha.despensa.get(ItemDeRinha.GENGIBRE));
		assertTrue(c.rinha.noMenu().contains(ItemDeRinha.GENGIBRE), "o que acabou de ser usado continua lá, apagado");
	}
}
