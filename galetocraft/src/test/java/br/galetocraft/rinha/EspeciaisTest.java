package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Animacoes;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;

/** Passivas e golpes originais de #019 em diante e as animações próprias na Rinha, sem abrir o jogo. */
class EspeciaisTest {
	@Test
	void todaEspecieTemOsClipesQueOJogoToca() {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			final Animacoes.Ficha f = Animacoes.de(e.id());
			for (String c : List.of("idle", "walk", "corrida", "briga", "dor", "dor_forte", "esquiva", "vitoria", "ataque", "dor_somado", "ataque_somado",
					"cantar", "exibir", "desmaio", "dormir", "sacudir", "olhar"))
				assertTrue(f.tem(c), e.id() + " sem o clipe " + c);
			// quem flutua não alcança o chão para ciscar (GaloEntity.mania troca por "olhar")
			assertEquals(!List.of("libeloco", "wukoco").contains(e.id()), f.tem("ciscar"), e.id() + ": ciscar");
			for (Golpe g : DadosGaletocraft.get().golpes(n)) {
				final ClipesRinha.Clipe c = ClipesRinha.toca(e.id(), g);
				assertTrue(f.tem(c.nome()), e.id() + ": " + g.nome() + " pede o clipe " + c.nome());
				assertTrue(c.impacto() < f.ticks(c.nome()), g.nome() + ": o impacto precisa cair dentro da animação");
			}
		}
	}

	@Test
	void clipesPropriosTemUmGolpeQueOsToca() {
		final java.util.Map<String, List<String>> esperado = java.util.Map.ofEntries(java.util.Map.entry("esporoco", List.of("protecao")), java.util.Map.entry("renacoco", List.of("cura")),
				java.util.Map.entry("frankoco", List.of("costura_tectonica")), java.util.Map.entry("cabacoco", List.of("veredito_da_porta_fechada")), java.util.Map.entry("sirenoco", List.of("canto")),
				java.util.Map.entry("quetzalcoco", List.of("tempestade")), java.util.Map.entry("wukoco", List.of("bastao")), java.util.Map.entry("cocorvolt", List.of("trovoada")),
				java.util.Map.entry("garnaparte", List.of("poleiro")), java.util.Map.entry("karakanto", List.of("ferrao", "marionete")), java.util.Map.entry("alvorante", List.of("esgrima", "voo")),
				java.util.Map.entry("esporacus", List.of("espora", "espeto")), java.util.Map.entry("kintsugema", List.of("guarda", "mare")),
				java.util.Map.entry("cisnevao", List.of("aurora", "voo")), java.util.Map.entry("corveu", List.of("pressagio", "revoada", "voo")),
				java.util.Map.entry("alectarion", List.of("adaptacao", "oitava_volta")), java.util.Map.entry("vesperon", List.of("ceifa", "estocada", "salto", "uivo")), java.util.Map.entry("abissario", List.of("pinca", "abordagem", "mare_abissal")), java.util.Map.entry("cinerim", List.of("primeira_chama")),
				java.util.Map.entry("marulino", List.of("onda")), java.util.Map.entry("oleana", List.of("polen")),
				java.util.Map.entry("dunico", List.of("espiral_de_areia")), java.util.Map.entry("ventisco", List.of("corte_de_vento")), java.util.Map.entry("trovim", List.of("arco_eletrico")),
				java.util.Map.entry("cisneve", List.of("cisne_de_gelo")), java.util.Map.entry("corvino", List.of("eclipse")));
		esperado.forEach((id, clipes) -> {
			final Especie e = DadosGaletocraft.get().especie(id);
			final List<ClipesRinha.Clipe> toca = DadosGaletocraft.get().golpes(e.numero()).stream().map(g -> ClipesRinha.de(id, g)).filter(java.util.Objects::nonNull).toList();
			for (String clipe : clipes) {
				assertTrue(toca.stream().anyMatch(c -> c.nome().equals(clipe)), id + " nunca toca " + clipe);
				assertTrue(br.galetocraft.entidade.GaloEntity.deCorpoInteiro(Animacoes.de(id), clipe), clipe + " precisa tocar de corpo inteiro");
			}
			// o golpe de várias pancadas num clipe só: todas dentro dele, uma depois da outra
			for (ClipesRinha.Clipe c : toca)
				for (int i = 1; i <= c.outros().length; i++)
					assertTrue(c.vao(i) >= 10 && c.outros()[i - 1] < Animacoes.de(id).ticks(c.nome()), id + " " + c.nome() + ": pancada " + (i + 1));
			// quem avança chega junto com o corte: dá tempo de recuar e de dar o bote
			toca.stream().filter(ClipesRinha.Clipe::avanca).forEach(c -> assertTrue(c.impacto() >= 16, id + " " + c.nome()));
		});
	}

	/** Os dois gestos que a passiva dele pede fora dos golpes: a asa que bate junto e ele de joelhos. */
	@Test
	void aAsaEOsJoelhosDoVesperonTemClipe() {
		final Animacoes.Ficha f = Animacoes.de("vesperon");
		for (String clipe : List.of(ClipesRinha.ASA_CAIDA.nome(), ClipesRinha.DE_JOELHOS)) {
			assertTrue(f.tem(clipe), clipe);
			assertTrue(br.galetocraft.entidade.GaloEntity.deCorpoInteiro(f, clipe), clipe);
		}
		assertTrue(ClipesRinha.ASA_CAIDA.avanca() && ClipesRinha.ASA_CAIDA.impacto() >= 16 && ClipesRinha.ASA_CAIDA.impacto() < f.ticks("asa_caida"));
	}

	@Test
	void osOriginaisDeTodaEspecieEstaoCompletos() {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			assertNotNull(e, "#" + n);
			assertFalse(e.passivaDescricao() == null || n >= 19 && e.passivaDescricao().isBlank(), e.nome() + " sem descrição da passiva");
			final List<Golpe> originais = DadosGaletocraft.get().golpes(n).stream().filter(Golpe::original).toList();
			assertEquals(e.primeiraForma() ? 2 : 5, originais.size(), e.nome());
			for (Golpe g : originais) {
				assertNotNull(g.id(), e.nome() + ": " + g.nome());
				assertNotNull(g.categoria(), e.nome() + ": " + g.nome());
				assertTrue(Rinha.ofensivo(g) || Combatente.concentracao(g) || "cura".equals(g.categoria())
						|| Suportes.get().efeito(g.id()) != null, e.nome() + ": " + g.nome() + " não faz nada na Rinha");
			}
		}
	}

	@Test
	void renacocoCuraMaisERessuscitaUmaVez() {
		final Cena c = new Cena("renacoco+taturico", "cocorak");
		final Combatente r = c.eu(), aliado = c.meus.get(1);
		aliado.hp = aliado.hpMax / 2;
		aliado.estado = "Queimadura";
		c.uso("gc019o003"); // Alvorada Purificadora: 25% no mais ferido
		assertNull(aliado.estado);
		assertEquals(aliado.hpMax / 2 + Cena.pct(aliado, 25), aliado.hp);

		c.descansar();
		final Golpe juramento = Cena.golpe("gc019o005");
		assertNotNull(c.rinha.motivo(juramento, r), "ninguém caiu");
		aliado.hp = 0;
		r.hp = r.hpMax / 2;
		assertNotNull(c.rinha.motivo(juramento, r), "não sobra Vigor para dar");
		r.hp = r.hpMax;
		c.uso("gc019o005");
		assertEquals(Cena.pct(aliado, 50), aliado.hp);
		assertEquals(r.hpMax - Cena.pct(r, 50), r.hp);
		aliado.hp = 0;
		r.hp = r.hpMax;
		assertNotNull(c.rinha.motivo(juramento, r), "só uma vez por Rinha");

	}

	@Test
	void asTresChamasAquecemOMaisFeridoDoBando() {
		final Cena c = new Cena("renacoco+taturico+vagalo", "cocorak");
		final Combatente r = c.eu(), reserva = c.meus.get(1);
		c.fimDaRodada();
		assertEquals(3, r.chamas, "com todo mundo inteiro, a chama fica guardada");
		reserva.hp = reserva.hpMax / 4;
		r.hp = r.hpMax / 2;
		c.fimDaRodada();
		assertEquals(reserva.hpMax / 4 + Cena.pct(reserva, 10), reserva.hp, "o mais ferido, mesmo na reserva");
		assertEquals(r.hpMax / 2, r.hp);
		reserva.hp = reserva.hpMax;
		c.fimDaRodada();
		assertEquals(r.hpMax / 2 + Cena.pct(r, 10), r.hp, "ou ele mesmo");
		c.fimDaRodada();
		final int fim = r.hp;
		assertEquals(0, r.chamas);
		c.fimDaRodada();
		assertEquals(fim, r.hp, "são três por Rinha");
	}

	@Test
	void brasaRegeneradoraCuraNoGolpeDiferente() {
		final Cena c = new Cena("renacoco", "taturico");
		c.eu().hp = c.eu().hpMax / 2;
		c.uso("gc019o004");
		assertTrue(c.ele().marcas.containsKey(Especiais.BRASA));
		c.eu().energia = 100;
		c.uso("gc019o004"); // o mesmo golpe só renova
		assertEquals(c.eu().hpMax / 2, c.eu().hp);
		c.uso("G048"); // mágico não conta
		assertEquals(c.eu().hpMax / 2, c.eu().hp);
		c.uso("garra_afiada");
		assertFalse(c.ele().marcas.containsKey(Especiais.BRASA));
		assertEquals(c.eu().hpMax / 2 + Cena.pct(c.eu(), 10), c.eu().hp);
	}

	@Test
	void frankocoSeCosturaETravaOAdversario() {
		final Cena c = new Cena("frankoco", "cocorrego");
		final Combatente f = c.eu(), ele = c.ele();
		// Instinto de Reconstrução: uma vez por Rinha, ao ficar abaixo da metade por um golpe
		final int pancada = c.usa("garra_afiada");
		assertFalse(c.narrou("Instinto de Reconstrução"), "acima da metade, nada");
		f.hp = f.hpMax / 2 + pancada - 1;
		c.usa("garra_afiada");
		assertEquals(f.hpMax / 2 - 1 + Cena.pct(f, 25), f.hp, 1);
		assertTrue(c.narrou("Instinto de Reconstrução"), "" + c.narracao);
		f.hp = f.hpMax / 2 - 1;
		c.usa("garra_afiada");
		assertEquals(f.hpMax / 2 - 1 - pancada, f.hp, 1, "só uma vez por Rinha");

		c.descansar();
		final Golpe garra = Cena.golpe("garra_afiada");
		c.uso("gc020o004"); // Curto Galvânico: +10, ou +20 com ele ferido
		assertEquals(10, ele.custo(garra));
		f.hp = f.hpMax / 3;
		c.uso("gc020o004");
		assertEquals(20, ele.custo(garra));
		assertEquals(0, ele.custo(Cena.golpe("concentracao")));
		c.usa("garra_afiada");
		assertEquals(0, ele.custo(garra)); // só no próximo ataque

		final int escudo = Cena.pct(f, 10);
		f.hp = f.hpMax;
		c.usa("garra_afiada");
		// Coração da Última Tempestade: mais forte e com escudo se apanhou (o escudo não soma)
		c.ele().hp = c.ele().hpMax;
		f.energia = 100;
		f.escudo = escudo - 1; // menos que o do golpe: se ele não desse escudo, ou se somasse, o número sairia outro
		c.narracao.clear();
		c.uso("gc020o005");
		assertTrue(c.narrou("Coração da Última Tempestade +25%"));
		assertEquals(escudo, f.escudo);
	}

	@Test
	void seloDaCabanaEVeredito() {
		final Cena c = new Cena("cabacoco", "cocorrego");
		final Combatente ele = c.ele();
		final int semSelo = c.uso("gc021o005");
		c.descansar();
		c.uso("carta_na_manga");
		c.descansar();
		ele.hp /= 2;
		final int antes = ele.hp;
		assertEquals(5, ele.curar(10)); // metade da cura
		ele.hp = antes;
		c.fimDaRodada();
		assertEquals(antes - Cena.pct(ele, 5), ele.hp);

		c.descansar();
		assertEquals(Math.min(ele.hpMax, semSelo * 1.5), c.uso("gc021o005"), 1.01);
		assertFalse(ele.marcas.containsKey(Especiais.SELO));

		c.descansar();
		c.uso("carta_na_manga");
		for (int i = 0; i < 3; i++) // a rodada em que nasceu e mais 2
			c.fimDaRodada();
		assertEquals(0, Especiais.perdaDoSelo(ele));
	}

	/** Todo ataque de Escuridão dele deixa o Selo; os outros, não. */
	@Test
	void aMaldicaoVemEmTodoAtaqueDeEscuridao() {
		final Cena c = new Cena("cabacoco", "cocorrego");
		c.uso("crina_poderosa");
		assertFalse(c.ele().marcas.containsKey(Especiais.SELO));
		c.uso("carta_na_manga");
		assertTrue(c.ele().marcas.containsKey(Especiais.SELO));
		c.fimDaRodada();
		c.fimDaRodada();
		c.narracao.clear();
		c.uso("carta_na_manga"); // renova o prazo, sem anunciar de novo
		assertFalse(c.narrou("ficou com o Selo"), "" + c.narracao);
		c.fimDaRodada();
		assertTrue(c.ele().marcas.containsKey(Especiais.SELO));
	}

	/** O Selo é da passiva do Cabacocó: outro galeto com o mesmo golpe de Escuridão não deixa Selo nenhum. */
	@Test
	void soOCabacocoDeixaOSelo() {
		final Cena c = new Cena("vagalo", "cocorrego");
		c.uso("vulto_na_janela");
		assertFalse(c.ele().marcas.containsKey(Especiais.SELO));
	}

	@Test
	void sirenocoEncantaComATerceiraNota() {
		final Cena c = new Cena("sirenoco", "esporoco");
		final Combatente s = c.eu(), ele = c.ele();
		c.uso("ORIG_ARPEJO");
		assertTrue(ele.marcas.containsKey(Especiais.ECO));
		assertEquals(70, s.energia); // 100 − 30
		c.uso("ORIG_CONTRAPONTO"); // com o Eco Submerso, +25% e a redução sobe para 50%
		assertTrue(c.narrou("Eco Submerso +25%"));
		assertEquals(-50, ele.danoCausado(true));
		assertFalse(ele.marcas.containsKey(Especiais.ECO));
		assertEquals("DR", s.partitura);
		assertFalse(ele.encantado);
		c.descansar();
		c.uso("ORIG_ARIA"); // fecha a melodia: o escudo dobra e o adversário fica encantado
		assertEquals(Cena.pct(s, 50), s.escudo);
		assertTrue(ele.encantado);
		assertEquals("", s.partitura);
		// ele perde a vez, uma vez só
		assertEquals(0, c.usa("crina_poderosa"));
		assertTrue(c.narrou("sob o encanto da melodia"), "" + c.narracao);
		assertFalse(ele.encantado);
		s.escudo = 0;
		assertTrue(c.usa("crina_poderosa") > 0);
	}

	@Test
	void aMelodiaValeEmQualquerOrdemComQualquerGolpe() {
		for (String ordem : List.of("G020 G062 G067", "G062 G067 G020", "G067 G020 G062")) {
			final Cena c = new Cena("sirenoco", "esporoco");
			for (String id : ordem.split(" ")) {
				c.descansar();
				c.uso(id);
			}
			assertTrue(c.ele().encantado, ordem);
		}
		// repetir a nota não conta duas vezes, e sair de campo apaga a partitura
		final Cena c = new Cena("sirenoco", "esporoco");
		for (String id : List.of("G020", "G020", "G062")) {
			c.descansar();
			c.uso(id);
		}
		assertFalse(c.ele().encantado);
		assertEquals("DR", c.eu().partitura);
		c.eu().sairDeCampo();
		assertEquals("", c.eu().partitura);
	}

	@Test
	void quetzalcocoMandaNosVentos() {
		final Cena c = new Cena("quetzalcoco+taturico", "cocorak");
		final Combatente q = c.eu();
		final var campo = c.rinha.campo;
		assertTrue(campo.ativo("ventania"));
		for (int i = 0; i < 30; i++)
			campo.contarRodada();
		assertTrue(campo.ativo("ventania"), "a Ventania dele não acaba sozinha");
		c.usa("G067");
		for (int i = 0; i < 6; i++)
			campo.contarRodada();
		assertTrue(campo.ativo("ventania"), "chamar de novo não encurta");
		c.descansar();
		c.uso("crina_poderosa");
		assertTrue(c.narrou("Soberania dos Ventos +10%"));
		final Golpe eclosao = Cena.golpe("gc023o004");
		assertEquals(0, Especiais.bonusCampo(q, eclosao, "ventania", -0.25));
		assertEquals(-0.25, Especiais.bonusCampo(c.ele(), eclosao, "ventania", -0.25));
		// Ascensão: +50% por uso, até 2
		final int atm = q.atrEfetivo(Atributo.ATAQUE_MAGICO), vel = q.atrEfetivo(Atributo.VELOCIDADE);
		for (int i = 0; i < 3; i++) {
			c.descansar();
			c.uso("gc023o005");
		}
		assertEquals(vel * 2, q.atrEfetivo(Atributo.VELOCIDADE), 1);
		assertEquals(atm * 2, q.atrEfetivo(Atributo.ATAQUE_MAGICO), 1);
		c.descansar();
		c.uso("gc023o004");
		assertTrue(campo.ativo("santuario_raizes"));
		c.descansar();
		campo.invocar("chuva");
		c.uso("G094");
		c.uso("G094");
		assertEquals("quetzalcoco", c.eu().id());
		assertFalse(campo.ativo("ventania"), "só na primeira entrada");
		assertEquals(vel, q.atrEfetivo(Atributo.VELOCIDADE), 1);
	}

	/** Sem o Nexo ele leva 4× de Fogo: na Ventania o vento desvia metade, e trocar o clima o deixa exposto. */
	@Test
	void oVentoDoQuetzalcocoDesviaOSuperEficaz() {
		final Cena c = new Cena("pirococo", "quetzalcoco");
		final Combatente q = c.ele();
		assertTrue(c.rinha.campo.ativo("ventania"));
		c.uso("G006"); // Fogo
		final int naVentania = q.hpMax - q.hp;
		assertTrue(c.narrou("super eficaz") && c.narrou("Soberania dos Ventos −50%"), "" + c.narracao);
		assertTrue(q.passivaAgiu, "a fita da passiva desce");
		c.narracao.clear();
		c.descansar();
		int antes = q.hp;
		c.uso("crina_poderosa"); // Neutro
		assertTrue(q.hp < antes);
		assertFalse(c.narrou("Soberania dos Ventos"), "só o super eficaz é desviado");
		assertEquals(1, Especiais.efeitosDoClima(c.rinha.lingua, q, c.rinha.campo).size());
		c.rinha.campo.invocar("tempestade_areia"); // não mexe com Fogo
		q.hp = q.hpMax;
		c.descansar();
		c.narracao.clear();
		c.uso("G006");
		assertFalse(c.narrou("Soberania dos Ventos"));
		assertTrue(q.hpMax - q.hp >= 2 * naVentania, "sem a Ventania, o golpe entra inteiro (e ele perde os 10% de Defesa Mágica dela)");
		assertTrue(Especiais.efeitosDoClima(c.rinha.lingua, q, c.rinha.campo).isEmpty());
	}

	@Test
	void bastaoDoWukocoCresceDuasVezes() {
		final Cena c = new Cena("wukoco", "taturico");
		c.uso("crina_poderosa");
		assertEquals(0, c.eu().bastao); // só golpe físico
		for (int i = 1; i <= 4; i++) {
			c.descansar();
			c.uso("garra_afiada");
			assertEquals(Math.min(2, i), c.eu().bastao);
		}
		assertTrue(c.narrou("Bastão +25%") && c.narrou("Bastão +50%"), "" + c.narracao);
		c.eu().sairDeCampo();
		assertEquals(0, c.eu().bastao);
		c.descansar();
		c.uso("gc024o003"); // o Giro cresce dois tamanhos de uma vez
		assertEquals(2, c.eu().bastao);
	}

	@Test
	void nenhumEstadoPegaNoWukoco() {
		final Cena c = new Cena("wukoco", "cisnevao");
		c.usa("inverno_nos_ossos");
		org.junit.jupiter.api.Assertions.assertNull(c.eu().estado);
		assertEquals(1, c.eu().bastao, "e cada tentativa faz o bastão crescer");
		assertTrue(c.narrou("Nenhum estado negativo pega em"), "" + c.narracao);
	}

	@Test
	void comOBastaoNoMaximoNinguemEsquivaDaMontanha() {
		final Cena c = new Cena("wukoco", "cocorion");
		c.dado.valor = Cena.SEMPRE;
		assertEquals(0, c.uso("gc024o005"));
		c.eu().bastao = 2;
		c.descansar();
		assertTrue(c.uso("gc024o005") > 0, "" + c.narracao);
	}

	@Test
	void gradesDeAprendizadoTemGolpesQueFuncionam() {
		final var ap = br.galetocraft.dados.Aprendizado.get();
		final List<String> quebrados = new ArrayList<>();
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			if (ap.temGrade(n))
				for (var i : java.util.stream.Stream.concat(ap.porNivel(n).stream(), ap.porMestre(n).stream()).toList()) {
					final Golpe g = br.galetocraft.dados.Aprendizado.golpe(n, i);
					if (!Rinha.ofensivo(g) && !Combatente.concentracao(g) && !"cura".equals(g.categoria())
							&& (Suportes.get().efeito(g.id()) == null || Suportes.get().efeito(g.id()).getAsJsonArray("efeitos").isEmpty()))
						quebrados.add("#" + n + " " + g.nome());
				}
		assertTrue(quebrados.isEmpty(), quebrados.stream().distinct().collect(Collectors.joining(", ")));
		for (int n : new int[] { 13, 14, 15, 16, 17, 18, 23 })
			assertTrue(ap.temGrade(n), "#" + n + " sem grade");
	}

	// ------------------------------------------------------------------ suportes próprios de #019 e #020

	private static final java.util.Map<String, Integer> GELO_A_MAIS = java.util.Map.ofEntries(java.util.Map.entry("morsgard", 3), java.util.Map.entry("garnaparte", 2), java.util.Map.entry("castoroco", 2), java.util.Map.entry("quartzalo", 2),
			java.util.Map.entry("kintsugema", 2), java.util.Map.entry("frankoco", 1), java.util.Map.entry("polvoco", 2), java.util.Map.entry("martelion", 1), java.util.Map.entry("medusiria", 1), java.util.Map.entry("abissolume", 2),
			java.util.Map.entry("sirenoco", 1), java.util.Map.entry("libeloco", 1));

	@Test
	void todaEspecieTemGradeDeAprendizado() {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++) {
			final var ap = br.galetocraft.dados.Aprendizado.get();
			// na grade oficial, #007 tem 14 golpes por nível; as outras espécies, 15.
			// com Mestre são 15; #021 e #027 ganharam a Escuridão depois, e com ela golpes que não têm por nível; Gelo e Escuridão têm mais um, o que chama o campo deles (nas fichas do #041 em diante ele já vem nos 30)
			// a primeira forma ainda não aprende os três que são só da adulta
			final Especie adulta = DadosGaletocraft.get().especie(DadosGaletocraft.get().especie(n).formaAdulta());
			assertEquals(n == 7 ? 14 : adulta != null ? 12 : 15, ap.porNivel(n).size(), "#" + n);
			if (adulta != null)
				assertEquals(ap.porMestre(adulta.numero()).size(), ap.porMestre(n).size(), "#" + n);
			else if (n >= 13) // e desde 02/01/2027 uns tantos aprendem um, dois ou três de Gelo a mais com o Mestre Granizo
				assertEquals((n == 27 ? 20 : n == 21 ? 18 : 15) + GELO_A_MAIS.getOrDefault(DadosGaletocraft.get().especie(n).id(), 0) + (n < 41 && DadosGaletocraft.get().especie(n).elementos().stream().anyMatch(e -> e == Elemento.GELO || e == Elemento.ESCURIDAO) ? 1 : 0), ap.porMestre(n).size(), "#" + n);
			assertEquals(5, ap.equipados(n, 50).size(), "#" + n);
			assertTrue(ap.equipados(n, 1).stream().anyMatch(Rinha::ofensivo), "#" + n + " sem ataque no nível 1");
		}
	}

	@Test
	void ajudaDaReservaVaiParaQuemPrecisa() {
		final Cena c = new Cena("renacoco+taturico+pirococo", "cocorak");
		final Combatente r = c.eu(), a = c.meus.get(1), b = c.meus.get(2);
		a.hp = a.hpMax / 2;
		c.uso("gc019a016"); // Ninho de Passagem: escudo que espera na reserva, no mais ferido
		assertEquals(Cena.pct(a, 25), a.escudo);
		assertEquals(0, a.escudoRodadas);
		assertEquals(0, r.escudo);
		c.fimDaRodada();
		assertEquals(Cena.pct(a, 25), a.escudo);

		c.descansar();
		c.uso("gc019a017"); // Brisa Despertadora: sem ninguém com estado, fica no próprio
		assertEquals(1, r.mods.size());
		b.estado = "Paralisia";
		c.uso("gc019a017");
		assertNull(b.estado);
		assertEquals(25, b.mods.get(0).pct.get(Atributo.VELOCIDADE));
	}

	@Test
	void chamaReparadoraPassaOEstado() {
		final Cena c = new Cena("renacoco", "cocorak");
		c.eu().estado = "Tontura";
		c.uso("gc019a018");
		assertNull(c.eu().estado);
		assertEquals("Tontura", c.ele().estado);
		c.eu().hp = 1; // sem estado: cura 25%
		c.uso("gc019a018");
		assertEquals(1 + Cena.pct(c.eu(), 25), c.eu().hp);
		// Guarda da Primeira Luz: o estado não pega e volta
		final Cena g = new Cena("renacoco", "cocorak");
		g.uso("gc019a024");
		g.usa("G013");
		assertNull(g.eu().estado);
		assertEquals("Queimadura", g.ele().estado);
	}

	@Test
	void brasaCompartilhadaCustaVigorEPrecisaDeFerido() {
		final Cena c = new Cena("renacoco+taturico", "cocorak");
		final Combatente r = c.eu(), a = c.meus.get(1);
		final Golpe brasa = Cena.golpe("gc019a019");
		assertNotNull(c.rinha.motivo(brasa, r), "ninguém ferido");
		a.hp = 1;
		c.uso("gc019a019");
		assertEquals(r.hpMax - Cena.pct(r, 25), r.hp);
		assertEquals(1 + Cena.pct(a, 50), a.hp);
		r.hp = Cena.pct(r, 25);
		assertNotNull(c.rinha.motivo(brasa, r), "sem Vigor para dividir");
	}

	/** O que espera o próximo aliado a entrar fica no terreiro e vale para quem vier. */
	@Test
	void presentesParaQuemEntra() {
		final Cena c = new Cena("renacoco+frankoco", "cocorak");
		c.uso("gc019a023"); // Oração do Retorno: 50% menos nos 2 próximos golpes
		c.uso("gc019a021"); // Pacto da Retomada: cura 25% no primeiro acerto
		final Combatente f = c.meus.get(1);
		f.hp /= 2;
		c.eu().energia = 100;
		c.uso("G094");
		assertEquals(f, c.eu());
		assertEquals(-50, f.danoRecebido(true, false));
		final int antes = f.hp;
		c.uso("garra_afiada");
		assertEquals(antes + Cena.pct(f, 25), f.hp);
		f.energia = 100;
		c.uso("G094");
		assertEquals(0, c.eu().danoRecebido(true, false)); // só um aliado
		// Circuito Auxiliar: 2 ataques com −30 de fôlego
		final Cena d = new Cena("frankoco+taturico", "cocorak");
		d.uso("gc020a015");
		d.uso("G094");
		final Golpe quebra = Cena.golpe("G005");
		assertEquals(30, d.eu().custo(quebra));
		d.uso("G005");
		d.uso("garra_afiada");
		assertEquals(60, d.eu().custo(quebra));
	}

	@Test
	void reacoesDoFrankocoNaoTomamOLugarDasProtecoes() {
		final Cena c = new Cena("frankoco", "taturico");
		c.uso("gc020a017"); // Ímã de Retenção
		c.uso("gc020a013"); // Ombreira de Cascalho
		assertEquals("gc020a013", c.eu().protecaoPara(true).fonte);
		assertNull(c.eu().protecaoPara(false));
		c.usa("G048"); // golpe mágico não dispara
		assertEquals(2, c.eu().protecoes.size());
		c.usa("garra_afiada");
		assertTrue(c.eu().protecoes.isEmpty());
		assertEquals(-50, c.ele().mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertEquals(50, c.eu().danoCausado(true));

		c.descansar();
		c.uso("gc020a014"); // Captador de Faíscas: 25% menos e +20 de fôlego
		c.eu().energia = 10;
		c.usa("garra_afiada");
		assertEquals(30, c.eu().energia);

		c.descansar();
		c.uso("gc020a025"); // Polaridade de Retorno: metade do dano mágico volta
		final int dano = c.usa("G048");
		assertEquals(c.ele().hpMax - Math.round(dano * 0.5), c.ele().hp, 1);
	}

	@Test
	void bobinaArcoEDescarga() {
		final Cena c = new Cena("frankoco", "taturico");
		c.eu().energia = 20;
		c.uso("gc020a018"); // Bobina de Reserva: +20 por 3 rodadas
		for (int e : new int[] { 40, 80, 100 }) {
			c.fimDaRodada();
			assertEquals(e, c.eu().energia);
		}
		assertTrue(c.eu().mods.isEmpty());
		c.uso("gc020a023"); // Arco de Interferência: 3 rodadas sem recuperar
		c.ele().energia = 50;
		for (int i = 0; i < 3; i++) {
			c.fimDaRodada();
			assertEquals(50, c.ele().energia);
		}
		c.fimDaRodada();
		assertEquals(70, c.ele().energia);
		// Descarga Depuradora: o estado vira 40 de fôlego
		c.eu().energia = 20;
		c.eu().estado = "Afogamento";
		c.uso("gc020a020");
		assertNull(c.eu().estado);
		assertEquals(40, c.eu().energia);
	}
}
