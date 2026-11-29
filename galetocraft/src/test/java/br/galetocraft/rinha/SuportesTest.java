package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Campos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** Golpes de suporte, climas e santuários da Rinha, sem abrir o jogo. */
class SuportesTest {
	private static final Set<String> TIPOS = Set.of("campo", "mod", "cura", "protecao", "enfraquece", "troca", "armadilha",
			"limpar_armadilhas", "confinamento");

	/** Contexto de teste: dois times, sem esquiva (a não ser que o teste peça), notas guardadas. */
	private static final class Teste implements MotorSuporte.Contexto {
		final Campo campo = new Campo();
		final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
		final List<String> notas = new ArrayList<>();
		boolean esquiva;

		@Override
		public Campo campo() {
			return campo;
		}

		@Override
		public List<Combatente> time(Combatente c) {
			return meus.contains(c) ? meus : deles;
		}

		@Override
		public boolean emCampo(Combatente c) {
			return c == meus.get(0) || c == deles.get(0);
		}

		@Override
		public String nome(Combatente c) {
			return c.nome();
		}

		@Override
		public boolean esquivou(Combatente atk, Combatente def) {
			return esquiva;
		}

		/** Sorteio fixo: 0 faz toda chance acontecer; 0,99 faz nenhuma acontecer. */
		double sorteio = 0;

		@Override
		public double sorteio() {
			return sorteio;
		}

		@Override
		public void nota(MotorSuporte.Nota n) {
			notas.add(n.texto());
		}

		@Override
		public boolean armadilhaContra(Combatente c) {
			return false;
		}

		@Override
		public Combatente trocarPorGolpe(Combatente usuario) {
			return null;
		}

		@Override
		public void armar(Combatente usuario, String fonte, String nome, JsonObject efeito) {
			notas.add("armou " + nome);
		}

		@Override
		public void limparArmadilhas(Combatente usuario, JsonObject efeito) {}

		@Override
		public void confinar(Combatente usuario, JsonObject efeito) {}
	}

	private static Combatente galeto(Teste t, boolean meu, String especie) {
		final Combatente c = new Combatente(DadosGaletocraft.get().especie(especie),
				Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(7), 50), null);
		c.campo = t.campo;
		(meu ? t.meus : t.deles).add(c);
		return c;
	}

	private static void usar(String golpe, Combatente usuario, Combatente alvo, Teste t) {
		final JsonObject sup = Suportes.get().efeito(golpe);
		assertNotNull(sup, golpe);
		assertNull(MotorSuporte.bloqueio(sup, usuario, alvo, t.campo, t.time(usuario)), golpe);
		MotorSuporte.aplicar(sup, golpe, sup.get("nome").getAsString(), usuario, alvo, t);
	}

	private static int esperado(Combatente c, Atributo a, double fator) {
		return (int) Math.max(1, Math.round(c.atr(a) * fator));
	}

	@Test
	void todoSuporteDosGaletosDoJogoTemEfeito() {
		final Set<String> noMotor = Set.of("concentracao", "jardim_da_discordia", "polen_revigorante");
		final br.galetocraft.dados.Aprendizado ap = br.galetocraft.dados.Aprendizado.get();
		int conferidos = 0;
		for (int esp = 1; esp <= 5; esp++) {
			final List<br.galetocraft.dados.Aprendizado.Item> todos = new ArrayList<>(ap.porNivel(esp));
			todos.addAll(ap.porMestre(esp));
			for (br.galetocraft.dados.Aprendizado.Item g : todos) {
				final boolean ataque = "fisico".equals(g.categoria()) || "magico".equals(g.categoria());
				if (ataque || noMotor.contains(g.id()))
					continue;
				final JsonObject sup = Suportes.get().efeito(g.id());
				assertNotNull(sup, "suporte sem efeito: " + g.id() + " " + g.nome() + " (espécie " + esp + ")");
				for (JsonElement e : sup.getAsJsonArray("efeitos"))
					assertTrue(TIPOS.contains(e.getAsJsonObject().get("tipo").getAsString()), g.id());
				conferidos++;
			}
		}
		assertTrue(conferidos > 50, "conferidos: " + conferidos);
	}

	@Test
	void camposDoBanco() {
		final Campos.Def sol = Campos.get().def("ensolarado");
		assertTrue(sol.clima());
		assertEquals(4, sol.rodadas());
		assertEquals(0.25, sol.dano().get(Elemento.FOGO), 1e-9);
		assertEquals(-0.25, sol.dano().get(Elemento.AGUA), 1e-9);
		assertEquals(0.10, Campos.get().def("ventania").defesa().get(Elemento.AR).get(Atributo.DEFESA_MAGICA), 1e-9);
		assertFalse(Campos.get().def("santuario_raizes").clima());
		// os três golpes de assinatura que invocam campo apontam para campos que existem
		for (String id : List.of("prisao_abissal", "jardim_da_discordia", "sepultamento_do_deserto")) {
			final Golpe g = DadosGaletocraft.get().golpes(id.equals("prisao_abissal") ? 2 : id.equals("jardim_da_discordia") ? 3 : 4)
					.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
			final String campo = g.efeitoNucleo().getAsJsonObject("environment_invocation").get("field_id").getAsString();
			assertNotNull(Campos.get().def(campo), id + " → " + campo);
		}
	}

	@Test
	void climaSubstituiESomaComSantuario() {
		final Campo c = new Campo();
		assertNull(c.invocar("ventania"));
		assertEquals(0.25, c.bonusDano(Elemento.AR), 1e-9);
		assertEquals("ventania", c.invocar("tempestade_areia"));
		assertEquals("tempestade_areia", c.clima);
		assertNull(c.invocar("santuario_raizes"));
		// clima e santuário juntos: os bônus somam
		c.invocar("ensolarado");
		assertEquals(0.10 + 0.15, c.bonusDano(Elemento.PLANTA), 1e-9);
		assertEquals(0.04, c.curaFimDaRodada(DadosGaletocraft.get().especie("esporoco")), 1e-9);
		// 4 rodadas contando a da invocação
		assertTrue(c.contarRodada().isEmpty());
		assertTrue(c.contarRodada().isEmpty());
		assertTrue(c.contarRodada().isEmpty());
		assertEquals(List.of("ensolarado", "santuario_raizes"), c.contarRodada());
		assertTrue(c.ativos().isEmpty());
	}

	@Test
	void ventaniaDaDefesaAoGaletoDeAr() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		final int antes = cocorion.atrEfetivo(Atributo.DEFESA_MAGICA);
		t.campo.invocar("ventania");
		assertEquals(esperado(cocorion, Atributo.DEFESA_MAGICA, 1.10), cocorion.atrEfetivo(Atributo.DEFESA_MAGICA));
		assertTrue(cocorion.atrEfetivo(Atributo.DEFESA_MAGICA) > antes);
	}

	@Test
	void bonusProprioDuraAsDuasAcoesSeguintes() {
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		final Combatente outro = galeto(t, false, "cocorak");
		usar("G104", cocorrego, outro, t); // Véu de Maré: DfM +20% por 2 ações
		assertEquals(esperado(cocorrego, Atributo.DEFESA_MAGICA, 1.20), cocorrego.atrEfetivo(Atributo.DEFESA_MAGICA));
		cocorrego.contarAcao(); // a própria ação da ativação não conta
		cocorrego.contarAcao(); // 1ª ação seguinte
		assertEquals(1, cocorrego.mods.size());
		cocorrego.contarAcao(); // 2ª ação seguinte: acaba
		assertTrue(cocorrego.mods.isEmpty());
		// reaplicar o mesmo golpe renova, não acumula
		usar("G104", cocorrego, outro, t);
		usar("G104", cocorrego, outro, t);
		assertEquals(1, cocorrego.mods.size());
	}

	@Test
	void redutorMaisForteContraAlvoQueimado() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		alvo.estado = "Queimadura";
		usar("G013", pirococo, alvo, t); // Cinzas da Discórdia: −18% AtF contra queimado
		assertEquals(-18, alvo.mods.get(0).pct.get(Atributo.ATAQUE_FISICO));
		// a esquiva do alvo cancela o redutor
		final Combatente outro = galeto(t, false, "esporoco");
		t.esquiva = true;
		usar("G013", pirococo, outro, t);
		assertTrue(outro.mods.isEmpty());
	}

	@Test
	void golpeQueExigeClima() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		final JsonObject coracao = Suportes.get().efeito("G119");
		assertEquals("precisa de Ensolarado", MotorSuporte.bloqueio(coracao, pirococo, alvo, t.campo, t.meus));
		usar("G011", pirococo, alvo, t); // Chamado do Meio-Dia invoca Ensolarado
		assertTrue(t.campo.ativo("ensolarado"));
		assertNull(MotorSuporte.bloqueio(coracao, pirococo, alvo, t.campo, t.meus));
		// estado negativo do alvo e último golpe físico também são condições
		assertNotNull(MotorSuporte.bloqueio(Suportes.get().efeito("G124"), pirococo, alvo, t.campo, t.meus));
		alvo.ultimaCategoria = "fisico";
		assertNull(MotorSuporte.bloqueio(Suportes.get().efeito("G123"), pirococo, alvo, t.campo, t.meus));
	}

	@Test
	void climaQueSubstituiOutroDaOBonus() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorrego");
		t.campo.invocar("chuva");
		usar("G011", pirococo, alvo, t); // substituiu a Chuva: +10% DfM até a próxima ação
		assertEquals("ensolarado", t.campo.clima);
		assertEquals(10, pirococo.mods.get(0).pct.get(Atributo.DEFESA_MAGICA));
	}

	@Test
	void curaVaiNoAliadoMaisFerido() {
		final Teste t = new Teste();
		final Combatente ativo = galeto(t, true, "cocorrego");
		final Combatente reserva = galeto(t, true, "esporoco");
		galeto(t, false, "cocorak");
		reserva.hp = (int) (reserva.hpMax * 0.2);
		final int antes = reserva.hp;
		usar("G028", ativo, t.deles.get(0), t); // Banho Reparador: 20% + 5% abaixo de 30%
		assertEquals(Math.min(reserva.hpMax, antes + (int) Math.ceil(reserva.hpMax * 0.25)), reserva.hp);
		assertEquals(ativo.hpMax, ativo.hp);
	}

	@Test
	void esquivaDisparaEfeitoUmaVez() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		galeto(t, false, "cocorak");
		usar("G105", cocorion, t.deles.get(0), t); // Passo de Vendaval: Agi +22%; ao esquivar vira DfF +12%
		assertEquals(22, cocorion.mods.get(0).pct.get(Atributo.VELOCIDADE));
		MotorSuporte.aoEsquivar(cocorion, t);
		assertEquals(1, cocorion.mods.size());
		assertEquals(12, cocorion.mods.get(0).pct.get(Atributo.DEFESA_FISICA));
		assertNull(cocorion.mods.get(0).pct.get(Atributo.VELOCIDADE));
		// Corrente de Evasão: esquiva +8 pontos
		usar("G068", cocorion, t.deles.get(0), t);
		assertEquals(8, cocorion.esquivaExtra());
	}

	@Test
	void seivaDeFerroIgnoraReducaoNoSantuario() {
		final Teste t = new Teste();
		final Combatente esporoco = galeto(t, true, "esporoco");
		final Combatente pirococo = galeto(t, false, "pirococo");
		t.campo.invocar("santuario_raizes");
		usar("G109", esporoco, pirococo, t);
		usar("G013", pirococo, esporoco, t); // a primeira redução é ignorada
		assertEquals(1, esporoco.mods.size());
		usar("G013", pirococo, esporoco, t); // a segunda pega
		assertEquals(2, esporoco.mods.size());
	}

	@Test
	void protecoes() {
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		galeto(t, false, "cocorak");
		usar("revide_das_mares", cocorrego, t.deles.get(0), t);
		final Protecao p = cocorrego.protecaoPara(true);
		assertNotNull(p);
		assertNull(cocorrego.protecaoPara(false)); // só golpe físico
		assertEquals(45, p.reducao(true, 0));
		assertEquals(1.0, p.devolve, 1e-9);
		assertTrue(p.semEsquiva);
		assertEquals(1, p.hpMinimo);
		// dura até a próxima ação do Cocórrego
		cocorrego.contarAcao();
		assertNotNull(cocorrego.protecaoPara(true));
		cocorrego.contarAcao();
		assertNull(cocorrego.protecaoPara(true));
		// Casca Compartilhada: 20% no primeiro acerto mágico, 35% no segundo
		usar("G042", cocorrego, t.deles.get(0), t);
		assertEquals(20, cocorrego.protecaoPara(false).reducao(false, 0));
		assertEquals(35, cocorrego.protecaoPara(false).reducao(false, 1));
	}

	// ------------------------------------------------------------------ golpes de ataque do Cocórak e do Cocórion

	private static Golpe golpe(int especie, String id) {
		for (Golpe g : DadosGaletocraft.get().golpes(especie))
			if (g.id().equals(id))
				return g;
		// golpe de Mestre: o motor só precisa do id, do nome, do poder e do núcleo
		final br.galetocraft.dados.Aprendizado.Item it = br.galetocraft.dados.Aprendizado.get().porMestre(especie).stream()
				.filter(i -> i.id().equals(id)).findFirst().orElseThrow(() -> new AssertionError("golpe ausente: " + id));
		return new Golpe(especie, "mestre", 0, it.id(), it.nome(), it.elemento(), it.categoria(), it.poder(), 0, null, null,
				null, null, it.efeitoNucleo() == null ? new JsonObject() : it.efeitoNucleo());
	}

	private static final Set<String> CONDICOES = Set.of("clima", "sem_clima", "santuario", "alvo_estado", "usuario_estado",
			"alvo_bonus", "alvo_sem_bonus", "velocidade", "velocidade_razao", "alvo_energia_menor", "alvo_preso",
			"alvo_usou_suporte", "usuario_sofreu_dano_estado", "usuario_sofreu_dano_armadilha", "usuario_esquivou",
			"usuario_entrou_por_troca", "nao");

	private static void conferirCondicoes(JsonObject se, String id) {
		for (var c : se.entrySet()) {
			assertTrue(CONDICOES.contains(c.getKey()), id + ": condição desconhecida " + c.getKey());
			if (c.getKey().equals("nao"))
				conferirCondicoes(c.getValue().getAsJsonObject(), id);
		}
	}

	@Test
	void ataquesSoUsamCondicoesConhecidas() {
		final java.util.Map<String, JsonObject> todos = new java.util.LinkedHashMap<>();
		for (String id : List.of("G044", "G045", "G087", "G046", "G047", "G003", "G004", "G005", "gc017o003", "G002", "G088",
				"G091", "G057", "G058", "G059", "G072", "G060", "G061", "G071", "G074", "G073", "G086", "gc016o003"))
			todos.put(id, Suportes.get().ataque(id));
		for (var e : todos.entrySet()) {
			assertNotNull(e.getValue(), e.getKey());
			for (String k : List.of("poder_se", "apos_dano"))
				if (e.getValue().has(k))
					for (JsonElement r : e.getValue().getAsJsonArray(k))
						if (r.getAsJsonObject().has("se"))
							conferirCondicoes(r.getAsJsonObject().getAsJsonObject("se"), e.getKey());
		}
	}

	@Test
	void poderCondicional() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		final Combatente alvo = galeto(t, false, "cocorion");
		// Cabeçada de Basalto: 105 contra alvo com bônus de Defesa Física
		final Golpe cabecada = golpe(4, "G045");
		assertEquals(85, MotorSuporte.poder(cabecada, cocorak, alvo, t.campo));
		usar("G102", alvo, cocorak, t); // Couraça do Subsolo no alvo: DfF +22%
		assertEquals(105, MotorSuporte.poder(cabecada, cocorak, alvo, t.campo));
		// Sepultamento do Deserto (núcleo do banco): 240 contra alvo preso pela Prisão das Areias
		final Golpe sepultamento = golpe(4, "sepultamento_do_deserto");
		assertEquals(200, MotorSuporte.poder(sepultamento, cocorak, alvo, t.campo));
		assertTrue(golpe(4, "prisao_das_areias").marca("bloqueia_troca_voluntaria"));
		alvo.presoAcoes = 2;
		assertEquals(240, MotorSuporte.poder(sepultamento, cocorak, alvo, t.campo));
		alvo.contarAcao();
		alvo.contarAcao();
		assertEquals(200, MotorSuporte.poder(sepultamento, cocorak, alvo, t.campo));
		// Lança de Obsidiana: ignora 20% dos bônus de defesa; 135 depois de sofrer dano de estado
		final Golpe lanca = golpe(4, "G047");
		assertEquals(0.20, MotorSuporte.ignoraBonusDefesa(lanca), 1e-9);
		cocorak.sofreuDanoEstado = true;
		assertEquals(135, MotorSuporte.poder(lanca, cocorak, alvo, t.campo));
		// Impacto Blindado usa 80% da Defesa Física como ataque
		assertEquals(0.8, golpe(4, "impacto_blindado").numero("fracao_defesa_fisica_para_calculo_ataque", 1.0), 1e-9);
	}

	@Test
	void julgamentoDosCeusPelaAgilidade() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		final Combatente alvo = galeto(t, false, "cocorak");
		final Golpe julgamento = golpe(5, "julgamento_dos_ceus");
		final boolean rapido = cocorion.atrEfetivo(Atributo.VELOCIDADE) >= 1.5 * alvo.atrEfetivo(Atributo.VELOCIDADE);
		assertEquals(rapido ? 200 : 160, MotorSuporte.poder(julgamento, cocorion, alvo, t.campo));
		// alvo bem mais lento: 200
		final Modificador lento = new Modificador("teste", "teste", 0);
		lento.pct.put(Atributo.VELOCIDADE, -60);
		alvo.aplicarMod(lento);
		assertEquals(200, MotorSuporte.poder(julgamento, cocorion, alvo, t.campo));
		// Lâminas de Vento: chance própria de segundo golpe no núcleo
		final Golpe laminas = golpe(5, "laminas_de_vento");
		assertTrue(laminas.marca("possui_chance_intrinseca_segundo_golpe"));
		assertEquals(0.25, laminas.numero("chance_intrinseca", 0), 1e-9);
	}

	@Test
	void efeitosDepoisDoDano() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		final Combatente alvo = galeto(t, false, "cocorion");
		// Marreta de Barro: Agi −15% por 2 ações; na Tempestade de Areia, por 1 ação e DfF −8%
		MotorSuporte.aposDano(golpe(4, "G044"), cocorak, alvo, t);
		assertEquals(-15, alvo.mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertEquals(2, alvo.mods.get(0).acoes);
		t.campo.invocar("tempestade_areia");
		MotorSuporte.aposDano(golpe(4, "G044"), cocorak, alvo, t);
		assertEquals(1, alvo.mods.get(0).acoes);
		assertEquals(-8, alvo.mods.get(0).pct.get(Atributo.DEFESA_FISICA));
		// Pisão Sísmico: alvo já Tonto perde 12 de fôlego
		alvo.estado = "Tontura";
		alvo.energia = 50;
		MotorSuporte.aposDano(golpe(4, "G046"), cocorak, alvo, t);
		assertEquals(38, alvo.energia);
		// Garra Vulcânica: desfaz o bônus de Defesa Física mais recente
		usar("G102", alvo, cocorak, t);
		final int antes = alvo.mods.size();
		MotorSuporte.aposDano(golpe(4, "G004"), cocorak, alvo, t);
		assertEquals(antes - 1, alvo.mods.size());
		// Pedrada de Seiva: 25% de chance (sorteio 0,99 = não acontece)
		final Combatente outro = galeto(t, false, "esporoco");
		t.sorteio = 0.99;
		MotorSuporte.aposDano(golpe(4, "gc017o003"), cocorak, outro, t);
		assertTrue(outro.mods.isEmpty());
		t.sorteio = 0;
		MotorSuporte.aposDano(golpe(4, "gc017o003"), cocorak, outro, t);
		assertEquals(-10, outro.mods.get(0).pct.get(Atributo.VELOCIDADE));
	}

	// ------------------------------------------------------------------ ataques do Pirococó, Cocórrego e Esporocó

	@Test
	void estadoPelasRegrasDoGolpe() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "esporoco");
		// Sopro de Cinzas: Queimadura sem Chuva; sob Chuva, não queima e o poder vai a 80
		final Golpe sopro = golpe(1, "G007");
		assertEquals("Queimadura", MotorSuporte.estadoDoGolpe(sopro, pirococo, alvo, t.campo).estado());
		t.campo.invocar("chuva");
		assertNull(MotorSuporte.estadoDoGolpe(sopro, pirococo, alvo, t.campo));
		assertEquals(80, MotorSuporte.poder(sopro, pirococo, alvo, t.campo));
		// Estouro de Magma: só queima com Ensolarado (25%)
		final Golpe estouro = golpe(1, "G010");
		assertNull(MotorSuporte.estadoDoGolpe(estouro, pirococo, alvo, t.campo));
		t.campo.invocar("ensolarado");
		assertEquals(0.25, MotorSuporte.estadoDoGolpe(estouro, pirococo, alvo, t.campo).chance(), 1e-9);
		// Espiral de Monção: o banco não tem o estado no núcleo; 20%, ou 30% na Ventania
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		final Golpe moncao = golpe(2, "gc016o005");
		assertEquals("Afogamento", MotorSuporte.estadoDoGolpe(moncao, cocorrego, alvo, t.campo).estado());
		assertEquals(0.20, MotorSuporte.estadoDoGolpe(moncao, cocorrego, alvo, t.campo).chance(), 1e-9);
		t.campo.invocar("ventania");
		assertEquals(0.30, MotorSuporte.estadoDoGolpe(moncao, cocorrego, alvo, t.campo).chance(), 1e-9);
	}

	@Test
	void danoExtraEPoderSoNoPrimeiroAcerto() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		// Arrasto Magmático (núcleo do banco): +20% contra alvo queimado, nos dois acertos
		alvo.estado = "Queimadura";
		assertEquals(20, MotorSuporte.danoExtra(golpe(1, "G144"), pirococo, alvo, t.campo)[0], 1e-9);
		// Floração da Fornalha: +12% só no primeiro acerto contra alvo envenenado
		alvo.estado = "Envenenamento";
		final double[] floracao = MotorSuporte.danoExtra(golpe(1, "gc018o005"), pirococo, alvo, t.campo);
		assertEquals(0, floracao[0], 1e-9);
		assertEquals(12, floracao[1], 1e-9);
		// Arrebento de Raiz-Pedra: 110 no primeiro acerto contra alvo com Agilidade reduzida; o segundo segue 95
		final Combatente esporoco = galeto(t, true, "esporoco");
		final Golpe arrebento = golpe(3, "gc017o005");
		assertEquals(95, MotorSuporte.poder(arrebento, esporoco, alvo, t.campo));
		final Modificador lento = new Modificador("G138", "Raízes na Espora", 1);
		lento.pct.put(Atributo.VELOCIDADE, -22);
		alvo.aplicarMod(lento);
		assertEquals(110, MotorSuporte.poder(arrebento, esporoco, alvo, t.campo));
		assertEquals(95, MotorSuporte.poderSegundoAcerto(arrebento, esporoco, alvo, t.campo));
	}

	@Test
	void regrasDeCuraEReducao() {
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		final Combatente alvo = galeto(t, false, "cocorak");
		// Gota Disparada e Estalo das Brânquias: poder maior depois de receber cura
		assertEquals(40, MotorSuporte.poder(golpe(2, "G020"), cocorrego, alvo, t.campo));
		assertEquals(75, MotorSuporte.poder(golpe(2, "estalo_das_branquias"), cocorrego, alvo, t.campo));
		cocorrego.hp -= 30;
		cocorrego.curar(10);
		assertEquals(55, MotorSuporte.poder(golpe(2, "G020"), cocorrego, alvo, t.campo));
		assertEquals(95, MotorSuporte.poder(golpe(2, "estalo_das_branquias"), cocorrego, alvo, t.campo));
		cocorrego.contarAcao();
		assertEquals(40, MotorSuporte.poder(golpe(2, "G020"), cocorrego, alvo, t.campo));
		// Pancada de Maré: ignora a próxima redução de Agilidade, não as outras
		MotorSuporte.aposDano(golpe(2, "G017"), cocorrego, alvo, t);
		usar("G013", alvo, cocorrego, t); // AtF −12%: pega
		final Modificador lento = new Modificador("teste", "teste", 2);
		lento.pct.put(Atributo.VELOCIDADE, -20);
		assertFalse(cocorrego.aplicarMod(lento)); // Agilidade: ignorada
		// Néctar Corrosivo: com bônus de DfM no alvo, desfaz o bônus e não reduz
		final Combatente esporoco = galeto(t, true, "esporoco");
		usar("G104", alvo, esporoco, t); // Véu de Maré no alvo: DfM +20%
		final int antes = alvo.mods.size();
		MotorSuporte.aposDano(golpe(3, "G036"), esporoco, alvo, t);
		assertEquals(antes - 1, alvo.mods.size());
		assertTrue(alvo.mods.stream().noneMatch(m -> m.pct.getOrDefault(Atributo.DEFESA_MAGICA, 0) < 0));
		MotorSuporte.aposDano(golpe(3, "G036"), esporoco, alvo, t); // sem bônus: reduz 12%
		assertTrue(alvo.mods.stream().anyMatch(m -> m.pct.getOrDefault(Atributo.DEFESA_MAGICA, 0) == -12));
		// Chuva de Folhas-Lança: passa a redução de AtM do usuário para o alvo envenenado
		final Modificador fraco = new Modificador("G129", "Ruído de Barragem", 2);
		fraco.pct.put(Atributo.ATAQUE_MAGICO, -18);
		esporoco.aplicarMod(fraco);
		alvo.estado = "Envenenamento";
		MotorSuporte.aposDano(golpe(3, "G038"), esporoco, alvo, t);
		assertTrue(esporoco.mods.stream().noneMatch(m -> m.pct.getOrDefault(Atributo.ATAQUE_MAGICO, 0) < 0));
		assertTrue(alvo.mods.stream().anyMatch(m -> m.pct.getOrDefault(Atributo.ATAQUE_MAGICO, 0) == -18));
	}

	@Test
	void espiralDeClorofilaDepoisDeCurarAReserva() {
		final Teste t = new Teste();
		final Combatente esporoco = galeto(t, true, "esporoco");
		final Combatente reserva = galeto(t, true, "cocorrego");
		final Combatente alvo = galeto(t, false, "pirococo");
		reserva.hp = reserva.hpMax / 3;
		usar("G041", esporoco, alvo, t); // Fotossíntese de Poleiro cura o aliado da reserva
		esporoco.contarAcao(); // fim da ação da cura
		assertEquals(120, MotorSuporte.poder(golpe(3, "G037"), esporoco, alvo, t.campo));
		esporoco.contarAcao();
		assertEquals(100, MotorSuporte.poder(golpe(3, "G037"), esporoco, alvo, t.campo));
		// Manto de Cinza Viva: proteção de 35% no próximo acerto, mesmo se o golpe errar
		final Combatente pirococo = alvo;
		MotorSuporte.aposAcao(golpe(1, "gc015o004"), pirococo, esporoco, t);
		assertEquals(35, pirococo.protecaoPara(true).reducao(true, 0));
		assertEquals(35, pirococo.protecaoPara(false).reducao(false, 0));
	}

	@Test
	void sairDeCampoLimpaTudo() {
		final Teste t = new Teste();
		final Combatente c = galeto(t, true, "cocorak");
		galeto(t, false, "pirococo");
		usar("G143", c, t.deles.get(0), t); // Armadura de Brasa: até sair de campo
		usar("G054", c, t.deles.get(0), t);
		for (int i = 0; i < 10; i++)
			c.contarAcao();
		assertEquals(1, c.mods.size());
		c.sairDeCampo();
		assertTrue(c.mods.isEmpty());
		assertTrue(c.protecoes.isEmpty());
	}
}
