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
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Suportes;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** Golpes de suporte, climas, santuários e regras dos ataques (grande balanceamento de 29/11), sem abrir o jogo. */
class SuportesTest {
	/** Tipos de efeito que o motor conhece (um tipo novo nos dados sem código quebraria em silêncio). */
	private static final Set<String> TIPOS = Set.of("campo", "mod", "cura", "protecao", "enfraquece", "troca", "armadilha",
			"limpar_armadilhas", "confinamento", "estado", "cura_estado_bando", "alivio", "expor", "romper", "dissipa_campo",
			"energia", "limpa_redutores", "prender", "veneno_avanca", "remove_bonus_todos", "pressao", "remove_bonus",
			"transfere_reducao", "torcida", "escudo", "ressuscita", "ascensao", "limpa_estado", "em", "sacrificio", "marca");
	/** Chaves de regra dos ataques (ataques.json) que o motor lê. */
	private static final Set<String> REGRAS = Set.of("nome", "texto", "falta", "poder_se", "apos_dano", "apos_acao",
			"estado_regras", "dano_extra", "ignora_bonus_defesa", "prioridade", "acertos", "acertos_se", "sequencia",
			"pressao_extra", "precisao_total", "ignora_guarda", "recuo", "dreno", "bonus_regiao", "vigor_perdido", "invoca",
			"usa_defesa", "quebra", "sem_esquiva", "ignora_protecao", "especial", "ignora_defesa_se", "folego_esquivado");
	private static final Set<String> CONDICOES = Set.of("clima", "sem_clima", "santuario", "alvo_estado", "usuario_estado",
			"alvo_bonus", "alvo_sem_bonus", "velocidade", "velocidade_razao", "alvo_energia_menor", "alvo_energia_maior",
			"usuario_energia_menor", "alvo_protegido", "usuario_bonus", "alvo_reducao", "usuario_curado",
			"usuario_curou_reserva", "alvo_entrou_por_troca", "alvo_preso", "alvo_usou_suporte", "usuario_sofreu_dano_estado",
			"usuario_sofreu_dano_armadilha", "usuario_esquivou", "usuario_entrou_por_troca", "usuario_renasceu",
			"usuario_atingido", "alvo_vigor_menor", "alvo_mais_folego", "alvo_menos_folego", "torcida_minima", "nao",
			"defesa_vence_ataque");

	/** Contexto de teste: dois times, sem esquiva (a não ser que o teste peça), notas guardadas. */
	static final class Teste implements MotorSuporte.Contexto {
		final Campo campo = new Campo();
		final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
		final List<String> notas = new ArrayList<>();
		boolean esquiva;
		int armadilhas;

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
		public Combatente adversario(Combatente c) {
			return meus.contains(c) ? deles.get(0) : meus.get(0);
		}

		/** Dano somado do Espinheiro Territorial. */
		double espinhos;

		@Override
		public void acumularArmadilha(Combatente dono, String fonte, String nome, double dano) {
			espinhos += dano;
		}

		/** Troca pelo segundo do time (como a Rinha: quem sai perde os bônus). */
		@Override
		public Combatente trocarPorGolpe(Combatente usuario) {
			final List<Combatente> time = time(usuario);
			if (time.size() < 2)
				return null;
			usuario.sairDeCampo();
			time.remove(usuario);
			time.add(usuario);
			return time.get(0);
		}

		@Override
		public void armar(Combatente usuario, String fonte, String nome, JsonObject efeito) {
			notas.add("armou " + nome);
		}

		@Override
		public boolean limparArmadilhas(Combatente usuario, JsonObject efeito) {
			final boolean havia = armadilhas > 0;
			armadilhas = 0;
			return havia;
		}

		@Override
		public void confinar(Combatente usuario, JsonObject efeito) {}

		/** Torcida mexida pelos golpes: "nome +15". */
		final List<String> torcidas = new ArrayList<>();

		@Override
		public void torcida(Combatente quem, int quanto, String golpe) {
			torcidas.add(quem.nome() + " " + (quanto > 0 ? "+" : "") + quanto);
		}

		@Override
		public boolean darEstado(Combatente alvo, String estado) {
			if (alvo.estado != null || alvo.imuneA(estado) != null)
				return false;
			alvo.estado = estado;
			return true;
		}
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

	private static Golpe golpe(int especie, String id) {
		for (Golpe g : DadosGaletocraft.get().golpes(especie))
			if (g.id().equals(id))
				return g;
		// golpe da grade (nível ou Mestre): o motor só precisa do id, do nome, do poder, do fôlego, do estado e do núcleo
		final List<br.galetocraft.dados.Aprendizado.Item> grade = new ArrayList<>(br.galetocraft.dados.Aprendizado.get().porNivel(especie));
		grade.addAll(br.galetocraft.dados.Aprendizado.get().porMestre(especie));
		final br.galetocraft.dados.Aprendizado.Item it = grade.stream().filter(i -> i.id().equals(id)).findFirst()
				.orElseThrow(() -> new AssertionError("golpe ausente: " + id));
		return new Golpe(especie, "mestre", 0, it.id(), it.nome(), it.elemento(), it.categoria(), it.poder(), it.energia(), null, null,
				it.estado(), it.chanceEstado(), it.efeitoNucleo() == null ? new JsonObject() : it.efeitoNucleo());
	}

	private static List<br.galetocraft.dados.Aprendizado.Item> todosDosGaletosDoJogo() {
		final br.galetocraft.dados.Aprendizado ap = br.galetocraft.dados.Aprendizado.get();
		final List<br.galetocraft.dados.Aprendizado.Item> todos = new ArrayList<>();
		for (int esp = 1; esp <= DadosGaletocraft.get().totalEspecies(); esp++) { // quem não tem grade fica vazio
			todos.addAll(ap.porNivel(esp));
			todos.addAll(ap.porMestre(esp));
		}
		return todos;
	}

	// ------------------------------------------------------------------ cobertura dos dados

	@Test
	void todoSuporteDosGaletosDoJogoTemEfeitoConhecido() {
		final Set<String> noMotor = Set.of("concentracao", "jardim_da_discordia");
		int conferidos = 0;
		for (br.galetocraft.dados.Aprendizado.Item g : todosDosGaletosDoJogo()) {
			final boolean ataque = "fisico".equals(g.categoria()) || "magico".equals(g.categoria());
			if (ataque || noMotor.contains(g.id()))
				continue;
			final JsonObject sup = Suportes.get().efeito(g.id());
			assertNotNull(sup, "suporte sem efeito: " + g.id() + " " + g.nome());
			assertFalse(sup.getAsJsonArray("efeitos").isEmpty(), g.id());
			for (JsonElement e : sup.getAsJsonArray("efeitos"))
				assertTrue(TIPOS.contains(e.getAsJsonObject().get("tipo").getAsString()), g.id());
			conferidos++;
		}
		assertTrue(conferidos > 50, "conferidos: " + conferidos);
	}

	private static void conferirCondicoes(JsonObject se, String id) {
		for (var c : se.entrySet()) {
			assertTrue(CONDICOES.contains(c.getKey()), id + ": condição desconhecida " + c.getKey());
			if (c.getKey().equals("nao"))
				conferirCondicoes(c.getValue().getAsJsonObject(), id);
		}
	}

	@Test
	void ataquesSoUsamRegrasECondicoesConhecidas() {
		int conferidos = 0;
		for (br.galetocraft.dados.Aprendizado.Item g : todosDosGaletosDoJogo()) {
			final JsonObject atq = Suportes.get().ataque(g.id());
			if (atq == null)
				continue;
			conferidos++;
			for (var k : atq.entrySet())
				assertTrue(REGRAS.contains(k.getKey()), g.id() + ": regra desconhecida " + k.getKey());
			for (String k : List.of("poder_se", "apos_dano", "apos_acao", "estado_regras", "dano_extra"))
				if (atq.has(k))
					for (JsonElement r : atq.getAsJsonArray(k)) {
						final JsonObject o = r.getAsJsonObject();
						if (o.has("se"))
							conferirCondicoes(o.getAsJsonObject("se"), g.id());
						if (o.has("tipo"))
							assertTrue(TIPOS.contains(o.get("tipo").getAsString()), g.id() + ": " + o.get("tipo"));
					}
			if (atq.has("acertos_se"))
				conferirCondicoes(atq.getAsJsonObject("acertos_se").getAsJsonObject("se"), g.id());
		}
		assertTrue(conferidos > 60, "conferidos: " + conferidos);
	}

	@Test
	void choqueEnfimTemGolpes() {
		int comChoque = 0;
		for (br.galetocraft.dados.Aprendizado.Item g : todosDosGaletosDoJogo())
			if ("Paralisia".equals(g.estado()))
				comChoque++;
		assertTrue(comChoque >= 6, "golpes com Choque: " + comChoque);
	}

	// ------------------------------------------------------------------ campos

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
	void suporteDeClimaDuraCincoRodadasECustaVinte() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		usar("G011", pirococo, alvo, t); // Chamado do Meio-Dia
		assertEquals(5, t.campo.rodadas("ensolarado"));
		assertEquals(20, golpe(1, "G011").energia());
		// o clima que vem junto de um ataque dura as 4 do banco
		MotorSuporte.invocar("chuva", pirococo, t);
		assertEquals(4, t.campo.rodadas("chuva"));
		// Terreiro Purificado desfaz clima e santuário e devolve fôlego
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		cocorrego.energia = 40;
		usar("G100", cocorrego, alvo, t);
		assertTrue(t.campo.ativos().isEmpty());
		assertEquals(55, cocorrego.energia);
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

	// ------------------------------------------------------------------ bônus e redutores

	@Test
	void bonusDeDanoDuraAsAcoesSeguintes() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		final Combatente outro = galeto(t, false, "cocorak");
		usar("G108", cocorion, outro, t); // Caçada Cortavento: +40% de dano e +20% de Agilidade por 3 ações
		assertEquals(40, cocorion.danoCausado());
		assertEquals(esperado(cocorion, Atributo.VELOCIDADE, 1.20), cocorion.atrEfetivo(Atributo.VELOCIDADE));
		cocorion.contarAcao(); // a própria ação da ativação não conta
		for (int i = 0; i < 2; i++)
			cocorion.contarAcao();
		assertEquals(40, cocorion.danoCausado());
		cocorion.contarAcao(); // 3ª ação seguinte: acaba
		assertEquals(0, cocorion.danoCausado());
		// reaplicar o mesmo golpe renova, não acumula; golpes diferentes somam (com teto de +100%)
		usar("G108", cocorion, outro, t);
		usar("G108", cocorion, outro, t);
		assertEquals(1, cocorion.mods.size());
		t.campo.invocar("ventania");
		usar("G118", cocorion, outro, t); // Dança do Zênite: +20% de dano
		assertEquals(60, cocorion.danoCausado());
		// Rugido de Sufoco no adversário: os golpes dele causam 30% menos
		usar("G123", cocorion, outro, t);
		assertEquals(-30, outro.danoCausado());
	}

	@Test
	void danoRecebidoPorCategoria() {
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		final Combatente outro = galeto(t, false, "pirococo");
		usar("G104", cocorrego, outro, t); // Véu de Maré: −35% de dano mágico recebido, até sair de campo
		assertEquals(-35, cocorrego.danoRecebido(false));
		assertEquals(0, cocorrego.danoRecebido(true));
		usar("G042", cocorrego, outro, t); // Casca Compartilhada: −30% em tudo (soma, com piso de −60%)
		assertEquals(-60, cocorrego.danoRecebido(false));
		assertEquals(-30, cocorrego.danoRecebido(true));
	}

	@Test
	void cargaValeNoProximoGolpeDaCategoriaESome() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		galeto(t, false, "pirococo");
		usar("G116", cocorak, t.deles.get(0), t); // Fúria da Bigorna: próximo físico +70%, Defesas −20% até lá
		assertEquals(esperado(cocorak, Atributo.DEFESA_FISICA, 0.80), cocorak.atrEfetivo(Atributo.DEFESA_FISICA));
		assertEquals(0, cocorak.gastarCarga(false)); // golpe mágico não gasta
		assertEquals(70, cocorak.gastarCarga(true));
		assertEquals(0, cocorak.gastarCarga(true));
		assertEquals(cocorak.atr(Atributo.DEFESA_FISICA), cocorak.atrEfetivo(Atributo.DEFESA_FISICA)); // o custo some junto
	}

	@Test
	void seivaDeFerroIgnoraRedutores() {
		final Teste t = new Teste();
		final Combatente esporoco = galeto(t, true, "esporoco");
		final Combatente cocorion = galeto(t, false, "cocorion");
		usar("G109", esporoco, cocorion, t); // +30% nas Defesas e imune a redutores
		usar("G121", cocorion, esporoco, t); // Resina nas Articulações: −35% de Agilidade
		assertEquals(1, esporoco.mods.size());
		assertEquals(esperado(esporoco, Atributo.VELOCIDADE, 1.0), esporoco.atrEfetivo(Atributo.VELOCIDADE));
	}

	@Test
	void passoFirmeLimpaRedutores() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		final Combatente cocorak = galeto(t, false, "cocorak");
		usar("G126", cocorak, cocorion, t); // Areia nos Encaixes: −25% Agi e −20% DfF
		assertEquals(1, cocorion.mods.size());
		usar("G099", cocorion, cocorak, t); // Passo Firme
		assertEquals(1, cocorion.mods.size());
		assertEquals(20, cocorion.mods.get(0).pct.get(Atributo.VELOCIDADE));
		// na Tempestade de Areia a Areia nos Encaixes pesa mais
		t.campo.invocar("tempestade_areia");
		usar("G126", cocorak, cocorion, t);
		assertTrue(cocorion.mods.stream().anyMatch(m -> m.pct.getOrDefault(Atributo.VELOCIDADE, 0) == -35));
	}

	// ------------------------------------------------------------------ estados

	@Test
	void estadoGarantidoEImunidade() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		usar("G013", pirococo, alvo, t); // Cinzas da Discórdia: Chamusca garantida
		assertEquals("Queimadura", alvo.estado);
		// a esquiva do alvo cancela
		final Combatente outro = galeto(t, false, "esporoco");
		t.esquiva = true;
		usar("G013", pirococo, outro, t);
		assertNull(outro.estado);
		t.esquiva = false;
		// Redoma de Orvalho: imune a estados por 4 ações
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		usar("gc016o004", cocorrego, alvo, t);
		usar("G013", pirococo, cocorrego, t);
		assertNull(cocorrego.estado);
		// Cuidado de Plumagem tira o estado do bando
		pirococo.estado = "Paralisia";
		usar("G097", cocorrego, alvo, t);
		assertNull(pirococo.estado);
	}

	@Test
	void choqueTiraUmQuartoDaAgilidade() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		final int antes = cocorion.atrEfetivo(Atributo.VELOCIDADE);
		cocorion.estado = "Paralisia";
		assertEquals(Math.round(antes * (1 - Regras.PARALISIA_VELOCIDADE)), cocorion.atrEfetivo(Atributo.VELOCIDADE), 1);
	}

	// ------------------------------------------------------------------ curas e efeitos por rodada

	@Test
	void curas() {
		final Teste t = new Teste();
		final Combatente ativo = galeto(t, true, "cocorrego");
		final Combatente reserva = galeto(t, true, "esporoco");
		galeto(t, false, "cocorak");
		reserva.hp = (int) (reserva.hpMax * 0.2);
		final int antes = reserva.hp;
		usar("G028", ativo, t.deles.get(0), t); // Banho Reparador: 40% no mais ferido, até na reserva
		assertEquals(Math.min(reserva.hpMax, antes + (int) Math.ceil(reserva.hpMax * 0.40)), reserva.hp);
		assertEquals(ativo.hpMax, ativo.hp);
		// Reacender: 35%, ou 50% no Ensolarado
		final Teste t2 = new Teste();
		final Combatente pirococo = galeto(t2, true, "pirococo");
		galeto(t2, false, "cocorak");
		pirococo.hp = 1;
		t2.campo.invocar("ensolarado");
		usar("G014", pirococo, t2.deles.get(0), t2);
		assertEquals(1 + (int) Math.ceil(pirococo.hpMax * 0.5), pirococo.hp);
	}

	@Test
	void efeitosDeRodadaContamRodadas() {
		final Teste t = new Teste();
		final Combatente esporoco = galeto(t, true, "esporoco");
		final Combatente alvo = galeto(t, false, "cocorak");
		usar("elo_regenerativo", esporoco, alvo, t);
		usar("G138", esporoco, alvo, t); // Raízes na Espora: no alvo, drena para a Esporocó
		final Modificador elo = esporoco.mods.get(0), raizes = alvo.mods.get(0);
		assertEquals(0.08, elo.curaRodada, 1e-9);
		assertEquals(5, elo.rodadas);
		assertEquals(0.08, raizes.drenoRodada, 1e-9);
		assertEquals(esporoco, raizes.drenoPara);
		// contar ações não acaba efeitos de rodada
		for (int i = 0; i < 6; i++)
			esporoco.contarAcao();
		assertEquals(1, esporoco.mods.size());
	}

	// ------------------------------------------------------------------ Mira

	@Test
	void golpesDaTorcida() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		// Pouso Estratégico: +30 na torcida de quem usa e cura 10%
		usar("G095", pirococo, alvo, t);
		assertEquals(List.of("Pirococó +30"), t.torcidas);
		// Cinza nos Olhos: −25% de precisão no adversário e esfria a torcida dele
		usar("G131", pirococo, alvo, t);
		assertEquals("Cocórak -25", t.torcidas.get(1));
		assertEquals(-25, alvo.precisaoExtra());
		// Eco do Cocoricó e Grito Harmônico animam a torcida depois do dano
		MotorSuporte.aposDano(golpe(1, "G093"), pirococo, alvo, t);
		assertEquals("Pirococó +20", t.torcidas.get(2));
		// Cabeçada de Basalto: +30% de dano com a torcida em 50 ou mais
		final Combatente cocorak = galeto(t, true, "cocorak");
		cocorak.torcida = 40;
		assertEquals(0, MotorSuporte.danoExtra(golpe(4, "G045"), cocorak, alvo, t.campo)[0], 1e-9);
		cocorak.torcida = 50;
		assertEquals(30, MotorSuporte.danoExtra(golpe(4, "G045"), cocorak, alvo, t.campo)[0], 1e-9);
	}

	@Test
	void golpesQueSaiamDaMira() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		final Combatente alvo = galeto(t, false, "cocorion");
		// nenhum golpe do jogo usa mais pressão, precisão de região nem Guarda
		for (br.galetocraft.dados.Aprendizado.Item g : todosDosGaletosDoJogo()) {
			final JsonObject atq = Suportes.get().ataque(g.id());
			if (atq != null)
				for (String k : List.of("pressao_extra", "precisao_total", "ignora_guarda", "bonus_regiao"))
					assertFalse(atq.has(k), g.id() + " ainda usa " + k);
		}
		// Chute de Cascalho e Patada Rasteira: Agilidade
		MotorSuporte.aposDano(golpe(4, "G043"), cocorak, alvo, t);
		assertEquals(-15, alvo.mods.get(0).pct.get(Atributo.VELOCIDADE));
		// Pluma de Corte não pode ser esquivada; Lança de Obsidiana atravessa proteções
		assertTrue(Suportes.get().ataque("G058").get("sem_esquiva").getAsBoolean());
		assertTrue(Suportes.get().ataque("G047").get("ignora_protecao").getAsBoolean());
		// Fissura Absoluta exige estado negativo no alvo
		final JsonObject fissura = Suportes.get().efeito("G128");
		assertNotNull(MotorSuporte.bloqueio(fissura, cocorak, alvo, t.campo, t.meus));
		alvo.estado = "Queimadura";
		usar("G128", cocorak, alvo, t);
		assertEquals(esperado(alvo, Atributo.DEFESA_FISICA, 0.65), alvo.atrEfetivo(Atributo.DEFESA_FISICA));
		// Espinho de Pressão: 105 contra adversário com menos fôlego
		final Combatente pirococo = galeto(t, true, "pirococo");
		alvo.energia = 30;
		assertEquals(105, MotorSuporte.poder(golpe(1, "G064"), pirococo, alvo, t.campo));
	}

	// ------------------------------------------------------------------ trocas e prisão

	@Test
	void pedraDeRevezamentoPassaOsBonus() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		final Combatente reserva = galeto(t, true, "cocorrego");
		final Combatente alvo = galeto(t, false, "pirococo");
		usar("O01404", cocorak, alvo, t); // Couraça de Lodo: +40% DfF e +20% DfM
		usar("G056", cocorak, alvo, t);
		assertTrue(cocorak.mods.isEmpty());
		assertEquals(40, reserva.mods.get(0).pct.get(Atributo.DEFESA_FISICA));
	}

	@Test
	void prenderNaoEncurta() {
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		final Combatente alvo = galeto(t, false, "cocorak");
		MotorSuporte.aposDano(golpe(2, "G023"), cocorrego, alvo, t); // Vórtice Azul: preso por 3 ações
		assertEquals(3, alvo.presoAcoes);
		MotorSuporte.aposDano(golpe(1, "G142"), cocorrego, alvo, t); // Dentada de Carvão: 2 não encurta
		assertEquals(3, alvo.presoAcoes);
	}

	// ------------------------------------------------------------------ fôlego, veneno e bônus

	@Test
	void foleogoVenenoEBonus() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		final Combatente alvo = galeto(t, false, "esporoco");
		usar("G124", cocorak, alvo, t); // Quebra-Ímpeto: −35 de fôlego
		assertEquals(65, alvo.energia);
		alvo.estado = "Envenenamento";
		usar("G124", cocorak, alvo, t); // com estado negativo: −50
		assertEquals(15, alvo.energia);
		// Sussurro do Assoalho: o veneno avança 2 estágios (4 ocorrências)
		final Combatente esporoco = galeto(t, true, "esporoco");
		alvo.ocorrenciasVeneno = 1;
		MotorSuporte.aposDano(golpe(3, "gc021o003"), esporoco, alvo, t);
		assertEquals(5, alvo.ocorrenciasVeneno);
		// Néctar Corrosivo: desfaz todos os bônus do alvo (os redutores ficam)
		usar("G109", alvo, cocorak, t);
		final Modificador redutor = new Modificador("teste", "teste", 2);
		redutor.pct.put(Atributo.VELOCIDADE, -10);
		alvo.mods.add(redutor);
		MotorSuporte.aposDano(golpe(3, "G036"), esporoco, alvo, t);
		assertEquals(List.of(redutor), alvo.mods);
	}

	// ------------------------------------------------------------------ poder condicional e prioridade

	@Test
	void poderCondicional() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		final Combatente alvo = galeto(t, false, "cocorion");
		// Sepultamento do Deserto (núcleo do banco, números do balanceamento): 220 contra alvo preso pela Prisão das Areias
		final Golpe sepultamento = golpe(4, "sepultamento_do_deserto");
		assertEquals(180, MotorSuporte.poder(sepultamento, cocorak, alvo, t.campo));
		assertEquals(90, sepultamento.energia());
		alvo.presoAcoes = 2;
		assertEquals(220, MotorSuporte.poder(sepultamento, cocorak, alvo, t.campo));
		// Costura Tectônica: 105 se levou golpe desde a última ação
		final Golpe costura = golpe(4, "gc020o003");
		assertEquals(70, MotorSuporte.poder(costura, cocorak, alvo, t.campo));
		cocorak.atingidoDesdeAcao = true;
		assertEquals(105, MotorSuporte.poder(costura, cocorak, alvo, t.campo));
		cocorak.contarAcao();
		assertEquals(70, MotorSuporte.poder(costura, cocorak, alvo, t.campo));
		// Queda do Falcão: 160 contra alvo com menos da metade do Vigor
		final Combatente cocorion = galeto(t, true, "cocorion");
		final Golpe queda = golpe(5, "G061");
		assertEquals(120, MotorSuporte.poder(queda, cocorion, cocorak, t.campo));
		cocorak.hp = cocorak.hpMax / 3;
		assertEquals(160, MotorSuporte.poder(queda, cocorion, cocorak, t.campo));
		// Ave Fênix: 240 depois da Chama Reencarnada
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Golpe fenix = golpe(1, "ave_fenix");
		assertEquals(180, MotorSuporte.poder(fenix, pirococo, cocorak, t.campo));
		pirococo.renasceu = true;
		assertEquals(240, MotorSuporte.poder(fenix, pirococo, cocorak, t.campo));
		// Quebra-Cais: 130 contra alvo com mais fôlego
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		cocorrego.energia = 20;
		assertEquals(130, MotorSuporte.poder(golpe(2, "G019"), cocorrego, cocorak, t.campo));
		// Lâminas de Vento: 50% de chance própria de golpe duplo
		assertEquals(0.5, golpe(5, "laminas_de_vento").numero("chance_intrinseca", 0), 1e-9);
	}

	@Test
	void prioridadeEDadosDoBalanceamento() {
		assertTrue(Rinha.prioridade(golpe(4, "G087"))); // Choque de Ombros
		assertTrue(Rinha.prioridade(golpe(2, "G020"))); // Gota Disparada
		assertTrue(Rinha.prioridade(golpe(4, "guarda_do_tatu"))); // suporte com prioridade
		assertFalse(Rinha.prioridade(golpe(4, "garra_afiada")));
		// o Cerco das Pinças enfim tem poder e é um golpe em sequência
		final Golpe cerco = golpe(4, "O01405");
		assertTrue(cerco.causaDano());
		assertEquals(5, Suportes.get().ataque("O01405").getAsJsonArray("sequencia").size());
		// Revide das Marés fica como o banco (decisão do dono em 29/11)
		final Teste t = new Teste();
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		galeto(t, false, "cocorak");
		usar("revide_das_mares", cocorrego, t.deles.get(0), t);
		final Protecao p = cocorrego.protecaoPara(true);
		assertEquals(45, p.reducao(true, 0));
		assertEquals(1.0, p.devolve, 1e-9);
		assertEquals(1, p.hpMinimo);
	}

	@Test
	void estadoPelasRegrasDoGolpe() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "esporoco");
		// Estouro de Magma: só queima com Ensolarado (30%)
		final Golpe estouro = golpe(1, "G010");
		assertNull(MotorSuporte.estadoDoGolpe(estouro, pirococo, alvo, t.campo));
		t.campo.invocar("ensolarado");
		assertEquals(0.30, MotorSuporte.estadoDoGolpe(estouro, pirococo, alvo, t.campo).chance(), 1e-9);
		// Faísca de Terreiro: 10%, 25% no Ensolarado
		assertEquals(0.25, MotorSuporte.estadoDoGolpe(golpe(1, "G006"), pirococo, alvo, t.campo).chance(), 1e-9);
		// Espiral de Monção: 30%, ou 40% na Ventania
		final Combatente cocorrego = galeto(t, true, "cocorrego");
		final Golpe moncao = golpe(2, "gc016o005");
		assertEquals(0.30, MotorSuporte.estadoDoGolpe(moncao, cocorrego, alvo, t.campo).chance(), 1e-9);
		t.campo.invocar("ventania");
		assertEquals(0.40, MotorSuporte.estadoDoGolpe(moncao, cocorrego, alvo, t.campo).chance(), 1e-9);
	}

	@Test
	void danoExtra() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		// Arrasto Magmático: +35% contra alvo com Chamusca (o +20% do núcleo saiu, para não somar)
		alvo.estado = "Queimadura";
		assertEquals(35, MotorSuporte.danoExtra(golpe(1, "G144"), pirococo, alvo, t.campo)[0], 1e-9);
		// Floração da Fornalha: +30% contra alvo envenenado
		alvo.estado = "Envenenamento";
		assertEquals(30, MotorSuporte.danoExtra(golpe(1, "gc018o005"), pirococo, alvo, t.campo)[0], 1e-9);
		// Manto de Cinza Viva: proteção de 35% no próximo acerto, mesmo se o golpe errar
		MotorSuporte.aposAcao(golpe(1, "gc015o004"), pirococo, alvo, t);
		assertEquals(35, pirococo.protecaoPara(true).reducao(true, 0));
	}

	@Test
	void protecoesEContraAtaques() {
		final Teste t = new Teste();
		final Combatente cocorak = galeto(t, true, "cocorak");
		galeto(t, false, "pirococo");
		usar("G054", cocorak, t.deles.get(0), t); // Muralha Escavada: −50% no próximo físico
		assertEquals(50, cocorak.protecaoPara(true).reducao(true, 0));
		assertNull(cocorak.protecaoPara(false));
		cocorak.protecoes.clear();
		t.campo.invocar("tempestade_areia");
		usar("G054", cocorak, t.deles.get(0), t); // na Tempestade de Areia: −65%
		assertEquals(65, cocorak.protecaoPara(true).reducao(true, 0));
		// Retorno de Cinzas: quem acerta sai com Chamusca
		final Combatente pirococo = t.deles.get(0);
		usar("G012", pirococo, cocorak, t);
		assertEquals("Queimadura", pirococo.protecaoPara(true).estadoAtacante);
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
		c.bonusDanca = true;
		c.sairDeCampo();
		assertTrue(c.mods.isEmpty());
		assertTrue(c.protecoes.isEmpty());
		assertFalse(c.bonusDanca);
	}
}
