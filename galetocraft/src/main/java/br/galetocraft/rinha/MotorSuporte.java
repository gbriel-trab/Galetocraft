package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Suportes;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Aplica as regras dos golpes: os efeitos dos suportes ({@code suportes.json}) e o que os ataques fazem além do dano
 * ({@code ataques.json}). Os dois usam o mesmo vocabulário de efeitos ({@link #efeito}) e de condições
 * ({@link #condicao}). Não depende do Minecraft: a Rinha entrega um {@link Contexto} e recebe cada linha da narração em
 * ordem, por {@link Contexto#nota}, já na língua do jogador. Troca e armadilha mexem no lado de cada jogador e ficam com a
 * Rinha.
 * <p>
 * Os dois arquivos saem de ferramentas/revisao_combate.py, que escreve o texto do cartão a partir da mesma regra.
 */
final class MotorSuporte {
	enum Visual { BUFF, DEBUFF, CURA, PROTECAO, CAMPO, FALHA, ENERGIA, ARMADILHA, AGRADO }

	/**
	 * Uma linha da narração, em quem ela acontece e o efeito visual (campo: id do clima, do santuário ou do agrado). A linha começa com
	 * maiúscula mesmo quando o nome não começa: em inglês o indomado é "the wild Cocórak".
	 */
	record Nota(@org.jspecify.annotations.Nullable String texto, Combatente quem, Visual visual, String campo) {
		Nota {
			texto = texto == null ? null : Textos.maiuscula(texto);
		}

		Nota(String texto, Combatente quem, Visual visual) {
			this(texto, quem, visual, null);
		}
	}

	/** O que o motor precisa da Rinha. */
	interface Contexto {
		Campo campo();

		/** O time do combatente (em campo + reserva). */
		List<Combatente> time(Combatente c);

		boolean emCampo(Combatente c);

		/** A língua de quem lê a narração. */
		Lingua lingua();

		/** Texto na língua desta Rinha. */
		default String t(String chave, Object... args) {
			return Textos.em(lingua(), chave, args);
		}

		/** Nome para a narração ("Cocórak indomado"...). */
		String nome(Combatente c);

		boolean esquivou(Combatente atk, Combatente def);

		/** Número de 0 a 1 para as chances. */
		double sorteio();

		void nota(Nota n);

		/** Golpe de troca: troca o usuário por um aliado da reserva. Devolve quem entrou (null se não deu). */
		Combatente trocarPorGolpe(Combatente usuario);

		void armar(Combatente usuario, String fonte, String nome, JsonObject efeito);

		/** Quem está em campo do outro lado (null se não há). */
		default Combatente adversario(Combatente c) {
			return null;
		}

		/** Soma dano a uma armadilha do outro lado (Espinheiro Territorial): só pega quem troca por vontade própria. */
		default void acumularArmadilha(Combatente dono, String fonte, String nome, double dano, double teto) {}

		/** Limpa as armadilhas do lado do usuário. Devolve true se havia alguma. */
		boolean limparArmadilhas(Combatente usuario, JsonObject efeito);

		/** Tenta deixar o alvo com o estado negativo (máximo 1 por galeto; imunidades valem) e narra. Devolve true se pegou. */
		boolean darEstado(Combatente alvo, String estado);

		/** Dispara agora, uma vez cada, todas as armadilhas armadas contra este galeto (Ato Final). */
		void dispararArmadilhas(Combatente alvo);

		/** Mexe na torcida do lado deste galeto (+ enche, − esfria). Lado sem torcida (indomado): nada. */
		void torcida(Combatente quem, int quanto, String golpe);
	}

	private MotorSuporte() {}

	private static String texto(JsonObject e, String k, String padrao) {
		return e.has(k) ? e.get(k).getAsString() : padrao;
	}

	private static int inteiro(JsonObject e, String k) {
		return e.has(k) ? e.get(k).getAsInt() : 0;
	}

	private static double numero(JsonObject e, String k) {
		return e.has(k) ? e.get(k).getAsDouble() : 0;
	}

	private static boolean marca(JsonObject e, String k) {
		return e.has(k) && e.get(k).getAsBoolean();
	}

	// ------------------------------------------------------------------ condição para usar

	/** Por que o golpe de suporte não pode ser usado agora ("precisa do Ensolarado"), ou null se pode. */
	static String bloqueio(Lingua lingua, JsonObject sup, Combatente usuario, Combatente alvo, Campo campo, List<Combatente> time) {
		final String falta = oQueFalta(sup, usuario, alvo, campo, time);
		return falta == null ? null : Textos.em(lingua, "motor.precisa." + falta);
	}

	/** O que falta para usar o golpe (o fim da chave do texto: o campo exigido, "estado", "reserva"...), ou null. */
	private static String oQueFalta(JsonObject sup, Combatente usuario, Combatente alvo, Campo campo, List<Combatente> time) {
		if (sup == null)
			return null;
		final JsonObject ex = sup.has("exige") ? sup.getAsJsonObject("exige") : new JsonObject();
		for (String k : List.of("clima", "santuario"))
			if (ex.has(k) && !campo.ativo(ex.get(k).getAsString()))
				return ex.get(k).getAsString();
		if (ex.has("estado_alvo") && (alvo == null || alvo.estado == null))
			return "estado";
		if (ex.has("bonus_alvo") && (alvo == null || alvo.mods.stream().noneMatch(MotorSuporte::roubavel)))
			return "bonus";
		for (JsonElement el : sup.getAsJsonArray("efeitos")) {
			final JsonObject e = el.getAsJsonObject();
			switch (e.get("tipo").getAsString()) {
				case "troca" -> {
					if (time.stream().noneMatch(c -> c != usuario && c.vivo()))
						return "reserva";
				}
				case "ressuscita" -> {
					if (usuario.juramentoUsado)
						return "uma_vez";
					if (time.stream().allMatch(Combatente::vivo))
						return "caido";
					if (usuario.hp <= Math.ceil(usuario.vigorDeUm() * numero(e, "custo")))
						return "metade";
				}
				case "sacrificio" -> {
					if (usuario.hp <= Math.ceil(usuario.vigorDeUm() * numero(e, "fracao")))
						return "vigor";
					if (time.stream().noneMatch(c -> c != usuario && c.vivo() && c.hp < c.hpMax))
						return "ferido";
				}
				case "em" -> {
					if ("reserva".equals(texto(e, "quem", "")) && time.stream().noneMatch(c -> c != usuario && c.vivo()))
						return "aliado";
				}
				default -> {
				}
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ aplicar

	/** Aplica todos os efeitos do golpe de suporte, em ordem. */
	static void aplicar(JsonObject sup, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx) {
		efeitos(sup.getAsJsonArray("efeitos"), fonte, nome, usuario, alvo, ctx, new Esquiva());
	}

	/** As condições ("se") são todas vistas antes de aplicar qualquer efeito: um não muda a condição do outro. */
	private static void efeitos(JsonArray lista, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx, Esquiva esq) {
		final List<JsonObject> valem = new ArrayList<>();
		for (JsonElement el : lista) {
			final JsonObject e = el.getAsJsonObject();
			if (!e.has("se") || alvo != null && condicao(e.getAsJsonObject("se"), usuario, alvo, ctx.campo()))
				valem.add(e);
		}
		for (JsonObject e : valem)
			efeito(e, fonte, nome, usuario, alvo, ctx, esq);
	}

	/** Uma única rolagem de esquiva por golpe para os efeitos que miram o adversário (nos ataques, ela já aconteceu). */
	private static final class Esquiva {
		Boolean esquivou;

		static Esquiva jaAcertou() {
			final Esquiva e = new Esquiva();
			e.esquivou = false;
			return e;
		}
	}

	/** O efeito pega neste adversário? Não, se ele não existe, já caiu ou se esquivou. */
	private static boolean pega(Combatente usuario, Combatente alvo, Contexto ctx, Esquiva esq) {
		if (alvo == null || !alvo.vivo())
			return false;
		if (esq.esquivou == null) {
			esq.esquivou = ctx.esquivou(usuario, alvo);
			if (esq.esquivou)
				ctx.nota(new Nota(ctx.t("motor.esquivou", ctx.nome(alvo)), alvo, Visual.FALHA));
		}
		return !esq.esquivou;
	}

	private static void efeito(JsonObject e, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx, Esquiva esq) {
		switch (e.get("tipo").getAsString()) {
			case "campo" -> invocar(e.get("campo").getAsString(), usuario, ctx);
			case "mod" -> mod(e, fonte, nome, usuario, alvo, ctx, esq);
			case "cura" -> cura(e, usuario, ctx);
			case "protecao" -> {
				final Protecao p = new Protecao(fonte, nome, e);
				usuario.protecoes.removeIf(x -> x.fonte.equals(fonte));
				usuario.protecoes.add(p);
				ctx.nota(new Nota(p.anuncio(ctx.lingua(), ctx.nome(usuario)), usuario, Visual.PROTECAO));
			}
			case "troca" -> troca(e, fonte, nome, usuario, ctx);
			case "armadilha" -> ctx.armar(usuario, fonte, nome, e);
			case "limpar_armadilhas" -> ctx.limparArmadilhas(usuario, e);
			case "dispara_armadilhas" -> ctx.dispararArmadilhas(alvo);
			case "estado" -> {
				if ("usuario".equals(texto(e, "alvo", "alvo"))) {
					usuario.porContaPropria = true;
					ctx.darEstado(usuario, e.get("estado").getAsString());
					usuario.porContaPropria = false;
				} else if (pega(usuario, alvo, ctx, esq))
					ctx.darEstado(alvo, e.get("estado").getAsString());
			}
			case "cura_estado_bando" -> {
				boolean alguem = false;
				for (Combatente c : ctx.time(usuario))
					if (c.vivo())
						alguem |= livrar(c, ctx);
				if (!alguem)
					ctx.nota(new Nota(ctx.t("motor.bando_sem_estado"), usuario, Visual.FALHA));
			}
			case "escudo" -> Especiais.blindar(usuario, numero(e, "fracao"), inteiro(e, "rodadas"), nome, ctx);
			case "em" -> emAliado(e, fonte, nome, usuario, alvo, ctx, esq);
			// Brasa Compartilhada: paga com o próprio Vigor (o bloqueio garante que não cai)
			case "sacrificio" -> {
				final int perda = usuario.podePagar((int) Math.ceil(usuario.vigorDeUm() * numero(e, "fracao")));
				usuario.hp -= perda;
				ctx.nota(new Nota(ctx.t("motor.dividiu_brasa", ctx.nome(usuario), perda), usuario, Visual.DEBUFF));
			}
			case "ascensao" -> {
				if (usuario.ascensao >= Especiais.ASCENSAO_MAX) {
					ctx.nota(new Nota(ctx.t("motor.ascensao_maxima", ctx.nome(usuario)), usuario, Visual.FALHA));
					return;
				}
				usuario.ascensao++;
				ctx.nota(new Nota(ctx.t("motor.ascendeu", ctx.nome(usuario), usuario.ascensao * 50), usuario, Visual.BUFF));
			}
			// Juramento da Fênix: o aliado caído volta para a reserva, sem estados, e quem jura paga com o próprio Vigor
			case "ressuscita" -> {
				for (Combatente c : ctx.time(usuario))
					if (!c.vivo()) {
						usuario.juramentoUsado = true;
						usuario.hp -= usuario.podePagar((int) Math.ceil(usuario.vigorDeUm() * numero(e, "custo")));
						c.hp = Math.max(1, (int) Math.ceil(c.vigorDeUm() * numero(e, "fracao")));
						c.estado = null;
						c.ocorrenciasVeneno = 0;
						ctx.nota(new Nota(ctx.t("motor.voltou_a_vida", ctx.nome(usuario), ctx.nome(c)), usuario, Visual.CURA));
						break;
					}
			}
			case "dissipa_campo" -> {
				boolean tirou = false;
				for (String id : ctx.campo().dissipar()) {
					tirou = true;
					ctx.nota(new Nota(Campo.fim(ctx.lingua(), id), usuario, Visual.CAMPO, id));
				}
				if (marca(e, "limpa_armadilhas")) {
					final JsonObject quieto = new JsonObject();
					quieto.addProperty("silencioso", true);
					tirou |= ctx.limparArmadilhas(usuario, quieto);
				}
				if (!tirou)
					ctx.nota(new Nota(ctx.t("motor.nada_para_limpar"), usuario, Visual.FALHA));
				else if (e.has("energia"))
					ganhar(usuario, inteiro(e, "energia"), ctx);
			}
			case "energia" -> {
				if (!"alvo".equals(texto(e, "alvo", "usuario"))) {
					if (usuario.vivo())
						ganhar(usuario, inteiro(e, "quanto"), ctx);
				} else if (pega(usuario, alvo, ctx, esq))
					ganhar(alvo, inteiro(e, "quanto"), ctx);
			}
			case "limpa_redutores" -> {
				final boolean tirou = usuario.mods.removeIf(m -> m.reducao() && !m.bonus()) | usuario.preso > 0;
				usuario.preso = 0;
				if (!tirou && marca(e, "silencioso"))
					return;
				ctx.nota(new Nota(ctx.t(tirou ? "motor.livrou_redutores" : "motor.sem_redutores", ctx.nome(usuario)), usuario,
						tirou ? Visual.CURA : Visual.FALHA));
			}
			// Sol Parado (Alvorante): o Eclipse Total de agora, ou o próximo, vale por 2 ataques
			case "eclipse_duplo" -> Novatos.eclipseDuplo(usuario, ctx);
			case "ilusao" -> Novatos.criarIlusao(usuario, ctx);
			// Véu de Penas (Alectarion)
			case "adaptar" -> Novatos.veuDePenas(usuario, alvo, ctx);
			// Guarda de Porcelana (Kintsugema): a próxima emenda vale por duas
			case "emenda_dupla" -> usuario.emendaDupla = "kintsugema".equals(usuario.id());
			case "torcida" -> {
				if (!"alvo".equals(texto(e, "de", "usuario")))
					ctx.torcida(usuario, inteiro(e, "quanto"), nome);
				else if (pega(usuario, alvo, ctx, esq))
					ctx.torcida(alvo, inteiro(e, "quanto"), nome);
			}
			case "prender" -> {
				if ("usuario".equals(texto(e, "alvo", "alvo")))
					prender(usuario, inteiro(e, "rodadas"), ctx);
				else if (pega(usuario, alvo, ctx, esq))
					prender(alvo, inteiro(e, "rodadas"), ctx);
			}
			case "veneno_avanca" -> {
				if (alvo == null || !alvo.vivo() || !"Envenenamento".equals(alvo.estado))
					return;
				alvo.ocorrenciasVeneno += 2 * inteiro(e, "estagios");
				ctx.nota(new Nota(ctx.t("motor.veneno_piorou", ctx.nome(alvo)), alvo, Visual.DEBUFF));
			}
			case "limpa_estado" -> {
				if (usuario.vivo() && ("*".equals(texto(e, "estado", "*")) || texto(e, "estado", "*").equals(usuario.estado)) && livrar(usuario, ctx)
						&& e.has("energia"))
					ganhar(usuario, inteiro(e, "energia"), ctx);
			}
			// Chama Reparadora: o estado do usuário passa para o adversário; sem estado, cura
			case "passa_estado" -> {
				if (usuario.estado == null) {
					curar(usuario, numero(e, "senao_cura") * Especiais.fatorCura(usuario), ctx);
					return;
				}
				final String est = usuario.estado;
				livrar(usuario, ctx);
				if (pega(usuario, alvo, ctx, esq))
					ctx.darEstado(alvo, est);
			}
			case "rouba_bonus" -> {
				if (!pega(usuario, alvo, ctx, esq))
					return;
				final List<Modificador> roubados = alvo.mods.stream().filter(MotorSuporte::roubavel).toList();
				alvo.mods.removeAll(roubados);
				roubados.forEach(usuario::aplicarMod);
				for (Modificador m : roubados)
					ctx.nota(new Nota(ctx.t("motor.roubou", ctx.nome(usuario), m.nome, ctx.nome(alvo)), usuario, Visual.BUFF));
			}
			case "arranca_defesas" -> {
				if (pega(usuario, alvo, ctx, esq))
					ctx.nota(arrancarDefesas(alvo) ? new Nota(ctx.t("motor.arrancou_defesas", nome, ctx.nome(alvo)), alvo, Visual.DEBUFF)
							: new Nota(ctx.t("motor.sem_defesas", ctx.nome(alvo)), alvo, Visual.FALHA));
			}
			case "alivio" -> alivio(e, usuario, ctx);
			case "expor" -> {
				if (pega(usuario, alvo, ctx, esq))
					pressionar(alvo, regiaoDe(e.get("regiao").getAsString(), alvo, -1), inteiro(e, "pressao"), ctx);
			}
			case "romper" -> {
				if (pega(usuario, alvo, ctx, esq))
					romper(alvo, inteiro(e, "minimo"), ctx);
			}
			default -> throw new IllegalStateException("efeito desconhecido em " + fonte + ": " + e);
		}
	}

	/** Bônus que pode ser roubado ou passado no revezamento (só ajuda, não atrapalha). */
	private static boolean roubavel(Modificador m) {
		return m.bonus() && !m.reducao();
	}

	/** Proteções, escudo e bônus de defesa somem (Quebra-Forja, Cipó Descascador). Devolve true se havia algum. */
	static boolean arrancarDefesas(Combatente alvo) {
		final boolean bonus = alvo.mods.removeIf(Modificador::defende);
		final boolean havia = bonus || alvo.escudo > 0 || !alvo.protecoes.isEmpty();
		alvo.protecoes.clear();
		alvo.escudo = alvo.escudoRodadas = 0;
		return havia;
	}

	/** Tira o estado negativo e narra. Devolve true se havia algum. */
	static boolean livrar(Combatente c, Contexto ctx) {
		if (c.estado == null)
			return false;
		ctx.nota(new Nota(ctx.t("motor.livrou." + c.estado.toLowerCase(Locale.ROOT), ctx.nome(c)), c, Visual.CURA));
		c.limparEstado();
		return true;
	}

	/**
	 * Golpes "no próprio ou num aliado da reserva" (#019 e #020): a tela não pergunta em quem, então vai para quem mais
	 * precisa. {@code quem}: "reserva" ou "proprio_ou_reserva"; {@code estado}: prefere quem está com ele ("*" = qualquer
	 * um); sem ninguém assim, vai no mais ferido, ou no próprio usuário com {@code senao: proprio}.
	 */
	private static void emAliado(JsonObject e, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx, Esquiva esq) {
		final List<Combatente> podem = new ArrayList<>();
		for (Combatente c : ctx.time(usuario))
			if (c.vivo() && (c != usuario || !"reserva".equals(e.get("quem").getAsString())))
				podem.add(c);
		final String estado = texto(e, "estado", null);
		final List<Combatente> comEstado = podem.stream()
				.filter(c -> estado != null && c.estado != null && ("*".equals(estado) || estado.equals(c.estado))).toList();
		final Combatente quem;
		if (comEstado.contains(usuario) || comEstado.isEmpty() && e.has("senao"))
			quem = usuario;
		else
			quem = (comEstado.isEmpty() ? podem : comEstado).stream().min(java.util.Comparator.comparingDouble(MotorSuporte::fracaoVigor)).orElse(null);
		if (quem == null)
			return;
		for (JsonElement el : e.getAsJsonArray("efeitos")) {
			final JsonObject x = el.getAsJsonObject();
			if ("cura".equals(x.get("tipo").getAsString()))
				curar(quem, numero(x, "fracao") * Especiais.fatorCura(usuario), ctx);
			else
				efeito(x, fonte, nome, quem, alvo, ctx, esq);
		}
	}

	/** Invoca o clima ou santuário pelas rodadas do banco e narra. */
	static void invocar(String id, Combatente usuario, Contexto ctx) {
		if (ctx.campo().barrado(id)) {
			if (!ctx.campo().ativo(id))
				ctx.nota(new Nota(ctx.t("mote.chuva.nao_passa"), usuario, Visual.FALHA));
			return;
		}
		final String antes = ctx.campo().invocar(id, Agrados.rodadasDoClima(usuario, id, ctx));
		final int r = ctx.campo().rodadas(id);
		final String texto = id.equals(antes) ? Campo.renovacao(ctx.lingua(), id) : Campo.anuncio(ctx.lingua(), id);
		ctx.nota(new Nota(r >= Campo.SEM_FIM ? texto : ctx.t("motor.campo.por_rodadas", texto, r), usuario, Visual.CAMPO, id));
	}

	// ------------------------------------------------------------------ bônus e redutores

	private static void mod(JsonObject e, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx, Esquiva esq) {
		final boolean noAlvo = "alvo".equals(e.get("alvo").getAsString());
		final Combatente quem = noAlvo ? alvo : usuario;
		if (quem == null || !quem.vivo() || noAlvo && !pega(usuario, alvo, ctx, esq))
			return;
		final Modificador m = criarMod(e, e.has("parte") ? fonte + "#" + inteiro(e, "parte") : fonte, nome);
		if (m.drenoRodada > 0 && !marca(e, "sem_dono"))
			m.drenoPara = usuario;
		if (marca(e, "trava_golpe")) {
			if (quem.ultimoGolpe == null) {
				ctx.nota(new Nota(ctx.t("motor.nenhum_golpe", ctx.nome(quem)), quem, Visual.FALHA));
				return;
			}
			m.travaGolpe = quem.ultimoGolpe;
		}
		darMod(quem, m, ctx);
	}

	/** Aplica e narra ("Cocórak: causa +50% de dano (2 ataques)."). Devolve false se o alvo ignora redutores. */
	static boolean darMod(Combatente quem, Modificador m, Contexto ctx) {
		if (!quem.aplicarMod(m)) {
			ctx.nota(new Nota(ctx.t("motor.ignorou_reducao", ctx.nome(quem)), quem, Visual.PROTECAO));
			return false;
		}
		ctx.nota(new Nota(ctx.nome(quem) + ": " + String.join(", ", m.partes(ctx.lingua())) + " (" + m.duracao(ctx.lingua()) + ").", quem,
				m.reducao() && !m.bonus() ? Visual.DEBUFF : Visual.BUFF));
		return true;
	}

	static Modificador criarMod(JsonObject e, String fonte, String nome) {
		final Modificador m = new Modificador(fonte, nome);
		if (e.has("atributos"))
			for (Map.Entry<String, JsonElement> a : e.getAsJsonObject("atributos").entrySet())
				m.pct.put(Atributo.valueOf(a.getKey()), a.getValue().getAsInt());
		m.ataques = inteiro(e, "ataques");
		m.recebidos = inteiro(e, "recebidos");
		m.suportes = inteiro(e, "suportes");
		m.rodadas = inteiro(e, "rodadas");
		m.dano = inteiro(e, "dano");
		m.danoCategoria = texto(e, "dano_categoria", null);
		m.recebido = inteiro(e, "recebido");
		m.recebidoCategoria = texto(e, "recebido_categoria", null);
		m.duplica = marca(e, "duplica");
		m.recuoHp = numero(e, "recuo_hp");
		m.curaAoAcertar = numero(e, "cura_ao_acertar");
		m.espinhos = numero(e, "espinhos");
		m.curaAoApanhar = numero(e, "cura_ao_apanhar");
		m.tetoDano = numero(e, "teto_dano");
		m.esquiva = inteiro(e, "esquiva");
		m.precisao = inteiro(e, "precisao");
		if (e.has("ao_esquivar"))
			m.aoEsquivar = e.getAsJsonObject("ao_esquivar");
		m.agePrimeiro = marca(e, "age_primeiro");
		m.ageDepois = marca(e, "age_depois");
		m.custo = inteiro(e, "custo");
		m.custoSuporte = inteiro(e, "custo_suporte");
		m.folegoRodada = inteiro(e, "folego_rodada");
		m.semFolego = marca(e, "sem_folego");
		m.imuneEstado = texto(e, "imune_estado", null);
		m.bloqueiaEstado = texto(e, "bloqueia_estado", null);
		m.devolveEstado = marca(e, "devolve_estado");
		m.imuneReducao = marca(e, "imune_reducao");
		m.curaRodada = numero(e, "cura_rodada");
		m.soSob = texto(e, "so_sob", null);
		m.drenoRodada = numero(e, "dreno_rodada");
		m.semCura = marca(e, "sem_cura");
		m.soAtaca = marca(e, "so_ataca");
		// a rodada em que nasceu não gasta a contagem, menos no que já age no fim dela
		m.recemCriado = m.rodadas > 0 && !m.porRodada();
		return m;
	}

	static double fracaoVigor(Combatente c) {
		return c.hp / (double) Math.max(1, c.hpMax);
	}

	// ------------------------------------------------------------------ cura e troca

	private static void cura(JsonObject e, Combatente usuario, Contexto ctx) {
		double f = numero(e, "fracao");
		// Reacender, Fotossíntese: cura maior sob um destes campos
		if (e.has("sob"))
			for (JsonElement c : e.getAsJsonArray("sob"))
				if (ctx.campo().ativo(c.getAsString()))
					f = numero(e, "fracao_sob");
		f *= Especiais.fatorCura(usuario);
		switch (texto(e, "alvo", "usuario")) {
			case "bando" -> {
				for (Combatente c : ctx.time(usuario))
					if (c.vivo() && (c == usuario || c.hp < c.hpMax))
						curar(c, f, ctx);
			}
			case "aliado" -> {
				Combatente quem = usuario;
				for (Combatente c : ctx.time(usuario))
					if (c.vivo() && fracaoVigor(c) < fracaoVigor(quem))
						quem = c;
				curar(quem, f, ctx);
			}
			default -> curar(usuario, f, ctx);
		}
	}

	static void curar(Combatente quem, double fracao, Contexto ctx) {
		if (!quem.vivo())
			return;
		final boolean cheio = quem.hp >= quem.hpMax;
		final int c = quem.curar((int) Math.ceil(quem.vigorDeUm() * fracao - 1e-9));
		final String nome = ctx.emCampo(quem) ? ctx.nome(quem) : ctx.t("motor.nome.reserva", ctx.nome(quem));
		ctx.nota(new Nota(ctx.t(c > 0 ? "motor.recuperou_vigor" : cheio ? "motor.vigor_cheio" : "motor.sem_cura", nome, c), quem,
				c > 0 ? Visual.CURA : Visual.FALHA));
	}

	/** O golpe coberto acertou: o que a proteção faz além de reduzir o dano (Captador de Faíscas, Ímã de Retenção...). */
	static void reagir(Protecao p, Combatente protegido, Combatente atacante, Contexto ctx) {
		if (p.energia > 0 && protegido.vivo())
			ganhar(protegido, p.energia, ctx);
		if (p.modAtacante != null && atacante.vivo())
			darMod(atacante, criarMod(p.modAtacante, p.fonte, p.nome), ctx);
		if (p.modProprio != null && protegido.vivo())
			darMod(protegido, criarMod(p.modProprio, p.fonte, p.nome), ctx);
	}

	private static void troca(JsonObject e, String fonte, String nome, Combatente usuario, Contexto ctx) {
		// Pedra de Revezamento: os bônus de quem sai passam para quem entra (sair de campo apaga os de quem sai)
		final List<Modificador> bonus = marca(e, "passa_bonus") ? usuario.mods.stream().filter(MotorSuporte::roubavel).toList() : List.of();
		final Combatente entra = ctx.trocarPorGolpe(usuario);
		if (entra == null) {
			ctx.nota(new Nota(ctx.t("motor.troca_sem_reserva"), usuario, Visual.FALHA));
			return;
		}
		if (!bonus.isEmpty()) {
			bonus.forEach(entra::aplicarMod);
			ctx.nota(new Nota(ctx.t(bonus.size() == 1 ? "motor.revezamento.bonus" : "motor.revezamento.varios", ctx.nome(entra)), entra, Visual.BUFF));
		} else if (marca(e, "passa_bonus"))
			ctx.nota(new Nota(ctx.t("motor.revezamento.nenhum"), entra, Visual.FALHA));
		if (e.has("cura_entrante"))
			curar(entra, numero(e, "cura_entrante"), ctx);
		if (e.has("mod_entrante") && entra.vivo())
			darMod(entra, criarMod(e.getAsJsonObject("mod_entrante"), fonte, nome), ctx);
		if (marca(e, "ilusao_entrante") && entra.vivo())
			Novatos.criarIlusao(entra, ctx);
	}

	// ------------------------------------------------------------------ regras dos ataques (ataques.json)

	/** A condição vale agora? Todas as chaves precisam valer (E); "nao" nega outra condição. */
	static boolean condicao(JsonObject se, Combatente usuario, Combatente alvo, Campo campo) {
		if (se == null)
			return true;
		for (Map.Entry<String, JsonElement> c : se.entrySet()) {
			final JsonElement v = c.getValue();
			final boolean ok = switch (c.getKey()) {
				case "clima", "santuario" -> campo.ativo(v.getAsString());
				case "algum_clima" -> campo.clima != null;
				case "alvo_estado" -> v.getAsString().equals(alvo.estado);
				case "alvo_com_estado" -> alvo.estado != null == v.getAsBoolean();
				case "alvo_presa" -> Passivas.marcado(alvo) == v.getAsBoolean();
				case "alvo_preso" -> alvo.preso > 0;
				case "alvo_marca" -> alvo.marcas.containsKey(v.getAsString());
				case "alvo_encarecido" -> alvo.mods.stream().anyMatch(m -> m.custo > 0);
				case "alvo_reducao" -> perdeu(alvo, Atributo.valueOf(v.getAsString()));
				case "alvo_energia_menor" -> alvo.energia < v.getAsInt();
				// compara o que o jogador viu ao escolher: o fôlego de antes de pagar este golpe
				case "alvo_mais_folego" -> alvo.energia > usuario.energia + usuario.folegoGasto;
				case "alvo_menos_folego" -> alvo.energia < usuario.energia + usuario.folegoGasto;
				case "alvo_vigor_menor" -> alvo.hp < alvo.hpMax * v.getAsDouble();
				case "alvo_usou_suporte" -> alvo.ultimaCategoria != null && alvo.ultimaCategoria.startsWith("suporte");
				case "velocidade" -> {
					final int vu = usuario.atrEfetivo(Atributo.VELOCIDADE), va = alvo.atrEfetivo(Atributo.VELOCIDADE);
					yield "maior".equals(v.getAsString()) ? vu > va : vu < va;
				}
				case "velocidade_razao" -> usuario.atrEfetivo(Atributo.VELOCIDADE) >= v.getAsDouble() * alvo.atrEfetivo(Atributo.VELOCIDADE);
				case "usuario_energia_menor" -> usuario.energia < v.getAsInt();
				case "usuario_vigor_menor" -> usuario.hp < usuario.hpMax * v.getAsDouble();
				case "usuario_mais_vigor" -> fracaoVigor(usuario) > fracaoVigor(alvo);
				case "usuario_menos_vigor" -> fracaoVigor(usuario) < fracaoVigor(alvo);
				case "usuario_curado" -> usuario.curadoDesdeAcao;
				case "usuario_atingido" -> usuario.atingidoDesdeAcao;
				case "usuario_tipo_recebido" -> usuario.atingidoDesdeAcao && v.getAsString().equals(usuario.ultimoTipoRecebido);
				case "usuario_carga" -> usuario.cargaTermo == v.getAsBoolean();
				case "usuario_partitura" -> usuario.partitura.equals(v.getAsString());
				case "alvo_ja_agiu" -> alvo.jaAgiu == v.getAsBoolean();
				case "alvo_armadilha" -> (campo.arena != null && campo.arena.armadilhaContra(alvo)) == v.getAsBoolean();
				case "usuario_escapou" -> usuario.escapou == v.getAsBoolean();
				case "usuario_bastao" -> usuario.bastao >= v.getAsInt();
				case "usuario_sol" -> usuario.sol == v.getAsBoolean();
				case "usuario_eclipse" -> usuario.eclipse > 0 == v.getAsBoolean();
				case "usuario_ilusao" -> usuario.ilusao == v.getAsBoolean();
				case "usuario_adaptado" -> Novatos.adaptadoA(usuario, alvo) == v.getAsBoolean();
				case "usuario_emendas" -> usuario.emendas >= v.getAsInt();
				case "usuario_livre" -> Novatos.livre(usuario) == v.getAsBoolean();
				case "usuario_renasceu" -> usuario.renasceu;
				case "usuario_estreia" -> usuario.acoesEmCampo == 0;
				case "usuario_ultimo_elemento" -> v.getAsString().equals(usuario.ultimoElemento);
				case "torcida_minima" -> usuario.torcida >= v.getAsInt();
				case "nao" -> !condicao(v.getAsJsonObject(), usuario, alvo, campo);
				default -> throw new IllegalStateException("condição desconhecida: " + c.getKey());
			};
			if (!ok)
				return false;
		}
		return true;
	}

	/** O atributo está reduzido por um golpe (ou, na Agilidade, pelo Choque ou pela Laca Venenosa)? */
	private static boolean perdeu(Combatente c, Atributo a) {
		return c.mods.stream().anyMatch(m -> m.pct.getOrDefault(a, 0) < 0)
				|| a == Atributo.VELOCIDADE && ("Paralisia".equals(c.estado) || Novatos.naLaca(c));
	}

	/** O golpe de ataque tem esta regra e a condição dela vale agora ({@code prioridade_se}, {@code sem_esquiva_se}...)? */
	static boolean valeSe(JsonObject atq, String regra, Combatente usuario, Combatente alvo, Campo campo) {
		return atq != null && atq.has(regra) && alvo != null && condicao(atq.getAsJsonObject(regra), usuario, alvo, campo);
	}

	/** Dano extra em % do golpe, decidido no começo da ação e igual em todos os acertos. */
	static int danoExtra(Golpe g, Combatente usuario, Combatente alvo, Campo campo) {
		final JsonObject atq = Suportes.get().ataque(g.id());
		if (atq == null)
			return 0;
		int extra = 0;
		if (atq.has("dano_extra"))
			for (JsonElement el : atq.getAsJsonArray("dano_extra")) {
				final JsonObject d = el.getAsJsonObject();
				if (condicao(d.getAsJsonObject("se"), usuario, alvo, campo))
					extra += inteiro(d, "pct");
			}
		// Bicada Turbilhão: cresce a cada uso seguido
		if (atq.has("uso_seguido")) {
			final JsonObject u = atq.getAsJsonObject("uso_seguido");
			extra += Math.min(inteiro(u, "teto"), usuario.seguidos * inteiro(u, "pct"));
		}
		return extra;
	}

	/** Poder nesta execução: o do golpe, ou 50 + o fôlego gasto (Estouro de Magma). */
	static int poder(Golpe g, Combatente usuario) {
		final JsonObject atq = Suportes.get().ataque(g.id());
		return atq != null && marca(atq, "gasta_tudo") ? 50 + usuario.folegoGasto : g.poder();
	}

	/** Efeitos que valem ao fim da ação, mesmo se o golpe errar. */
	static void aposAcao(Golpe g, Combatente usuario, Combatente alvo, Contexto ctx) {
		final JsonObject atq = Suportes.get().ataque(g.id());
		if (atq != null && atq.has("apos_acao") && usuario.vivo())
			efeitos(atq.getAsJsonArray("apos_acao"), g.id(), g.nome(ctx.lingua()), usuario, alvo, ctx, Esquiva.jaAcertou());
	}

	/** Depois de pelo menos um acerto (uma vez por ação), antes da tentativa de estado do golpe. */
	static void aposDano(Golpe g, Combatente usuario, Combatente alvo, Contexto ctx) {
		final JsonObject atq = Suportes.get().ataque(g.id());
		if (atq != null && atq.has("apos_dano"))
			efeitos(atq.getAsJsonArray("apos_dano"), g.id(), g.nome(ctx.lingua()), usuario, alvo, ctx, Esquiva.jaAcertou());
	}

	// ------------------------------------------------------------------ fôlego, prisão e (desligada) Mira

	/** Muda o fôlego e narra ("recuperou 15 de fôlego" / "perdeu 30 de fôlego"). */
	static void ganhar(Combatente quem, int q, Contexto ctx) {
		final int antes = quem.energia;
		quem.ganharEnergia(q);
		final int mudou = Math.abs(quem.energia - antes);
		if (mudou > 0)
			ctx.nota(new Nota(ctx.t(q > 0 ? "motor.recuperou_folego" : "motor.perdeu_folego", ctx.nome(quem), mudou), quem,
					q > 0 ? Visual.ENERGIA : Visual.DEBUFF));
	}

	/** Preso: não troca por vontade própria nem esquiva, pelas próximas N rodadas (não encurta uma prisão maior). */
	static void prender(Combatente alvo, int rodadas, Contexto ctx) {
		if (alvo.preso >= rodadas || Agrados.naoPrende(alvo, ctx))
			return;
		if (Novatos.livre(alvo)) {
			alvo.passivaAgiu = true;
			ctx.nota(new Nota(ctx.t("motor.passiva.nada_prende", ctx.nome(alvo)), alvo, Visual.PROTECAO));
			return;
		}
		alvo.preso = rodadas;
		alvo.presoNovo = true;
		ctx.nota(new Nota(ctx.t(rodadas == 1 ? "motor.preso.rodada" : "motor.preso.rodadas", ctx.nome(alvo), rodadas), alvo, Visual.DEBUFF));
	}

	/**
	 * A região de um efeito: "mira" (a mirada no golpe), "mais_pressionada" (a de maior pressão, sem contar a
	 * rompida; empate ou nenhuma = Tronco), "todas" (−1) ou o nome de uma região (CABECA, ASAS, TRONCO, PERNAS).
	 */
	static int regiaoDe(String nome, Combatente alvo, int mira) {
		return switch (nome) {
			case "mira" -> mira;
			case "todas" -> -1;
			case "mais_pressionada" -> {
				int melhor = Regiao.TRONCO.ordinal();
				for (int i = 0; i < alvo.pressao.length; i++)
					if (i != alvo.rompida && alvo.pressao[i] > alvo.pressao[melhor])
						melhor = i;
				yield melhor;
			}
			default -> Regiao.valueOf(nome).ordinal();
		};
	}

	/**
	 * Soma pressão numa região (−1 = em todas). Não passa de 99 enquanto houver uma ruptura (ruptura única); ao chegar
	 * a 100, a região rompe (como num golpe). Narra exposição e ruptura.
	 */
	static void pressionar(Combatente alvo, int regiao, int quanto, Contexto ctx) {
		if (quanto <= 0 || !alvo.vivo())
			return;
		final List<Integer> regioes = new ArrayList<>();
		if (regiao < 0)
			for (int i = 0; i < alvo.pressao.length; i++)
				regioes.add(i);
		else
			regioes.add(regiao);
		boolean subiu = false;
		for (int i : regioes) {
			if (i == alvo.rompida)
				continue;
			final boolean expostaAntes = alvo.pressao[i] >= Regiao.EXPOSTA;
			final int teto = alvo.rompida >= 0 ? Regiao.TETO_OUTRAS_DURANTE_RUPTURA : Regiao.RUPTURA;
			final int antes = alvo.pressao[i];
			alvo.pressao[i] = Math.min(teto, alvo.pressao[i] + quanto);
			subiu |= alvo.pressao[i] > antes;
			final Regiao r = Regiao.values()[i];
			if (alvo.pressao[i] >= Regiao.RUPTURA && alvo.rompida < 0)
				romperAgora(alvo, i, ctx);
			else if (!expostaAntes && alvo.pressao[i] >= Regiao.EXPOSTA)
				ctx.nota(new Nota(r.t(ctx.lingua(), "se_expos", ctx.nome(alvo)), alvo, Visual.DEBUFF));
		}
		if (subiu && regiao < 0)
			ctx.nota(new Nota(ctx.t("regiao.pressao_no_corpo", ctx.nome(alvo), quanto), alvo, Visual.DEBUFF));
		else if (subiu)
			ctx.nota(new Nota(Regiao.values()[regiao].t(ctx.lingua(), "pressao", quanto, ctx.nome(alvo)), alvo, Visual.DEBUFF));
	}

	/** Fissura Absoluta: a região mais pressionada rompe na hora, se tiver ao menos o mínimo de pressão. */
	static void romper(Combatente alvo, int minimo, Contexto ctx) {
		if (alvo.rompida >= 0) {
			ctx.nota(new Nota(ctx.t("regiao.ja_rompida", ctx.nome(alvo)), alvo, Visual.FALHA));
			return;
		}
		final int i = regiaoDe("mais_pressionada", alvo, -1);
		if (alvo.pressao[i] < minimo) {
			ctx.nota(new Nota(ctx.t("regiao.nao_abriu", ctx.nome(alvo), minimo), alvo, Visual.FALHA));
			return;
		}
		romperAgora(alvo, i, ctx);
	}

	private static void romperAgora(Combatente alvo, int i, Contexto ctx) {
		final Regiao r = Regiao.values()[i];
		alvo.pressao[i] = Regiao.RUPTURA;
		alvo.rompida = i;
		alvo.rupturaRestante = Regiao.DURACAO_RUPTURA;
		alvo.finalizador = true;
		ctx.nota(new Nota(r.t(ctx.lingua(), "rompeu", ctx.nome(alvo), r.textoRuptura(ctx.lingua())), alvo, Visual.DEBUFF));
	}

	/** Pouso Estratégico: tira pressão de todas as regiões e encerra a ruptura. */
	private static void alivio(JsonObject e, Combatente usuario, Contexto ctx) {
		final int q = e.get("pressao").getAsInt();
		for (int i = 0; i < usuario.pressao.length; i++)
			usuario.pressao[i] = Math.max(0, usuario.pressao[i] - q);
		String texto = ctx.t("regiao.alivio", ctx.nome(usuario), q);
		if (e.has("encerra_ruptura") && e.get("encerra_ruptura").getAsBoolean() && usuario.rompida >= 0) {
			final Regiao r = Regiao.values()[usuario.rompida];
			usuario.pressao[usuario.rompida] = 0;
			usuario.rompida = -1;
			usuario.rupturaRestante = 0;
			usuario.finalizador = false;
			texto = ctx.t("regiao.alivio_e", ctx.nome(usuario), q, r.t(ctx.lingua(), "se_recuperou"));
		}
		ctx.nota(new Nota(texto, usuario, Visual.CURA));
	}

	// ------------------------------------------------------------------ gatilhos

	/** O combatente se esquivou de um golpe: o que cada esquiva dá (Corrente de Evasão). */
	static void aoEsquivar(Combatente c, Contexto ctx) {
		for (Modificador m : new ArrayList<>(c.mods))
			if (m.aoEsquivar != null && m.aoEsquivar.has("energia"))
				ganhar(c, inteiro(m.aoEsquivar, "energia"), ctx);
	}

	/** A armadilha tem o que fazer com este galeto agora? (veneno em quem já está com um estado não gasta carga; o que cobre o lado inteiro não dispara) */
	static boolean armadilhaServe(JsonObject e, Combatente quem) {
		return !e.has("cura_rodada") && !e.has("recebido") && !(e.has("estado") && quem.estado != null);
	}

	/** O galeto entrou (ou atacou) no lado de uma armadilha: ela pega o adversário, ou ajuda o aliado (Círculo de Rebentos...). */
	static void dispararArmadilha(JsonObject e, String nome, String fonte, Combatente quem, Contexto ctx) {
		final boolean aFavor = "proprio".equals(texto(e, "lado", ""));
		ctx.nota(new Nota(ctx.t(aFavor ? "motor.armadilha.ajuda" : "motor.armadilha.pegou", nome, ctx.nome(quem)), quem,
				aFavor ? Visual.BUFF : Visual.ARMADILHA));
		if (e.has("cura"))
			curar(quem, numero(e, "cura"), ctx);
		if (e.has("estado"))
			ctx.darEstado(quem, e.get("estado").getAsString());
		if (e.has("energia"))
			ganhar(quem, inteiro(e, "energia"), ctx);
		if (e.has("prende"))
			prender(quem, inteiro(e, "prende"), ctx);
		if (e.has("dano")) {
			final int dano = quem.aguenta((int) Math.ceil(quem.vigorDeUm() * numero(e, "dano") - 1e-9));
			quem.hp -= dano;
			ctx.nota(new Nota(ctx.t("motor.perdeu_vigor", ctx.nome(quem), dano), quem, Visual.ARMADILHA));
		}
		if (e.has("mod") && quem.vivo())
			darMod(quem, criarMod(e.getAsJsonObject("mod"), fonte, nome), ctx);
	}
}
