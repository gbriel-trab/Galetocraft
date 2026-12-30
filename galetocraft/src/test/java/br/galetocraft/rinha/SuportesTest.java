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
import com.google.gson.JsonParser;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Campos;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Suportes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/** Golpes de suporte, climas, santuários e regras dos ataques (revisão de 22/12/2026), sem abrir o jogo. */
class SuportesTest {
	/** Tipos de efeito que o motor conhece (um tipo novo nos dados sem código quebraria em silêncio). */
	private static final Set<String> TIPOS = Set.of("campo", "mod", "cura", "protecao", "troca", "armadilha", "limpar_armadilhas",
			"estado", "cura_estado_bando", "escudo", "em", "sacrificio", "ascensao", "ressuscita", "dissipa_campo", "energia",
			"limpa_redutores", "torcida", "prender", "veneno_avanca", "limpa_estado", "passa_estado", "rouba_bonus", "arranca_defesas",
			"eclipse_duplo", "ilusao", "dispara_armadilhas", "emenda_dupla", "adaptar", "acorda_asa");
	/** Chaves de regra dos ataques (ataques.json) que o motor lê. */
	private static final Set<String> REGRAS = Set.of("nome", "texto", "apos_dano", "dano_extra", "vigor_perdido", "quebra", "quebra_dano",
			"acertos", "acertos_se", "sequencia", "chance_segundo", "gasta_tudo", "usa_defesa", "defesa_fraca", "prioridade", "prioridade_sob",
			"por_ultimo", "ignora_defesa_se", "ignora_protecao", "dreno", "recuo", "custa_vigor", "barato_ferido", "nao_repete",
			"sem_esquiva", "uso_seguido", "gasta", "eco", "invoca", "estado_por_acerto", "bate_e_volta",
			"usa_defesa_magica", "por_aliado", "gasta_emendas", "estado_garantido_se", "prioridade_se", "sem_esquiva_se", "segundo_se", "ignora_protecao_se", "melhor_elemento", "quedas");
	private static final Set<String> CONDICOES = Set.of("clima", "santuario", "algum_clima", "alvo_estado", "alvo_com_estado", "alvo_preso", "alvo_marca",
			"alvo_encarecido", "alvo_reducao", "alvo_energia_menor", "alvo_mais_folego", "alvo_menos_folego", "alvo_vigor_menor",
			"alvo_usou_suporte", "velocidade", "velocidade_razao", "usuario_energia_menor", "usuario_vigor_menor", "usuario_mais_vigor",
			"usuario_menos_vigor", "usuario_curado", "usuario_atingido", "usuario_renasceu", "usuario_estreia", "usuario_ultimo_elemento",
			"torcida_minima", "nao", "alvo_ja_agiu", "alvo_armadilha", "usuario_escapou", "usuario_bastao", "usuario_sol", "usuario_eclipse", "usuario_ilusao", "usuario_adaptado", "usuario_asa");

	/** Contexto de teste: dois times, sem esquiva (a não ser que o teste peça), notas guardadas. */
	static final class Teste implements MotorSuporte.Contexto {
		final Campo campo = new Campo();
		final List<Combatente> meus = new ArrayList<>(), deles = new ArrayList<>();
		final List<String> notas = new ArrayList<>();
		boolean esquiva;
		int armadilhas;
		Lingua lingua = Lingua.PT;

		@Override
		public Campo campo() {
			return campo;
		}

		@Override
		public Lingua lingua() {
			return lingua;
		}

		@Override
		public void dispararArmadilhas(Combatente alvo) {}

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
		public Combatente adversario(Combatente c) {
			return meus.contains(c) ? deles.get(0) : meus.get(0);
		}

		/** Dano somado do Espinheiro Territorial. */
		double espinhos;

		@Override
		public void acumularArmadilha(Combatente dono, String fonte, String nome, double dano, double teto) {
			espinhos = Math.min(teto, espinhos + dano);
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
		assertNull(MotorSuporte.bloqueio(t.lingua, sup, usuario, alvo, t.campo, t.time(usuario)), golpe);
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
		final Set<String> noMotor = Set.of("concentracao");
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
			for (String k : List.of("apos_dano", "dano_extra"))
				if (atq.has(k))
					for (JsonElement r : atq.getAsJsonArray(k)) {
						final JsonObject o = r.getAsJsonObject();
						if (o.has("se"))
							conferirCondicoes(o.getAsJsonObject("se"), g.id());
						if (o.has("tipo"))
							assertTrue(TIPOS.contains(o.get("tipo").getAsString()), g.id() + ": " + o.get("tipo"));
					}
			for (String k : List.of("acertos_se", "gasta", "ignora_defesa_se"))
				if (atq.has(k) && atq.getAsJsonObject(k).has("se"))
					conferirCondicoes(atq.getAsJsonObject(k).getAsJsonObject("se"), g.id());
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
		assertEquals(0.25, sol.dano().get(Elemento.FOGO), 1e-9);
		assertEquals(-0.25, sol.dano().get(Elemento.AGUA), 1e-9);
		assertEquals(0.10, Campos.get().def("ventania").defesa().get(Elemento.AR).get(Atributo.DEFESA_MAGICA), 1e-9);
		assertFalse(Campos.get().def("santuario_raizes").clima());
		// regra única: todo clima e todo santuário dura 5 rodadas, e o bônus é de 25% (10% no elemento amigo)
		for (String id : List.of("ensolarado", "chuva", "ventania", "tempestade_areia", "santuario_raizes", "santuario_raios", "nevasca", "santuario_sombras")) {
			assertEquals(5, Campos.get().def(id).rodadas(), id);
			Campos.get().def(id).dano().values().forEach(v -> assertTrue(Set.of(0.10, 0.25).contains(Math.abs(v)), id + ": " + v));
		}
		// os golpes que invocam campo apontam para campos que existem
		for (br.galetocraft.dados.Aprendizado.Item g : todosDosGaletosDoJogo()) {
			final JsonObject atq = Suportes.get().ataque(g.id());
			if (atq != null && atq.has("invoca"))
				assertNotNull(Campos.get().def(atq.getAsJsonObject("invoca").get("campo").getAsString()), g.id());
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
		assertEquals(0.05, c.curaFimDaRodada(DadosGaletocraft.get().especie("esporoco")), 1e-9);
		// 5 rodadas contando a da invocação
		for (int i = 0; i < 4; i++)
			assertTrue(c.contarRodada().isEmpty());
		assertEquals(List.of("ensolarado", "santuario_raizes"), c.contarRodada());
		assertTrue(c.ativos().isEmpty());
	}

	@Test
	void suporteDeClimaDuraCincoRodadasECustaVinte() {
		final Cena c = new Cena("pirococo", "cocorak");
		c.uso("G011"); // Chamado do Meio-Dia
		assertEquals(5, c.rinha.campo.rodadas("ensolarado"));
		assertEquals(80, c.eu().energia);
		// o clima que vem junto de um ataque dura o mesmo
		c.uso("prisao_abissal");
		assertEquals("chuva", c.rinha.campo.clima);
		assertEquals(5, c.rinha.campo.rodadas("chuva"));
		// Terreiro Purificado desfaz clima e santuário e devolve o que custou
		c.rinha.campo.invocar("santuario_raizes");
		c.eu().energia = 40;
		c.uso("G100");
		assertTrue(c.rinha.campo.ativos().isEmpty());
		assertEquals(40, c.eu().energia);
		c.uso("G100"); // nada para limpar: não devolve
		assertEquals(20, c.eu().energia);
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

	/** Cone de Vácuo gasta o clima; a Ventania sem fim do Quetzalcocó também pode ser gasta. */
	@Test
	void coneDeVacuoGastaOClima() {
		final Cena c = new Cena("cocorion", "taturico");
		final int semClima = c.uso("G065");
		c.descansar();
		c.rinha.campo.invocar("chuva"); // não mexe em golpe de Ar
		assertEquals(semClima * 1.5, c.uso("G065"), 1);
		assertNull(c.rinha.campo.clima);
		final Cena v = new Cena("cocorion", "quetzalcoco"); // ele entra com a Ventania sem fim
		assertEquals("ventania", v.rinha.campo.clima);
		v.uso("G065");
		assertNull(v.rinha.campo.clima);
	}

	// ------------------------------------------------------------------ duração dos bônus e redutores

	@Test
	void bonusContaOsProximosAtaques() {
		final Cena c = new Cena("taturico", "cocorrego");
		final int normal = c.uso("garra_afiada");
		c.descansar();
		c.uso("G101"); // Instinto de Briga: os 3 próximos ataques +50%; os 3 próximos golpes recebidos +25%
		assertEquals(50, c.eu().danoCausado(true));
		assertEquals(50, c.eu().danoCausado(false));
		assertEquals(25, c.eu().danoRecebido(true, false));
		c.uso("concentracao"); // não é ataque: não gasta
		for (int i = 0; i < 3; i++) {
			c.descansar();
			assertEquals(normal * 1.5, c.uso("garra_afiada"), 1.01, "ataque " + (i + 1));
		}
		c.descansar();
		assertEquals(normal, c.uso("garra_afiada"));
		assertEquals(25, c.eu().danoRecebido(true, false)); // os golpes recebidos têm a conta deles
		for (int i = 0; i < 3; i++)
			c.usa("G085");
		assertTrue(c.eu().mods.isEmpty());
		// reusar o mesmo golpe renova, não acumula; golpes diferentes somam (com teto de +100%)
		c.descansar();
		c.uso("G101");
		c.uso("G101");
		assertEquals(50, c.eu().danoCausado(true));
		c.descansar();
		c.uso("G116"); // Fúria da Bigorna: +100% no próximo físico
		assertEquals(100, c.eu().danoCausado(true));
		assertEquals(50, c.eu().danoCausado(false));
	}

	@Test
	void redutorContaOsAtaquesDoAdversario() {
		final Cena c = new Cena("cocorion", "taturico");
		final int normal = c.usa("garra_afiada");
		c.uso("G123"); // Rugido de Sufoco: os 3 próximos ataques dele causam 25% menos
		for (int i = 0; i < 3; i++)
			assertEquals(normal * 0.75, c.usa("garra_afiada"), 1);
		assertEquals(normal, c.usa("garra_afiada"));
	}

	@Test
	void golpeEsquivadoNaoGastaAProtecao() {
		final Cena c = new Cena("esporoco", "cocorak");
		c.uso("G042"); // Casca Compartilhada: 3 golpes
		c.dado.valor = Cena.SEMPRE; // esquiva
		c.usa("garra_afiada");
		c.dado.valor = Cena.NUNCA;
		assertEquals(3, c.eu().mods.get(0).recebidos);
		c.usa("garra_afiada");
		assertEquals(2, c.eu().mods.get(0).recebidos);
	}

	@Test
	void danoRecebidoPorCategoria() {
		final Cena c = new Cena("cocorrego", "pirococo");
		c.uso("G104"); // Véu de Maré: −25% de dano mágico, até sair de campo
		assertEquals(-25, c.eu().danoRecebido(false, false));
		assertEquals(0, c.eu().danoRecebido(true, false));
		assertEquals(0, c.eu().danoRecebido(false, true)); // a Lança de Obsidiana ignora
		c.uso("G042"); // Casca Compartilhada: −25% em tudo (soma, com piso de −50%)
		c.descansar();
		c.uso("G102"); // Couraça do Subsolo: −25% físico
		c.uso("gc020a011"); // Chassi de Argila: −25% mágico
		assertEquals(-50, c.eu().danoRecebido(false, false));
		assertEquals(-50, c.eu().danoRecebido(true, false));
	}

	@Test
	void cargaValeNoProximoGolpeDaCategoriaESome() {
		final Cena c = new Cena("taturico", "cocorrego");
		final int normal = c.uso("garra_afiada");
		c.uso("G116"); // Fúria da Bigorna: próximo físico +100%; até lá, recebe +25%
		assertEquals(25, c.eu().danoRecebido(true, false));
		c.uso("G048"); // golpe mágico não gasta
		assertEquals(100, c.eu().danoCausado(true));
		c.descansar();
		assertEquals(normal * 2, c.uso("garra_afiada"), 1.01);
		assertTrue(c.eu().mods.isEmpty()); // o custo some junto
	}

	@Test
	void seivaDeFerroIgnoraRedutores() {
		final Cena c = new Cena("esporoco", "cocorion");
		c.uso("G109"); // −25% de dano e imune a redutores
		c.usa("G121"); // Resina nas Articulações: −50% de Agilidade
		assertTrue(c.eu().mods.stream().allMatch(m -> m.fonte.startsWith("G109")), "só a própria Seiva");
		assertEquals(c.eu().atr(Atributo.VELOCIDADE), c.eu().atrEfetivo(Atributo.VELOCIDADE));
	}

	@Test
	void passoFirmeLimpaRedutoresEPrisao() {
		final Cena c = new Cena("cocorion", "cocorak");
		c.usa("G126"); // Areia nos Encaixes
		c.usa("gc021o004"); // Pátio Sem Saída
		assertEquals(-25, c.eu().mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertEquals(25, c.eu().danoRecebido(true, false));
		assertTrue(c.eu().preso > 0);
		c.uso("G099"); // Passo Firme
		assertEquals(0, c.eu().preso);
		assertEquals(1, c.eu().mods.size());
		assertEquals(25, c.eu().mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertEquals(0, c.eu().danoRecebido(true, false));
	}

	@Test
	void rodadasContamDepoisDaRodadaDoGolpe() {
		final Cena c = new Cena("cocorion", "taturico");
		c.uso("gc024o004"); // Salto da Nuvem Dourada: +25% de esquiva por 2 rodadas
		assertEquals(25 + 25, c.eu().esquivaExtra()); // mais a do Dançarino dos Ventos
		for (int i = 0; i < 2; i++) {
			c.fimDaRodada();
			assertEquals(50, c.eu().esquivaExtra());
		}
		c.fimDaRodada();
		assertEquals(25, c.eu().esquivaExtra());
	}

	// ------------------------------------------------------------------ estados

	@Test
	void estadoGarantidoEImunidade() {
		final Cena c = new Cena("pirococo+cocorrego", "cocorak");
		c.uso("G013"); // Cinzas da Discórdia: Chamusca garantida
		assertEquals("Queimadura", c.ele().estado);
		// a esquiva do alvo cancela
		c.ele().estado = null;
		c.dado.valor = Cena.SEMPRE;
		c.uso("G013");
		assertNull(c.ele().estado);
		c.dado.valor = Cena.NUNCA;
		// Redoma de Orvalho: imune a estados
		c.usa("gc016o004");
		c.uso("G013");
		assertNull(c.ele().estado);
		// Cuidado de Plumagem tira o estado do bando inteiro, até na reserva
		c.descansar();
		c.eu().estado = "Paralisia";
		c.meus.get(1).estado = "Envenenamento";
		c.uso("G097");
		assertNull(c.eu().estado);
		assertNull(c.meus.get(1).estado);
	}

	@Test
	void chamuscaTiraUmQuartoDoDano() {
		final Cena c = new Cena("taturico", "cocorrego");
		final int normal = c.uso("garra_afiada");
		c.eu().estado = "Queimadura";
		for (int i = 0; i < 4; i++)
			assertEquals(normal * 0.75, c.uso("garra_afiada"), 1); // enquanto durar, não só no 1º ataque
		final int antes = c.eu().hp;
		c.fimDaRodada();
		assertEquals(antes - Cena.pct(c.eu(), 10), c.eu().hp);
	}

	@Test
	void choqueTiraUmQuartoDaAgilidade() {
		final Teste t = new Teste();
		final Combatente cocorion = galeto(t, true, "cocorion");
		final int antes = cocorion.atrEfetivo(Atributo.VELOCIDADE);
		cocorion.estado = "Paralisia";
		assertEquals(Math.round(antes * 0.75), cocorion.atrEfetivo(Atributo.VELOCIDADE), 1);
		assertEquals(0.25, Regras.PARALISIA_CHANCE, 1e-9);
		assertEquals(0.25, Regras.TONTURA_CHANCE, 1e-9);
	}

	@Test
	void afogamentoInverteOFolego() {
		final Cena c = new Cena("cocorrego", "taturico");
		c.eu().energia = 50;
		c.ele().energia = 50;
		c.ele().estado = "Afogamento";
		c.fimDaRodada();
		assertEquals(70, c.eu().energia);
		assertEquals(30, c.ele().energia);
	}

	/** Quem gasta o estado do alvo bate bem mais forte, mas o estado passa. */
	@Test
	void golpesQueGastamOEstado() {
		final Cena c = new Cena("cocorvolt", "taturico");
		final int normal = c.uso("G144"); // Arrasto Magmático
		c.descansar();
		c.ele().estado = "Queimadura";
		assertEquals(normal * 2, c.uso("G144"), 1.01);
		assertNull(c.ele().estado);
	}

	@Test
	void concentracaoRecuperaQuarentaELivraMetadeDasVezes() {
		final Cena c = new Cena("cocorrego", "taturico");
		c.eu().energia = 0;
		c.eu().estado = "Tontura";
		c.uso("concentracao");
		assertEquals(40, c.eu().energia);
		assertEquals("Tontura", c.eu().estado);
		c.dado.valor = 0.4;
		c.uso("concentracao");
		assertNull(c.eu().estado);
	}

	// ------------------------------------------------------------------ curas e efeitos por rodada

	@Test
	void curas() {
		final Cena c = new Cena("cocorrego+esporoco", "cocorak");
		final Combatente reserva = c.meus.get(1);
		reserva.hp = 1;
		c.uso("G028"); // Banho Reparador: 50% no mais ferido, até na reserva
		assertEquals(1 + Cena.pct(reserva, 50), reserva.hp);
		assertEquals(c.eu().hpMax, c.eu().hp);
		// Reacender: 25%, ou 50% no Ensolarado
		final Cena p = new Cena("pirococo", "cocorak");
		p.eu().hp = 1;
		p.uso("G014");
		assertEquals(1 + Cena.pct(p.eu(), 25), p.eu().hp);
		p.rinha.campo.invocar("ensolarado");
		p.eu().hp = 1;
		p.uso("G014");
		assertEquals(1 + Cena.pct(p.eu(), 50), p.eu().hp);
	}

	@Test
	void efeitosDeRodadaContamRodadas() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.eu().hp = 1;
		final int antes = c.eu().hp, dele = c.ele().hp;
		c.uso("elo_regenerativo"); // 10% por rodada, 4 rodadas
		c.eu().ganharEnergia(100);
		c.uso("G138"); // Raízes na Espora: 10% por rodada, 3 rodadas, e o usuário recupera o mesmo
		final int dreno = Cena.pct(c.ele(), 10);
		for (int i = 0; i < 5; i++)
			c.fimDaRodada();
		assertEquals(dele - 3 * dreno, c.ele().hp);
		assertEquals(antes + 4 * Cena.pct(c.eu(), 10) + 3 * dreno, c.eu().hp);
		assertTrue(c.eu().mods.isEmpty() && c.ele().mods.isEmpty());
	}

	@Test
	void seloAntissuturaCortaACura() {
		final Cena c = new Cena("frankoco", "cocorrego");
		c.ele().hp = c.ele().hpMax / 2;
		c.uso("gc020a024");
		final int antes = c.ele().hp;
		c.usa("G014");
		assertEquals(antes, c.ele().hp);
		for (int i = 0; i < 4; i++)
			c.fimDaRodada();
		c.usa("G014");
		assertTrue(c.ele().hp > antes);
	}

	// ------------------------------------------------------------------ Torcida

	@Test
	void golpesDaTorcida() {
		final Teste t = new Teste();
		final Combatente pirococo = galeto(t, true, "pirococo");
		final Combatente alvo = galeto(t, false, "cocorak");
		usar("G095", pirococo, alvo, t); // Pouso Estratégico
		assertEquals(List.of("Pirococó +25"), t.torcidas);
		usar("G131", pirococo, alvo, t); // Cinza nos Olhos: rouba 25
		assertEquals(List.of("Cocórak -25", "Pirococó +25"), t.torcidas.subList(1, 3));
		assertEquals(-25, alvo.danoCausado(true));
		MotorSuporte.aposDano(Cena.golpe("G092"), pirococo, alvo, t); // Eco do Cocoricó
		assertEquals("Pirococó +10", t.torcidas.get(3));
		// Grito Harmônico: +50% de dano com a torcida em 50 ou mais
		pirococo.torcida = 40;
		assertEquals(0, MotorSuporte.danoExtra(Cena.golpe("G093"), pirococo, alvo, t.campo));
		pirococo.torcida = 50;
		assertEquals(50, MotorSuporte.danoExtra(Cena.golpe("G093"), pirococo, alvo, t.campo));
	}

	@Test
	void golpesQueSairamDaMira() {
		// nenhum golpe do jogo usa pressão, precisão de região nem Guarda
		for (br.galetocraft.dados.Aprendizado.Item g : todosDosGaletosDoJogo()) {
			final JsonObject atq = Suportes.get().ataque(g.id());
			if (atq != null)
				for (String k : List.of("pressao_extra", "precisao_total", "ignora_guarda", "bonus_regiao"))
					assertFalse(atq.has(k), g.id() + " ainda usa " + k);
		}
		// Pluma de Corte não pode ser esquivada
		final Cena c = new Cena("cocorion", "taturico");
		c.dado.valor = Cena.SEMPRE;
		assertTrue(c.uso("G058") > 0);
		assertEquals(0, c.uso("G059"));
		// Fissura Absoluta exige estado negativo no alvo
		c.dado.valor = Cena.NUNCA;
		c.descansar();
		c.ele().estado = null;
		assertNotNull(c.rinha.motivo(Cena.golpe("G128"), c.eu()));
		c.ele().estado = "Queimadura";
		assertNull(c.rinha.motivo(Cena.golpe("G128"), c.eu()));
		c.uso("G128");
		assertEquals(50, c.ele().danoRecebido(true, false));
	}

	// ------------------------------------------------------------------ trocas, prisão e armadilhas

	@Test
	void pedraDeRevezamentoPassaOsBonus() {
		final Cena c = new Cena("cocorak+cocorrego", "pirococo");
		final Combatente sai = c.eu();
		c.uso("G042"); // Casca Compartilhada: −25% nos 3 próximos
		c.uso("G056");
		assertTrue(sai.mods.isEmpty());
		assertEquals("cocorrego", c.eu().id());
		assertEquals(-25, c.eu().danoRecebido(true, false));
	}

	@Test
	void preso() {
		final Cena c = new Cena("cocorrego", "cocorion+taturico");
		c.uso("G137"); // Lama de Passagem: Preso por 3 rodadas
		assertEquals(3, c.ele().preso);
		c.uso("G142"); // Dentada de Carvão: 2 não encurta
		assertEquals(3, c.ele().preso);
		// preso não esquiva nem troca, mas o resto do kit funciona
		c.dado.valor = Cena.SEMPRE;
		c.descansar();
		assertTrue(c.uso("garra_afiada") > 0);
		assertNotNull(c.rinha.motivo(Cena.golpe("G094"), c.ele()));
		assertNull(c.rinha.motivo(Cena.golpe("garra_afiada"), c.ele()));
		c.dado.valor = Cena.NUNCA;
		c.fimDaRodada(); // a rodada da prisão não conta
		assertEquals(3, c.ele().preso);
		for (int i = 0; i < 3; i++)
			c.fimDaRodada();
		assertEquals(0, c.ele().preso);
		assertNull(c.rinha.motivo(Cena.golpe("G094"), c.ele()));
	}

	/** A armadilha pega quem ataca, então serve até contra o indomado sozinho; duas cargas e acaba. */
	@Test
	void armadilhaPegaQuemAtaca() {
		final Cena c = new Cena("cocorak", "cocorrego");
		c.uso("G055"); // Ninho de Pedregulhos: 10% do Vigor, 3 cargas
		c.usa("concentracao"); // não atacou
		assertEquals(c.ele().hpMax, c.ele().hp);
		for (int i = 1; i <= 4; i++) {
			c.usa("G085");
			assertEquals(c.ele().hpMax - Math.min(i, 3) * Cena.pct(c.ele(), 10), c.ele().hp, "ataque " + i);
		}
		assertTrue(c.narrou("se desfez"));
		// veneno em quem já tem estado não gasta a carga (são duas: gastas à toa, as duas teriam ido embora)
		c.descansar();
		c.uso("G040");
		c.ele().estado = "Tontura";
		c.usa("G085");
		c.usa("G085");
		c.ele().estado = null;
		c.usa("G085");
		assertEquals("Envenenamento", c.ele().estado);
	}

	/** O último do Mestre cai na armadilha ao entrar: a Rinha acaba ali, com vitória. */
	@Test
	void oUltimoQueCaiNaEntradaDaAVitoria() {
		final Cena c = new Cena("cocorak", "cocorrego+taturico");
		c.uso("G055");
		c.deles.forEach(x -> x.hp = 1);
		c.rinha.acao(new RedeRinha.Acao("golpe", ataque(c.eu()), 0, 0, -1));
		assertEquals(Boolean.TRUE, c.rinha.venceu);
	}

	/** Escolher quem já caiu, ou uma vaga que não existe, não tira a vez de ninguém: a pergunta continua de pé. */
	@Test
	void trocaObrigatoriaComEscolhaErradaPerguntaDeNovo() {
		final Cena c = new Cena("cocorrego+taturico", "cocorak");
		c.eu().hp = 1;
		c.rinha.escolhaAdv = r -> Cena.golpe("garra_afiada");
		c.rinha.acao(new RedeRinha.Acao("golpe", ataque(c.eu()), 0, 0, -1));
		assertTrue(c.rinha.trocaObrigatoria());
		for (int errado : new int[] { 0, 4, -1 }) {
			c.rinha.acao(new RedeRinha.Acao("troca", errado, 0, 0, -1));
			assertTrue(c.rinha.trocaObrigatoria(), "escolha " + errado);
		}
		c.rinha.acao(new RedeRinha.Acao("troca", 1, 0, 0, -1));
		assertFalse(c.rinha.trocaObrigatoria());
		assertEquals("taturico", c.eu().id());
	}

	private static int ataque(Combatente c) {
		return c.golpes.indexOf(c.golpes.stream().filter(g -> Rinha.ofensivo(g) && c.podeUsar(g)).findFirst().orElseThrow());
	}

	@Test
	void giroDeEsporasVarreAsArmadilhas() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.usa("G055");
		final int antes = c.eu().hp;
		c.uso("G088"); // varre depois de bater, antes de a armadilha pegar
		assertEquals(antes, c.eu().hp);
		c.uso("G085");
		assertEquals(antes, c.eu().hp);
	}

	@Test
	void cocoricoESilencioTravamOAdversario() {
		final Cena c = new Cena("cocorrego", "cocorak");
		c.usa("G085");
		c.uso("G136"); // Silêncio do Selo: não repete o último golpe
		assertNotNull(c.rinha.motivo(Cena.golpe("G085"), c.ele()));
		assertNull(c.rinha.motivo(Cena.golpe("garra_afiada"), c.ele()));
		c.uso("G098"); // Cocoricó Desafiador: só ataca ou se concentra
		assertNotNull(c.rinha.motivo(Cena.golpe("G014"), c.ele()));
		assertNull(c.rinha.motivo(Cena.golpe("concentracao"), c.ele()));
		// Erupção de Geodo não sai duas vezes seguidas
		c.descansar();
		c.uso("G052");
		assertNotNull(c.rinha.motivo(Cena.golpe("G052"), c.eu()));
		c.uso("G085");
		assertNull(c.rinha.motivo(Cena.golpe("G052"), c.eu()));
	}

	@Test
	void releLuminosoBateEVolta() {
		final Cena c = new Cena("vagalo+taturico+cocorak", "cocorrego");
		c.meus.get(1).hp = 10;
		assertTrue(c.uso("rele_luminoso") > 0);
		assertEquals("cocorak", c.eu().id()); // sem escolha, entra o mais inteiro
		assertEquals(50, c.eu().danoCausado(true)); // e leva as 2 luzes do Vagaló
		// preso não volta
		final Cena p = new Cena("vagalo+taturico", "cocorrego");
		p.eu().preso = 2;
		p.uso("rele_luminoso");
		assertEquals("vagalo", p.eu().id());
	}

	// ------------------------------------------------------------------ fôlego, veneno e bônus do adversário

	@Test
	void folegoVenenoEBonus() {
		final Cena c = new Cena("cocorak", "esporoco");
		c.uso("G124"); // Quebra-Ímpeto: −30 de fôlego
		assertEquals(70, c.ele().energia);
		c.ele().estado = "Envenenamento";
		c.uso("G132"); // Apagão de Circuitos: −50, só com estado negativo
		assertEquals(20, c.ele().energia);
		// Sussurro do Assoalho piora o veneno
		c.descansar();
		c.ele().ocorrenciasVeneno = 1;
		c.uso("gc021o003");
		assertEquals(3, c.ele().ocorrenciasVeneno);
		// Dissipação Absoluta: rouba os bônus (os redutores do alvo ficam com ele)
		c.descansar();
		assertNotNull(c.rinha.motivo(Cena.golpe("G141"), c.eu()));
		c.usa("G105"); // Passo de Vendaval
		c.uso("G121"); // Resina
		c.uso("G141");
		assertEquals(50, c.eu().mods.get(0).pct.get(Atributo.VELOCIDADE));
		assertEquals(List.of("G121"), c.ele().mods.stream().map(m -> m.fonte).toList());
	}

	@Test
	void descontosDeFolego() {
		final Cena c = new Cena("renacoco+frankoco", "cocorak");
		c.uso("gc019a010"); // Toque da Brasa: próximo suporte −20
		final Golpe reacender = Cena.golpe("G014"), garra = Cena.golpe("G004");
		assertEquals(20, c.eu().custo(reacender));
		assertEquals(50, c.eu().custo(garra)); // ataque não tem desconto
		c.uso("G014");
		assertEquals(40, c.eu().custo(reacender));
		// Neblina de Contrafoco: 3 ataques a +10
		c.usa("G130");
		assertEquals(60, c.eu().custo(garra));
		assertEquals(10, c.eu().custo(Cena.golpe("garra_afiada")));
		assertEquals(0, c.eu().custo(Cena.golpe("concentracao")));
		// Estouro de Magma gasta tudo e bate de acordo
		final Cena p = new Cena("taturico", "cocorrego");
		p.eu().energia = 50;
		final int com50 = p.uso("G010");
		p.descansar();
		final int com100 = p.uso("G010");
		assertEquals(0, p.eu().energia);
		assertEquals(com50 * 1.5, com100, 2); // poder 100 contra 150
	}

	// ------------------------------------------------------------------ condições de dano

	/** Cada golpe com condição: sem ela, o dano normal; com ela, o bônus do cartão. */
	@Test
	void danoCondicional() {
		record Caso(String id, int pct, java.util.function.Consumer<Cena> prepara) {}
		for (Caso k : List.of(
				new Caso("G001", 50, c -> c.ele().estado = "Queimadura"), new Caso("G015", 50, c -> c.ele().estado = "Afogamento"),
				new Caso("G029", 50, c -> c.ele().estado = "Envenenamento"), new Caso("G043", 50, c -> c.ele().estado = "Tontura"),
				new Caso("G071", 50, c -> c.ele().estado = "Paralisia"), new Caso("gc018o005", 50, c -> c.ele().estado = "Envenenamento"),
				new Caso("gc024o005", 50, c -> c.eu().bastao = 2), new Caso("sepultamento_do_deserto", 50, c -> c.ele().preso = 2),
				new Caso("gc020o003", 50, c -> c.eu().atingidoDesdeAcao = true), new Caso("G061", 50, c -> c.ele().hp = c.ele().hpMax / 3),
				new Caso("gc019a007", 50, c -> c.eu().hp = c.eu().hpMax / 3), new Caso("ave_fenix", 50, c -> c.eu().renasceu = true),
				new Caso("G019", 50, c -> c.eu().energia = 90), new Caso("G064", 50, c -> c.ele().energia = 90), new Caso("N008", 50, c -> c.ele().energia = 40),
				new Caso("N016", 100, c -> c.usa("G039")), new Caso("estalo_das_branquias", 50, c -> {
					c.eu().hp /= 2;
					c.uso("G014");
				}), new Caso("G079", 50, c -> c.uso("G121")), new Caso("G045", 50, c -> c.ele().hp--),
				new Caso("G009", 50, c -> c.eu().hp--), new Caso("G003", 50, c -> c.eu().hp = c.eu().hpMax / 2))) {
			// alvo com bastante Vigor, para o dano nunca bater no fundo
			final Cena sem = new Cena("taturico", "cocorrego"), com = new Cena("taturico", "cocorrego");
			sem.eu().acoesEmCampo = com.eu().acoesEmCampo = 1;
			final int base = danoSobre(sem, k.id());
			k.prepara().accept(com);
			final int bonus = danoSobre(com, k.id());
			assertEquals(base * (1 + k.pct() / 100.0), bonus, 2.1, k.id() + ": " + base + " -> " + bonus);
		}
	}

	/** As condições que não se armam mexendo no galeto: quem é mais ágil, a primeira ação, o golpe de antes, o fôlego, o clima e o santuário. */
	@Test
	void danoCondicionalDeCampoEDeOrdem() {
		final Cena c = new Cena("taturico", "cocorion"); // o Cocórion é bem mais ágil
		final Combatente lento = c.eu(), agil = c.ele();
		final Campo nada = new Campo();
		for (String id : List.of("G050", "G086")) {
			assertEquals(50, extra(id, lento, agil, nada), id);
			assertEquals(0, extra(id, agil, lento, nada), id);
		}
		assertEquals(25, extra("julgamento_dos_ceus", agil, lento, nada));
		assertEquals(0, extra("julgamento_dos_ceus", lento, agil, nada));
		assertEquals(50, extra("G087", lento, agil, nada)); // primeira ação em campo
		assertEquals(0, extra("G078", lento, agil, nada));
		c.uso("G076"); // golpe Elétrico
		assertEquals(0, extra("G087", lento, agil, nada));
		assertEquals(50, extra("G078", lento, agil, nada));
		assertEquals(0, extra("gc020a004", lento, agil, nada));
		c.uso("gc020o004"); // encarece o próximo ataque dele
		assertEquals(50, extra("gc020a004", lento, agil, nada));
		lento.energia = 50;
		assertEquals(0, extra("N017", lento, agil, nada));
		lento.energia = 49;
		assertEquals(50, extra("N017", lento, agil, nada));
		for (String[] k : new String[][] { { "G024", "chuva", "25" }, { "G075", "chuva", "50" }, { "G062", "ventania", "50" },
				{ "G048", "tempestade_areia", "50" }, { "G037", "santuario_raizes", "50" }, { "G080", "santuario_raios", "50" } }) {
			final Campo campo = new Campo();
			assertEquals(0, extra(k[0], lento, agil, campo), k[0]);
			campo.invocar(k[1]);
			assertEquals(Integer.parseInt(k[2]), extra(k[0], lento, agil, campo), k[0]);
		}
		final Campo clima = new Campo();
		assertEquals(0, extra("gc016o005", lento, agil, clima));
		clima.invocar("chuva");
		assertEquals(50, extra("gc016o005", lento, agil, clima)); // com qualquer clima
		assertEquals(0, extra("gc017o005", lento, agil, nada));
		agil.estado = "Paralisia"; // perdeu Agilidade
		assertEquals(50, extra("gc017o005", lento, agil, nada));
	}

	private static int extra(String id, Combatente quem, Combatente alvo, Campo campo) {
		return MotorSuporte.danoExtra(Cena.golpe(id), quem, alvo, campo);
	}

	private static int danoSobre(Cena c, String id) {
		c.uso(id);
		final int d = c.narracao.stream().filter(n -> n.contains(" perdeu ") && n.contains(" de Vigor") && !n.contains("espetou")
				&& n.contains(c.ele().nome())).reduce((a, b) -> b).map(n -> Integer.parseInt(n.replaceAll("(?s).*? perdeu (\\d+) de Vigor.*", "$1"))).orElse(0);
		assertTrue(d > 0, id + ": " + c.narracao);
		return d;
	}

	@Test
	void golpesDeCorpoEDefesas() {
		// Casco de Bromélia usa a Defesa Física de quem bate
		final Cena t = new Cena("taturico", "cocorrego");
		final int casco = t.uso("N012");
		assertEquals(Regras.danoElemental(Regras.danoBasico(80, t.eu().atrEfetivo(Atributo.DEFESA_FISICA), t.ele().atrEfetivo(Atributo.DEFESA_FISICA)), 2)
				* 0.9, casco, 1); // Planta em Água; Maré de Refluxo −10%
		// Palma Celeste, que é mágica, acerta a defesa mais fraca: no Esporocó, a Física
		final Cena p = new Cena("wukoco", "esporoco");
		assertTrue(p.ele().atrEfetivo(Atributo.DEFESA_FISICA) < p.ele().atrEfetivo(Atributo.DEFESA_MAGICA));
		final int menor = Math.min(p.ele().atrEfetivo(Atributo.DEFESA_FISICA), p.ele().atrEfetivo(Atributo.DEFESA_MAGICA));
		assertEquals(Regras.danoBasico(100, p.eu().atrEfetivo(Atributo.ATAQUE_MAGICO), menor), p.uso("palma_celeste"), 1);
		// Lança de Obsidiana atravessa proteção, escudo e redução
		final Cena l = new Cena("cocorak", "axococo");
		final int limpo = l.uso("G047");
		for (String defesa : List.of("G054", "G042", "guarda_do_tatu", "gc020a012")) {
			l.descansar(); // juntas passam de 100 de fôlego
			l.usa(defesa);
		}
		assertTrue(l.ele().escudo > 0 && !l.ele().protecoes.isEmpty(), "as defesas estão de pé");
		l.descansar();
		assertEquals(limpo, l.uso("G047"));
		// Quebra-Forja desfaz tudo antes de bater e ainda causa +50%
		final Cena q = new Cena("taturico", "axococo");
		final int normal = q.uso("G005");
		q.descansar();
		q.usa("G042");
		q.usa("gc020a012");
		assertEquals(normal * 1.5, q.uso("G005"), 1.01);
		assertEquals(0, q.ele().escudo);
		assertTrue(q.ele().mods.isEmpty());
	}

	@Test
	void pisadaDeLastroPluaPenaDeEcoERecuo() {
		final Cena c = new Cena("taturico", "cocorrego");
		final int golpe = c.uso("N019"); // Pena de Eco: metade do dano no fim da próxima rodada
		final int antes = c.ele().hp;
		c.fimDaRodada();
		assertEquals(antes, c.ele().hp);
		c.fimDaRodada();
		assertEquals(antes - (int) Math.ceil(golpe * 0.5), c.ele().hp);
		// Investida de Terreiro: 25% do dano causado volta; Asa Desparafusadora: 10% do Vigor
		c.descansar();
		final int dano = c.uso("G090");
		assertEquals(c.eu().hpMax - (int) Math.ceil(dano * 0.25), c.eu().hp);
		c.descansar();
		c.uso("gc020a005");
		assertEquals(c.eu().hpMax - Cena.pct(c.eu(), 10), c.eu().hp);
	}

	@Test
	void variosAcertos() {
		final Cena c = new Cena("taturico", "cocorrego");
		c.dado.valor = 0.6;
		c.uso("O01405"); // Cerco das Pinças: a 1ª sempre; as outras, 50% cada
		assertTrue(c.narrou("parou no 1º acerto"));
		c.dado.valor = 0.4;
		c.descansar();
		c.uso("O01405");
		assertTrue(c.narrou("5º acerto"));
		// Lâminas de Vento: 50% de chance de um 2º golpe com metade do poder
		final Cena l = new Cena("taturico", "cocorrego");
		final int um = l.uso("laminas_de_vento");
		l.descansar();
		l.dado.valor = 0.4;
		assertEquals(um * 1.5, l.uso("laminas_de_vento"), 1.01);
		// Descarga Sináptica: mais um acerto com metade do dano, nos 2 próximos ataques
		final Cena d = new Cena("taturico", "cocorrego");
		final int simples = d.uso("garra_afiada");
		d.uso("G110");
		for (int i = 0; i < 2; i++) {
			d.descansar();
			assertEquals(simples * 1.5, d.uso("garra_afiada"), 1.01);
		}
		d.descansar();
		assertEquals(simples, d.uso("garra_afiada"));
	}

	@Test
	void prioridade() {
		final Cena c = new Cena("taturico", "cocorion");
		for (String id : List.of("G085", "G020", "gc018o004", "gc024o004", "guarda_do_tatu", "G069"))
			assertEquals(1, c.rinha.prioridade(Cena.golpe(id), c.eu()), id);
		assertEquals(0, c.rinha.prioridade(Cena.golpe("garra_afiada"), c.eu()));
		assertEquals(-1, c.rinha.prioridade(Cena.golpe("N013"), c.eu())); // Pisada de Lastro
		assertEquals(0, c.rinha.prioridade(Cena.golpe("gc016o003"), c.eu()));
		c.rinha.campo.invocar("ventania");
		assertEquals(1, c.rinha.prioridade(Cena.golpe("gc016o003"), c.eu())); // Corte de Corrente
		c.uso("G077"); // Pulso Condutor: o próximo ataque age primeiro
		assertEquals(1, c.rinha.prioridade(Cena.golpe("garra_afiada"), c.eu()));
		assertEquals(0, c.rinha.prioridade(Cena.golpe("G042"), c.eu())); // só ataque
		c.uso("garra_afiada");
		assertEquals(0, c.rinha.prioridade(Cena.golpe("garra_afiada"), c.eu()));
		c.descansar();
		c.uso("G046"); // Pisão Sísmico: na próxima rodada ele age por último
		c.fimDaRodada();
		assertTrue(c.rinha.prioridade(Cena.golpe("G085"), c.ele()) < 0);
		c.fimDaRodada();
		assertEquals(1, c.rinha.prioridade(Cena.golpe("G085"), c.ele()));
	}

	@Test
	void chanceDeEstadoDoCartao() {
		final Golpe cocombustao = Cena.golpe("cococombustao");
		assertEquals("Queimadura", cocombustao.estado());
		assertEquals(0.50, cocombustao.chanceEstado(), 1e-9);
		final Cena c = new Cena("pirococo", "taturico");
		c.dado.valor = 0.51;
		c.uso("cococombustao");
		assertNull(c.ele().estado);
		c.dado.valor = 0.49;
		c.uso("cococombustao");
		assertEquals("Queimadura", c.ele().estado);
		// Penas de Brasa tentam uma vez por acerto; garantido é garantido
		assertEquals(0.25, Cena.golpe("penas_de_brasa").chanceEstado(), 1e-9);
		// três acertos a 25% dão Chamusca em cerca de metade das vezes (já contando a esquiva); uma tentativa só, em um quarto
		final RandomSource sorte = RandomSource.create(5);
		int queimou = 0;
		for (int i = 0; i < 400; i++) {
			final Rinha r = new Rinha(List.of(Cena.galeto("pirococo")), List.of(Cena.galeto("taturico")), sorte, 0, false);
			r.executar(r.meu(), r.adv, Cena.golpe("penas_de_brasa"), false, true, 0);
			if ("Queimadura".equals(r.adv.estado))
				queimou++;
		}
		assertTrue(queimou > 160 && queimou < 260, "queimou " + queimou + " de 400");
		final Cena e = new Cena("esporoco", "taturico");
		e.uso("esporos_venenosos");
		assertEquals("Envenenamento", e.ele().estado);
	}

	// ------------------------------------------------------------------ proteções

	@Test
	void protecoesEContraAtaques() {
		final Cena c = new Cena("cocorrego", "taturico");
		final int normal = c.usa("garra_afiada");
		c.uso("G054"); // Muralha Escavada: −50% no próximo físico
		assertEquals(-50, c.eu().danoRecebido(true, false));
		assertEquals(0, c.eu().danoRecebido(false, false));
		c.usa("G048"); // golpe mágico não gasta
		assertEquals(normal * 0.5, c.usa("garra_afiada"), 1);
		assertEquals(normal, c.usa("garra_afiada"));
		// Revide das Marés: metade do dano, não derruba e o que levou volta inteiro
		c.descansar();
		c.eu().hp = 3;
		c.uso("revide_das_mares");
		c.usa("garra_afiada");
		assertEquals(1, c.eu().hp);
		assertEquals(c.ele().hpMax - 2, c.ele().hp);
		// Retorno de Cinzas: quem acerta sai com Chamusca
		c.descansar();
		c.uso("G012");
		c.usa("garra_afiada");
		assertEquals("Queimadura", c.ele().estado);
		// Asas da Vigília: só gasta no golpe que derrubaria
		c.descansar();
		c.uso("gc019a013");
		c.usa("garra_afiada");
		assertEquals(1, c.eu().protecoes.size());
		c.eu().hp = 2;
		c.usa("garra_afiada");
		assertEquals(1, c.eu().hp);
		assertTrue(c.eu().protecoes.isEmpty());
		// Fivelas de Reserva: os dois próximos golpes não tiram mais que 25%
		final Cena f = new Cena("taturico", "cocorak");
		final int solto = f.usa("G090"), teto = Cena.pct(f.eu(), 25);
		assertTrue(solto > teto, "sem as Fivelas tira mais que 25%: " + solto);
		f.uso("gc020a019");
		for (int i = 0; i < 2; i++) {
			f.descansar();
			assertEquals(teto, f.usa("G090"));
		}
		f.descansar();
		assertEquals(solto, f.usa("G090"));
	}

	@Test
	void sairDeCampoLimpaTudo() {
		final Cena c = new Cena("cocorak+taturico", "pirococo");
		final Combatente sai = c.eu();
		c.uso("G104"); // Véu de Maré: até sair de campo
		c.uso("gc020a013"); // Ombreira de Cascalho
		sai.bonusDanca = true;
		c.uso("concentracao");
		assertEquals(1, sai.mods.size());
		assertEquals(1, sai.protecoes.size());
		sai.energia = 40;
		c.uso("G094"); // Troca Ensaiada
		assertEquals("taturico", c.eu().id());
		assertTrue(sai.mods.isEmpty());
		assertTrue(sai.protecoes.isEmpty());
		assertFalse(sai.bonusDanca);
	}

	// ------------------------------------------------------------------ fim da rodada

	/** Um nocaute no fim da rodada não pula o resto dela, e quem entra não sofre o que não viu. */
	@Test
	void nocauteNoFimDaRodadaNaoPulaOResto() {
		final Cena c = new Cena("cocorrego", "taturico+cocorak");
		c.rinha.campo.invocar("chuva", 5);
		c.eu().energia = 50;
		c.eu().hp /= 2;
		c.ele().hp = 1;
		c.ele().estado = "Queimadura";
		c.deles.get(1).estado = "Envenenamento";
		c.uso("elo_regenerativo");
		final int antes = c.eu().hp;
		c.fimDaRodada();
		assertEquals("cocorak", c.ele().id());
		assertEquals(c.ele().hpMax, c.ele().hp); // acabou de entrar: o veneno espera
		assertTrue(c.eu().hp > antes); // o Elo curou assim mesmo
		assertEquals(4, c.rinha.campo.rodadas("chuva"));
		assertEquals(30, c.eu().energia); // 50 − 40 do Elo + 20 da rodada
		c.fimDaRodada();
		assertTrue(c.ele().hp < c.ele().hpMax);
	}

	/** Um golpe que cure, drene ou dê fôlego sem dizer por quantas rodadas vale até quem o recebeu sair de campo. */
	@Test
	void efeitoPorRodadaSemPrazoValeEnquantoEleEstiverEmCampo() {
		final Cena c = new Cena("cocorrego", "taturico");
		final Combatente eu = c.eu();
		for (String efeito : List.of("{cura_rodada:0.1}", "{folego_rodada:10}"))
			eu.mods.add(MotorSuporte.criarMod(JsonParser.parseString(efeito).getAsJsonObject(), "TESTE", "Reza Comprida"));
		c.ele().mods.add(MotorSuporte.criarMod(JsonParser.parseString("{dreno_rodada:0.05}").getAsJsonObject(), "TESTE", "Reza Comprida"));
		eu.hp = eu.hpMax / 4;
		eu.energia = 0;
		for (int i = 1; i <= 4; i++) {
			c.fimDaRodada();
			assertEquals(eu.hpMax / 4 + i * Cena.pct(eu, 10), eu.hp, "cura, rodada " + i);
			assertEquals(c.ele().hpMax - i * Cena.pct(c.ele(), 5), c.ele().hp, "dreno, rodada " + i);
			assertTrue(eu.energia >= 10 * i, "fôlego, rodada " + i);
		}
		assertEquals(2, eu.mods.size());
		assertFalse(c.narrou("acabou"));
	}
}
