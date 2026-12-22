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
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** Passivas e golpes originais de #019 a #024 e as animações próprias na Rinha, sem abrir o jogo. */
class EspeciaisTest {
	private static Combatente galo(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return new Combatente(e, Individuo.novo(e, RandomSource.create(7), 50), null);
	}

	/** Um contra um (mais os reservas do primeiro), com o campo ligado aos dois. */
	private static SuportesTest.Teste cena(Combatente eu, Combatente ele, Combatente... reservas) {
		final SuportesTest.Teste t = new SuportesTest.Teste();
		t.meus.add(eu);
		t.meus.addAll(List.of(reservas));
		t.deles.add(ele);
		for (List<Combatente> l : List.of(t.meus, t.deles))
			l.forEach(c -> c.campo = t.campo);
		return t;
	}

	private static Golpe golpe(Combatente c, String id) {
		return DadosGaletocraft.get().golpes(c.especie.numero()).stream().filter(g -> g.id().equals(id)).findFirst().orElseThrow();
	}

	@Test
	void todaEspecieTemOsClipesQueOJogoToca() {
		for (int n = 1; n <= 24; n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			final Animacoes.Ficha f = Animacoes.de(e.id());
			for (String c : List.of("idle", "walk", "corrida", "briga", "dor", "ataque", "ataque_investida", "dor_somado", "ataque_somado",
					"cantar", "exibir", "desmaio", "dormir", "sacudir", "olhar"))
				assertTrue(f.tem(c), e.id() + " sem o clipe " + c);
			// quem flutua não alcança o chão para ciscar (GaloEntity.mania troca por "olhar")
			assertEquals(!List.of("libeloco", "wukoco").contains(e.id()), f.tem("ciscar"), e.id() + ": ciscar");
			for (Golpe g : DadosGaletocraft.get().golpes(n)) {
				final ClipesRinha.Clipe c = ClipesRinha.de(e.id(), g);
				if (c == null)
					continue;
				assertTrue(f.tem(c.nome()), e.id() + ": " + g.nome() + " pede o clipe " + c.nome());
				assertTrue(c.impacto() < f.ticks(c.nome()), g.nome() + ": o impacto precisa cair dentro da animação");
			}
		}
	}

	@Test
	void clipesPropriosTemUmGolpeQueOsToca() {
		final java.util.Map<String, String> esperado = java.util.Map.of("esporoco", "protecao", "renacoco", "cura", "frankoco",
				"costura_tectonica", "cabacoco", "veredito_da_porta_fechada", "sirenoco", "canto", "quetzalcoco", "tempestade", "wukoco", "bastao");
		esperado.forEach((id, clipe) -> {
			final Especie e = DadosGaletocraft.get().especie(id);
			assertTrue(DadosGaletocraft.get().golpes(e.numero()).stream().map(g -> ClipesRinha.de(id, g))
					.anyMatch(c -> c != null && c.nome().equals(clipe)), id + " nunca toca " + clipe);
		});
	}

	@Test
	void osOriginaisDas24EspeciesEstaoCompletos() {
		for (int n = 1; n <= 24; n++) {
			final Especie e = DadosGaletocraft.get().especie(n);
			assertNotNull(e, "#" + n);
			assertFalse(e.passivaDescricao() == null || n >= 19 && e.passivaDescricao().isBlank(), e.nome() + " sem descrição da passiva");
			final List<Golpe> originais = DadosGaletocraft.get().golpes(n).stream().filter(Golpe::original).toList();
			assertEquals(5, originais.size(), e.nome());
			for (Golpe g : originais) {
				assertNotNull(g.id(), e.nome() + ": " + g.nome());
				assertNotNull(g.categoria(), e.nome() + ": " + g.nome());
				assertTrue(Rinha.ofensivo(g) || Combatente.concentracao(g) || "cura".equals(g.categoria()) || "jardim_da_discordia".equals(g.id())
						|| Suportes.get().efeito(g.id()) != null, e.nome() + ": " + g.nome() + " não faz nada na Rinha");
			}
		}
	}

	@Test
	void renacocoCuraMaisERessuscitaUmaVez() {
		final Combatente r = galo("renacoco"), aliado = galo("taturico"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(r, ele, aliado);
		aliado.hp = aliado.hpMax / 2;
		aliado.estado = "Queimadura";
		final Golpe alvorada = golpe(r, "gc019o003");
		MotorSuporte.aplicar(Suportes.get().efeito(alvorada.id()), alvorada.id(), alvorada.nome(), r, ele, t);
		assertNull(aliado.estado);
		assertEquals(aliado.hpMax / 2 + (int) Math.ceil(aliado.hpMax * 0.2 * 1.3), aliado.hp); // 30% a mais nos aliados

		final Golpe juramento = golpe(r, "gc019o005");
		final var sup = Suportes.get().efeito(juramento.id());
		assertNotNull(MotorSuporte.bloqueio(sup, r, ele, t.campo, t.meus), "ninguém caiu");
		aliado.hp = 0;
		assertNull(MotorSuporte.bloqueio(sup, r, ele, t.campo, t.meus));
		MotorSuporte.aplicar(sup, juramento.id(), juramento.nome(), r, ele, t);
		assertEquals((int) Math.ceil(aliado.hpMax * 0.25), aliado.hp);
		assertEquals(r.hpMax - (int) Math.ceil(r.hpMax * 0.5), r.hp);
		aliado.hp = 0;
		r.hp = r.hpMax;
		assertNotNull(MotorSuporte.bloqueio(sup, r, ele, t.campo, t.meus), "só uma vez por Rinha");

		r.hp = r.hpMax / 2;
		assertEquals((int) Math.ceil(r.hpMax * 0.09), Especiais.regeneracao(r));
	}

	@Test
	void brasaRegeneradoraCuraNoGolpeDiferente() {
		final Combatente r = galo("renacoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(r, ele);
		r.hp = r.hpMax / 2;
		final Golpe caudas = golpe(r, "gc019o004"), garra = golpe(r, "garra_afiada");
		Especiais.aposAcertar(caudas, r, ele, false, t);
		assertTrue(ele.marcas.containsKey(Especiais.BRASA));
		Especiais.aposAcertar(caudas, r, ele, false, t); // o mesmo golpe só renova
		assertEquals(r.hpMax / 2, r.hp);
		Especiais.aposAcertar(garra, r, ele, false, t);
		assertFalse(ele.marcas.containsKey(Especiais.BRASA));
		assertEquals(r.hpMax / 2 + (int) Math.ceil(r.hpMax * 0.1 * 1.2), r.hp);
	}

	@Test
	void frankocoFicaMaisForteFeridoETravaOAdversario() {
		final Combatente f = galo("frankoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(f, ele);
		final int dff = f.atrEfetivo(Atributo.DEFESA_FISICA), atf = f.atrEfetivo(Atributo.ATAQUE_FISICO);
		f.hp = f.hpMax / 2;
		assertEquals(dff * 1.15, f.atrEfetivo(Atributo.DEFESA_FISICA), 1);
		assertEquals(atf * 1.15, f.atrEfetivo(Atributo.ATAQUE_FISICO), 1);

		final Golpe curto = golpe(f, "gc020o004"), garra = golpe(ele, "garra_afiada");
		Especiais.aposAcertar(curto, f, ele, false, t);
		assertEquals(20, ele.custo(garra)); // 50% do Vigor: +20
		assertEquals(0, ele.custo(golpe(ele, "concentracao")));

		f.hp = f.hpMax / 5;
		Especiais.aoSobreviver(f, t);
		final int escudo = (int) Math.ceil(f.hpMax * 0.14);
		assertEquals(escudo, f.escudo);
		f.atingidoDesdeAcao = true;
		Especiais.aposAcertar(golpe(f, "gc020o005"), f, ele, false, t);
		assertEquals(escudo, f.escudo, "o escudo menor não substitui nem soma");
		f.escudo = 0;
		Especiais.aoSobreviver(f, t);
		assertEquals(0, f.escudo, "Último Remendo só uma vez");
	}

	@Test
	void seloDaCabanaEVeredito() {
		final Combatente c = galo("cabacoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(c, ele);
		Especiais.aposAcertar(golpe(c, "gc021o003"), c, ele, false, t);
		ele.hp = ele.hpMax / 2;
		final int antes = ele.hp;
		assertEquals((int) Math.ceil(100 * 0.55), ele.curar(100)); // −45% de cura
		ele.hp = antes;
		assertEquals((int) Math.ceil(ele.hpMax * 0.035), Especiais.perdaDoSelo(ele));

		final Golpe veredito = golpe(c, "gc021o005");
		assertEquals(0, Especiais.bonusPrimeiroAcerto(veredito, c, ele, false, new ArrayList<>()), "precisa estar cercado");
		assertEquals(20, Especiais.bonusPrimeiroAcerto(veredito, c, ele, true, new ArrayList<>()));
		Especiais.aposAcertar(veredito, c, ele, true, t);
		assertFalse(ele.marcas.containsKey(Especiais.SELO));
		assertEquals("Tontura", ele.estado); // sorteio 0 = acontece

		Especiais.aposAcertar(golpe(c, "gc021o003"), c, ele, false, t);
		Especiais.contarRodada(ele);
		Especiais.contarRodada(ele);
		assertEquals(0, Especiais.perdaDoSelo(ele), "dura 2 rodadas");
	}

	@Test
	void sirenocoFazMelodiasEOGrandeFinale() {
		final Combatente s = galo("sirenoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(s, ele);
		final Golpe agua = golpe(s, "ORIG_ARPEJO"), ar = golpe(s, "ORIG_CONTRAPONTO"), aria = golpe(s, "ORIG_ARIA");
		final int atm = s.atrEfetivo(Atributo.ATAQUE_MAGICO);
		// Dó-Ré-Mi: Crescendo; a Ária que fecha a melodia dá o escudo maior
		s.energia = 50;
		Especiais.nota(agua, s, ele, t);
		assertEquals(55, s.energia);
		Especiais.nota(ar, s, ele, t);
		assertEquals(atm * 1.1, s.atrEfetivo(Atributo.ATAQUE_MAGICO), 1);
		MotorSuporte.aplicar(Suportes.get().efeito(aria.id()), aria.id(), aria.nome(), s, ele, t);
		assertEquals((int) Math.ceil(s.hpMax * 0.2), s.escudo);
		Especiais.nota(aria, s, ele, t);
		assertEquals((int) Math.ceil(s.hpMax * 0.25), s.escudo);
		assertEquals(75, s.energia);
		assertEquals(0.2, Especiais.ignoraDefesa(agua, s, ele, t.campo));
		assertEquals(30, Especiais.bonusPrimeiroAcerto(agua, s, ele, false, new ArrayList<>()));
		assertEquals(0, Especiais.bonusPrimeiroAcerto(agua, s, ele, false, new ArrayList<>()));
		// Ré-Dó-Mi: Contracanto; duas melodias diferentes preparam o Grande Finale
		ele.energia = 100;
		Especiais.nota(ar, s, ele, t);
		Especiais.nota(agua, s, ele, t);
		Especiais.nota(aria, s, ele, t);
		assertEquals(75, ele.energia);
		assertEquals(10, ele.custoExtra);
		assertEquals(40, Especiais.bonusPrimeiroAcerto(agua, s, ele, false, new ArrayList<>()));
		// Eco Submerso: o próximo Ar mágico +12% e a redução do Contraponto sobe para 15%
		Especiais.aposAcertar(agua, s, ele, false, t);
		assertEquals(12, Especiais.bonusPrimeiroAcerto(ar, s, ele, false, new ArrayList<>()));
		Especiais.aposAcertar(ar, s, ele, false, t);
		assertEquals(-15, ele.mods.getLast().pct.get(Atributo.ATAQUE_MAGICO));
		s.sairDeCampo();
		assertEquals(0, s.escudo);
		assertTrue(s.melodias.isEmpty());
	}

	@Test
	void quetzalcocoMandaNosVentos() {
		final Combatente q = galo("quetzalcoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(q, ele);
		final int atm = q.atrEfetivo(Atributo.ATAQUE_MAGICO), vel = q.atrEfetivo(Atributo.VELOCIDADE);
		Especiais.aoEntrar(q, t);
		assertTrue(t.campo.ativo("ventania"));
		for (int i = 0; i < 30; i++)
			t.campo.contarRodada();
		assertTrue(t.campo.ativo("ventania"), "a Ventania dele não acaba sozinha");
		MotorSuporte.invocar("ventania", 4, ele, t);
		for (int i = 0; i < 5; i++)
			t.campo.contarRodada();
		assertTrue(t.campo.ativo("ventania"), "chamar de novo não encurta");
		assertEquals(atm * 1.5, q.atrEfetivo(Atributo.ATAQUE_MAGICO), 1);
		final Golpe eclosao = golpe(q, "gc023o004"), cataclismo = golpe(q, "gc023o003"), ascensao = golpe(q, "gc023o005");
		assertEquals(0, Especiais.bonusCampo(q, eclosao, "ventania", -0.25));
		assertEquals(-0.25, Especiais.bonusCampo(ele, eclosao, "ventania", -0.25));
		assertEquals(0.1, Especiais.ignoraDefesa(cataclismo, q, ele, t.campo));
		MotorSuporte.aposAcao(ascensao, q, ele, t);
		MotorSuporte.aposAcao(ascensao, q, ele, t);
		assertEquals(vel * 2, q.atrEfetivo(Atributo.VELOCIDADE), 1);
		assertEquals(atm * 2.5, q.atrEfetivo(Atributo.ATAQUE_MAGICO), 1);
		MotorSuporte.aposDano(eclosao, q, ele, t);
		assertTrue(t.campo.ativo("santuario_raizes"));
		q.sairDeCampo();
		t.campo.invocar("chuva");
		Especiais.aoEntrar(q, t);
		assertFalse(t.campo.ativo("ventania"), "só na primeira entrada");
		assertEquals(vel, q.atrEfetivo(Atributo.VELOCIDADE), 1);
	}

	@Test
	void bastaoDoWukocoCresceAteQuatroVezes() {
		final Combatente w = galo("wukoco"), ele = galo("cocorrego");
		final SuportesTest.Teste t = cena(w, ele);
		final Golpe giro = golpe(w, "gc024o003");
		assertEquals(0, Especiais.bonusDeDano(giro, w, new ArrayList<>()));
		for (int i = 0; i < 6; i++)
			Especiais.aposAcertar(giro, w, ele, false, t);
		assertEquals(20, Especiais.bonusDeDano(giro, w, new ArrayList<>()));
		w.sairDeCampo();
		assertEquals(0, Especiais.bonusDeDano(giro, w, new ArrayList<>()));
	}

	@Test
	void gradesDeAprendizadoTemGolpesQueFuncionam() {
		final var ap = br.galetocraft.dados.Aprendizado.get();
		final List<String> quebrados = new ArrayList<>();
		for (int n = 1; n <= 24; n++)
			if (ap.temGrade(n))
				for (var i : java.util.stream.Stream.concat(ap.porNivel(n).stream(), ap.porMestre(n).stream()).toList()) {
					final Golpe g = br.galetocraft.dados.Aprendizado.golpe(n, i);
					if (!Rinha.ofensivo(g) && !Combatente.concentracao(g) && !"cura".equals(g.categoria()) && !"jardim_da_discordia".equals(g.id())
							&& (Suportes.get().efeito(g.id()) == null || Suportes.get().efeito(g.id()).getAsJsonArray("efeitos").isEmpty()))
						quebrados.add("#" + n + " " + g.nome());
				}
		assertTrue(quebrados.isEmpty(), quebrados.stream().distinct().collect(Collectors.joining(", ")));
		for (int n : new int[] { 13, 14, 15, 16, 17, 18, 23 })
			assertTrue(ap.temGrade(n), "#" + n + " sem grade");
	}

	// ------------------------------------------------------------------ suportes próprios de #019 e #020

	private static void usar(String id, Combatente quem, Combatente alvo, SuportesTest.Teste t) {
		final Golpe g = golpe(quem, id);
		assertNull(MotorSuporte.bloqueio(Suportes.get().efeito(id), quem, alvo, t.campo, t.meus), g.nome());
		MotorSuporte.aplicar(Suportes.get().efeito(id), id, g.nome(), quem, alvo, t);
	}

	@Test
	void todasAs24EspeciesTemGradeDeAprendizado() {
		for (int n = 1; n <= 24; n++) {
			final var ap = br.galetocraft.dados.Aprendizado.get();
			// na grade oficial, #007 tem 14 golpes por nível e #009 tem 13; as outras espécies, 15
			assertEquals(n == 7 ? 14 : n == 9 ? 13 : 15, ap.porNivel(n).size(), "#" + n);
			if (n >= 13)
				assertEquals(15, ap.porMestre(n).size(), "#" + n);
			assertEquals(5, ap.equipados(n, 50).size(), "#" + n);
			assertTrue(ap.equipados(n, 1).stream().anyMatch(Rinha::ofensivo), "#" + n + " sem ataque no nível 1");
		}
	}

	@Test
	void ajudaDaReservaVaiParaQuemPrecisa() {
		final Combatente r = galo("renacoco"), a = galo("taturico"), b = galo("pirococo"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(r, ele, a, b);
		a.hp = a.hpMax / 2;
		b.estado = "Queimadura";
		usar("gc019a018", r, ele, t); // Chama Reparadora: quem está chamuscado vem antes do mais ferido
		assertNull(b.estado);
		assertEquals(a.hpMax / 2, a.hp);
		usar("gc019a018", r, ele, t); // sem ninguém chamuscado: o mais ferido
		assertEquals(a.hpMax / 2 + (int) Math.ceil(a.hpMax * 0.12 * 1.3), a.hp);

		usar("gc019a016", r, ele, t); // Ninho de Passagem: escudo que espera na reserva
		assertEquals((int) Math.ceil(a.hpMax * 0.2), a.escudo);
		assertEquals(0, a.escudoRodadas);
		assertEquals(0, r.escudo);

		usar("gc019a017", r, ele, t); // Brisa Despertadora: sem ninguém em Choque, fica no próprio
		assertEquals(1, r.mods.size());
		a.estado = "Paralisia";
		usar("gc019a017", r, ele, t);
		assertNull(a.estado);
		assertEquals(1, a.mods.size());
		a.contarAcao();
		assertEquals(1, a.mods.size());
		a.contarAcao();
		assertEquals(0, a.mods.size()); // 2 ações dele, contadas só depois de entrar
	}

	@Test
	void brasaCompartilhadaCustaVigorEPrecisaDeFerido() {
		final Combatente r = galo("renacoco"), a = galo("taturico"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(r, ele, a);
		final var sup = Suportes.get().efeito("gc019a019");
		assertNotNull(MotorSuporte.bloqueio(sup, r, ele, t.campo, t.meus), "ninguém ferido");
		a.hp = 1;
		usar("gc019a019", r, ele, t);
		assertEquals(r.hpMax - (int) Math.ceil(r.hpMax * 0.15), r.hp);
		assertEquals(1 + (int) Math.ceil(a.hpMax * 0.25 * 1.3), a.hp);
		r.hp = (int) Math.ceil(r.hpMax * 0.15);
		assertNotNull(MotorSuporte.bloqueio(sup, r, ele, t.campo, t.meus), "sem Vigor para dividir");
	}

	@Test
	void descontosValemParaUmAtaque() {
		final Combatente r = galo("renacoco"), a = galo("frankoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(r, ele, a);
		usar("gc019a023", r, ele, t); // Oração do Retorno: −15 no primeiro ataque, +15% de Defesa Mágica
		final Golpe curto = golpe(a, "gc020o004"), chassi = golpe(a, "gc020a011");
		assertEquals(curto.energia() - 15, a.custo(curto));
		assertEquals(chassi.energia(), a.custo(chassi)); // suporte não tem desconto
		a.gastarCusto(chassi);
		assertEquals(curto.energia() - 15, a.custo(curto));
		a.gastarCusto(curto);
		assertEquals(curto.energia(), a.custo(curto));
		assertEquals(1, a.mods.size()); // a defesa continua
		a.custoExtra = 10;
		assertEquals(curto.energia() + 10, a.custo(curto));
	}

	@Test
	void reacoesDoFrankocoNaoTomamOLugarDasProtecoes() {
		final Combatente f = galo("frankoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(f, ele);
		usar("gc020a017", f, ele, t); // Ímã de Retenção
		usar("gc020a013", f, ele, t); // Ombreira de Cascalho
		assertEquals("gc020a013", f.protecaoPara(true, "Terra").fonte);
		assertNull(f.protecaoPara(false, "Terra"));
		assertTrue(f.gastarReacoes(false, null).isEmpty());
		final var reacoes = f.gastarReacoes(true, null);
		assertEquals(1, reacoes.size());
		MotorSuporte.reagir(reacoes.get(0), f, ele, t);
		assertEquals(-20, ele.mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertTrue(f.gastarReacoes(true, null).isEmpty());

		usar("gc020a014", f, ele, t); // Captador de Faíscas: só golpe Elétrico
		assertEquals("gc020a014", f.protecaoPara(false, "Elétrico").fonte);
		assertNull(f.protecaoPara(false, "Fogo"));
		f.energia = 10;
		MotorSuporte.reagir(f.protecaoPara(false, "Elétrico"), f, ele, t);
		assertEquals(30, f.energia);

		usar("gc020a025", f, ele, t); // Polaridade de Retorno: levar golpe mágico barateia o próximo físico
		MotorSuporte.reagir(f.gastarReacoes(false, null).get(0), f, ele, t);
		final Golpe costura = golpe(f, "gc020o003");
		assertEquals(Math.max(0, costura.energia() - 20), f.custo(costura));
	}

	@Test
	void mareDaConscienciaSoDevolveFolegoNaChuva() {
		final Combatente s = galo("sirenoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(s, ele);
		usar("G107", s, ele, t);
		assertTrue(s.gastarReacoes(false, null).isEmpty());
		t.campo.invocar("chuva", 0);
		assertEquals(1, s.gastarReacoes(false, null).size());
	}

	@Test
	void marcasEGuardasDoFrankocoEDoRenacoco() {
		final Combatente f = galo("frankoco"), ele = galo("cocorak");
		final SuportesTest.Teste t = cena(f, ele);
		usar("gc020a024", f, ele, t); // Selo Antissutura: só a próxima cura rende menos
		ele.hp = 1;
		assertEquals(60, ele.curar(100));
		ele.hp = 1;
		assertEquals(100, ele.curar(100));

		usar("gc020a018", f, ele, t); // Bobina de Reserva
		assertEquals(45, f.gastarFolegoRodada());
		assertEquals(0, f.gastarFolegoRodada());

		usar("gc020a023", f, ele, t); // Arco de Interferência
		assertEquals(15, ele.mods.get(0).interferencia);
		assertTrue(ele.mods.get(0).reducao());

		final Combatente r = galo("renacoco");
		usar("gc019a024", r, ele, cena(r, ele)); // Guarda da Primeira Luz
		assertEquals("*", r.mods.get(0).bloqueiaEstado);
		assertFalse(r.mods.get(0).vazio());
	}
}
