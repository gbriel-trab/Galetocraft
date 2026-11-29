package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Nomes;

/**
 * Aplica os efeitos estruturados dos golpes de suporte ({@code suportes.json}). Não depende do Minecraft: a Rinha
 * entrega um {@link Contexto} (campo, times, nomes, esquiva) e recebe cada linha da narração em ordem, por
 * {@link Contexto#nota}. Troca, armadilha, limpeza e confinamento mexem no lado de cada jogador e ficam com a Rinha.
 * <p>
 * Escolhas provisórias (o banco não define): redutores no adversário podem ser esquivados como o Jardim da Discórdia;
 * "um aliado" na cura é o mais ferido do time (por % de Vigor); proteções "num aliado" vão no galeto em campo.
 */
final class MotorSuporte {
	enum Visual { BUFF, DEBUFF, CURA, PROTECAO, CAMPO, FALHA, ENERGIA, ARMADILHA }

	/** Uma linha da narração, em quem ela acontece e o efeito visual (campo: id do clima ou santuário). */
	record Nota(String texto, Combatente quem, Visual visual, String campo) {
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

		/** Nome para a narração ("Cocórak indomado"...). */
		String nome(Combatente c);

		boolean esquivou(Combatente atk, Combatente def);

		/** Número de 0 a 1 para as chances ("25% de chance de reduzir..."). */
		double sorteio();

		void nota(Nota n);

		/** Há armadilha armada no lado deste combatente? */
		boolean armadilhaContra(Combatente c);

		/** Golpe de troca: troca o usuário por um aliado da reserva. Devolve quem entrou (null se não deu). */
		Combatente trocarPorGolpe(Combatente usuario);

		void armar(Combatente usuario, String fonte, String nome, JsonObject efeito);

		void limparArmadilhas(Combatente usuario, JsonObject efeito);

		void confinar(Combatente usuario, JsonObject efeito);
	}

	private MotorSuporte() {}

	// ------------------------------------------------------------------ condição para usar

	/** Por que o golpe não pode ser usado agora ("precisa de Ensolarado"), ou null se pode. */
	static String bloqueio(JsonObject sup, Combatente usuario, Combatente alvo, Campo campo, List<Combatente> time) {
		if (sup == null)
			return null;
		final JsonObject ex = sup.has("exige") ? sup.getAsJsonObject("exige") : new JsonObject();
		if (ex.has("clima") && !campo.ativo(ex.get("clima").getAsString()))
			return "precisa de " + Campo.nome(ex.get("clima").getAsString());
		if (ex.has("santuario") && !campo.ativo(ex.get("santuario").getAsString()))
			return "precisa do " + Campo.nome(ex.get("santuario").getAsString());
		if (ex.has("estado_alvo") && (alvo == null || alvo.estado == null))
			return "o adversário precisa estar com um estado negativo";
		if (ex.has("ultimo_golpe_alvo") && (alvo == null || !ex.get("ultimo_golpe_alvo").getAsString().equals(alvo.ultimaCategoria)))
			return "o adversário precisa ter usado um golpe físico na última ação";
		for (JsonElement el : sup.getAsJsonArray("efeitos"))
			if ("troca".equals(el.getAsJsonObject().get("tipo").getAsString())
					&& time.stream().noneMatch(c -> c != usuario && c.vivo()))
				return "não há galeto na reserva para trocar";
		return null;
	}

	// ------------------------------------------------------------------ aplicar

	/** Aplica todos os efeitos do golpe, em ordem. */
	static void aplicar(JsonObject sup, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx) {
		final Esquiva esq = new Esquiva();
		for (JsonElement el : sup.getAsJsonArray("efeitos"))
			efeito(el.getAsJsonObject(), fonte, nome, usuario, alvo, ctx, esq);
	}

	/** Uma única rolagem de esquiva por golpe para os efeitos que miram o adversário. */
	private static final class Esquiva {
		Boolean esquivou;
	}

	private static boolean alvoEsquivou(Combatente usuario, Combatente alvo, Contexto ctx, Esquiva esq) {
		if (esq.esquivou == null) {
			esq.esquivou = ctx.esquivou(usuario, alvo);
			if (esq.esquivou)
				ctx.nota(new Nota(ctx.nome(alvo) + " se esquivou!", alvo, Visual.FALHA));
		}
		return esq.esquivou;
	}

	private static void efeito(JsonObject e, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx,
			Esquiva esq) {
		switch (e.get("tipo").getAsString()) {
			case "campo" -> campo(e, fonte, nome, usuario, alvo, ctx, esq);
			case "mod" -> mod(e, fonte, nome, usuario, alvo, ctx, esq);
			case "cura" -> cura(e, usuario, ctx);
			case "protecao" -> protecao(e, fonte, nome, usuario, ctx);
			case "enfraquece" -> {
				if (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				alvo.enfraquecido = e.get("pct").getAsInt();
				alvo.enfraquecidoRodadas = e.get("rodadas").getAsInt();
				ctx.nota(new Nota("O próximo ataque de " + ctx.nome(alvo) + " vai causar " + alvo.enfraquecido + "% menos dano!",
						alvo, Visual.DEBUFF));
			}
			case "troca" -> troca(e, fonte, nome, usuario, ctx);
			case "armadilha" -> ctx.armar(usuario, fonte, nome, e);
			case "limpar_armadilhas" -> ctx.limparArmadilhas(usuario, e);
			case "confinamento" -> ctx.confinar(usuario, e);
			default -> ctx.nota(new Nota("(efeito \"" + e.get("tipo").getAsString() + "\" ainda não existe no jogo)", usuario, Visual.FALHA));
		}
	}

	private static void campo(JsonObject e, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx,
			Esquiva esq) {
		final String id = e.get("campo").getAsString();
		final String antes = invocar(id, usuario, ctx);
		if (e.has("se_substituir") && antes != null && !antes.equals(id) && antes.equals(e.get("se_substituir").getAsString()))
			for (JsonElement el : e.getAsJsonArray("entao"))
				efeito(el.getAsJsonObject(), fonte, nome, usuario, alvo, ctx, esq);
	}

	/** Invoca o clima ou santuário e narra. Devolve o campo do mesmo tipo que estava ativo antes. */
	static String invocar(String id, Combatente usuario, Contexto ctx) {
		final String antes = ctx.campo().invocar(id);
		final int r = ctx.campo().rodadas(id);
		ctx.nota(new Nota((id.equals(antes) ? Campo.nome(id) + " renovado" : Campo.anuncio(id)) + " (" + r + " rodadas)",
				usuario, Visual.CAMPO, id));
		return antes;
	}

	private static void mod(JsonObject e, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx,
			Esquiva esq) {
		JsonObject spec = e;
		if (e.has("se_estado_alvo") && alvo != null && e.get("se_estado_alvo").getAsString().equals(alvo.estado))
			spec = e.getAsJsonObject("entao");
		if (e.has("se_estado_proprio") && e.get("se_estado_proprio").getAsString().equals(usuario.estado))
			spec = e.getAsJsonObject("entao");
		final boolean noAlvo = "alvo".equals(spec.get("alvo").getAsString());
		final Combatente quem = noAlvo ? alvo : usuario;
		if (quem == null || noAlvo && alvoEsquivou(usuario, alvo, ctx, esq))
			return;
		int acoes = spec.get("acoes").getAsInt();
		if (e.has("acoes_com_armadilha") && ctx.armadilhaContra(quem))
			acoes = e.get("acoes_com_armadilha").getAsInt();
		final Modificador m = criarMod(spec, fonte, nome, acoes);
		// extras ficam na entrada de fora
		if (e.has("esquiva"))
			m.esquiva = e.get("esquiva").getAsInt();
		if (e.has("ao_esquivar"))
			m.aoEsquivar = e.getAsJsonObject("ao_esquivar");
		if (e.has("recuo_hp"))
			m.recuoHp = e.get("recuo_hp").getAsDouble();
		if (e.has("bloqueia_estado"))
			m.bloqueiaEstado = e.get("bloqueia_estado").getAsString();
		if (e.has("protege_afogamento"))
			m.protegeAfogamento = e.get("protege_afogamento").getAsInt();
		if (e.has("ignora_reducao_sob") && ctx.campo().ativo(e.get("ignora_reducao_sob").getAsString()))
			m.ignoraReducao = true;
		if (e.has("ignora_reducao_de")) {
			m.ignoraReducao = true;
			m.ignoraAtr = Atributo.valueOf(e.get("ignora_reducao_de").getAsString());
		}
		m.recemCriado = quem == usuario && !(e.has("conta_ativacao") && e.get("conta_ativacao").getAsBoolean());
		if (m.vazio() && m.ignoraReducao) {
			quem.aplicarMod(m);
			ctx.nota(new Nota(ctx.nome(quem) + " fica firme: ignora a próxima redução"
					+ (m.ignoraAtr == null ? "" : " de " + nomeAtributo(m.ignoraAtr)) + ".", quem, Visual.PROTECAO));
		} else if (quem.aplicarMod(m))
			ctx.nota(new Nota(descrever(ctx.nome(quem), m), quem, m.reducao() && !temBonus(m) ? Visual.DEBUFF : Visual.BUFF));
		else
			ctx.nota(new Nota(ctx.nome(quem) + " ignorou a redução!", quem, Visual.PROTECAO));
	}

	static Modificador criarMod(JsonObject spec, String fonte, String nome, int acoes) {
		final Modificador m = new Modificador(fonte, nome, acoes);
		if (spec.has("atributos"))
			for (Map.Entry<String, JsonElement> a : spec.getAsJsonObject("atributos").entrySet())
				m.pct.put(Atributo.valueOf(a.getKey()), a.getValue().getAsInt());
		return m;
	}

	private static boolean temBonus(Modificador m) {
		return m.pct.values().stream().anyMatch(v -> v > 0) || m.esquiva > 0;
	}

	/** "Cocórrego: Defesa Mágica +20% (2 ações)." */
	static String descrever(String quem, Modificador m) {
		final List<String> partes = new ArrayList<>();
		for (Map.Entry<Atributo, Integer> a : m.pct.entrySet())
			partes.add(nomeAtributo(a.getKey()) + " " + (a.getValue() > 0 ? "+" : "−") + Math.abs(a.getValue()) + "%");
		if (m.esquiva > 0)
			partes.add("esquiva +" + m.esquiva);
		final String duracao = m.permanente ? "até sair de campo" : m.acoes + (m.acoes == 1 ? " ação" : " ações");
		return quem + ": " + String.join(", ", partes) + " (" + duracao + ").";
	}

	static String nomeAtributo(Atributo a) {
		return switch (a) {
			case ATAQUE_FISICO -> "Ataque Físico";
			case ATAQUE_MAGICO -> "Ataque Mágico";
			case DEFESA_FISICA -> "Defesa Física";
			case DEFESA_MAGICA -> "Defesa Mágica";
			case VELOCIDADE -> Nomes.AGILIDADE;
			case HP -> Nomes.VIGOR;
		};
	}

	private static double fracaoVigor(Combatente c) {
		return c.hp / (double) Math.max(1, c.hpMax);
	}

	private static void cura(JsonObject e, Combatente usuario, Contexto ctx) {
		if (e.has("so_sob") && !ctx.campo().ativo(e.get("so_sob").getAsString()))
			return;
		Combatente quem = usuario;
		double f = e.get("fracao").getAsDouble();
		switch (e.get("alvo").getAsString()) {
			case "aliado" -> {
				for (Combatente c : ctx.time(usuario))
					if (c.vivo() && fracaoVigor(c) < fracaoVigor(quem))
						quem = c;
			}
			case "proprio_ou_reserva" -> {
				for (Combatente c : ctx.time(usuario))
					if (c != usuario && c.vivo() && c.hp < c.hpMax && fracaoVigor(c) < fracaoVigor(quem))
						quem = c;
				if (quem != usuario)
					f = e.get("fracao_reserva").getAsDouble();
			}
			default -> {
			}
		}
		if (e.has("se_envenenado") && "Envenenamento".equals(quem.estado))
			f = e.get("se_envenenado").getAsDouble();
		if (e.has("abaixo_de") && quem.hp < quem.hpMax * e.get("abaixo_de").getAsDouble())
			f += e.get("bonus_abaixo").getAsDouble();
		curar(quem, f, ctx);
		if (quem != usuario && !ctx.emCampo(quem))
			usuario.curouReservaPendente = true; // Espiral de Clorofila fica mais forte na próxima ação
		if (e.has("cura_usuario_se_outro") && quem != usuario
				&& (!e.has("cura_usuario_sob") || ctx.campo().ativo(e.get("cura_usuario_sob").getAsString())))
			curar(usuario, e.get("cura_usuario_se_outro").getAsDouble(), ctx);
		if (e.has("remove_estado") && e.get("remove_estado").getAsString().equals(quem.estado)
				&& (!e.has("remove_estado_sob") || ctx.campo().ativo(e.get("remove_estado_sob").getAsString()))) {
			final String est = quem.estado;
			quem.estado = null;
			ctx.nota(new Nota(ctx.nome(quem) + " se livrou da " + Nomes.estado(est) + "!", quem, Visual.CURA));
		}
	}

	private static void curar(Combatente quem, double fracao, Contexto ctx) {
		final int c = quem.curar((int) Math.ceil(quem.hpMax * fracao));
		final String nome = ctx.nome(quem) + (ctx.emCampo(quem) ? "" : " (reserva)");
		ctx.nota(new Nota(c > 0 ? nome + " recuperou " + c + " de " + Nomes.VIGOR + "!" : nome + " já está com o " + Nomes.VIGOR + " cheio.",
				quem, Visual.CURA));
	}

	private static void protecao(JsonObject e, String fonte, String nome, Combatente usuario, Contexto ctx) {
		final Protecao p = new Protecao(fonte, nome, e);
		usuario.protecoes.removeIf(x -> x.fonte.equals(fonte));
		usuario.protecoes.add(p);
		ctx.nota(new Nota(p.anuncio(ctx.nome(usuario)), usuario, Visual.PROTECAO));
		if (e.has("energia_se_afogado") && "Afogamento".equals(usuario.estado)) {
			final int en = e.get("energia_se_afogado").getAsInt();
			usuario.ganharEnergia(en);
			ctx.nota(new Nota(ctx.nome(usuario) + " recuperou " + en + " de fôlego!", usuario, Visual.ENERGIA));
		}
	}

	private static void troca(JsonObject e, String fonte, String nome, Combatente usuario, Contexto ctx) {
		final Combatente entra = ctx.trocarPorGolpe(usuario);
		if (entra == null) {
			ctx.nota(new Nota("Não havia ninguém na reserva para trocar.", usuario, Visual.FALHA));
			return;
		}
		if (e.has("cura_entrante"))
			curar(entra, e.get("cura_entrante").getAsDouble(), ctx);
		if (e.has("mod_entrante")) {
			final JsonObject spec = e.has("se_paralisado") && "Paralisia".equals(entra.estado) ? e.getAsJsonObject("se_paralisado")
					: e.getAsJsonObject("mod_entrante");
			final Modificador m = criarMod(spec, fonte, nome, spec.get("acoes").getAsInt());
			if (entra.aplicarMod(m))
				ctx.nota(new Nota(descrever(ctx.nome(entra), m), entra, Visual.BUFF));
		}
	}

	// ------------------------------------------------------------------ golpes de ataque (ataques.json + núcleo do banco)

	/** A condição do golpe vale agora? Todas as chaves precisam valer (E); "nao" nega outra condição. */
	static boolean condicao(JsonObject se, Combatente usuario, Combatente alvo, Campo campo) {
		if (se == null)
			return true;
		for (Map.Entry<String, JsonElement> c : se.entrySet()) {
			final JsonElement v = c.getValue();
			final boolean ok = switch (c.getKey()) {
				case "clima", "santuario" -> campo.ativo(v.getAsString());
				case "sem_clima" -> !campo.ativo(v.getAsString());
				case "alvo_estado" -> v.getAsString().equals(alvo.estado);
				case "usuario_estado" -> v.getAsString().equals(usuario.estado);
				case "alvo_bonus" -> temBonus(alvo, Atributo.valueOf(v.getAsString()));
				case "alvo_sem_bonus" -> !temBonus(alvo, Atributo.valueOf(v.getAsString()));
				case "velocidade" -> {
					final int vu = usuario.atrEfetivo(Atributo.VELOCIDADE), va = alvo.atrEfetivo(Atributo.VELOCIDADE);
					yield "maior".equals(v.getAsString()) ? vu > va : vu < va;
				}
				case "velocidade_razao" -> usuario.atrEfetivo(Atributo.VELOCIDADE) >= v.getAsDouble() * alvo.atrEfetivo(Atributo.VELOCIDADE);
				case "alvo_energia_menor" -> alvo.energia < v.getAsInt();
				case "alvo_energia_maior" -> alvo.energia > v.getAsInt();
				case "usuario_energia_menor" -> usuario.energia < v.getAsInt();
				case "alvo_protegido" -> !alvo.protecoes.isEmpty();
				case "usuario_bonus" -> temBonus(usuario, Atributo.valueOf(v.getAsString()));
				case "alvo_reducao" -> temReducao(alvo, Atributo.valueOf(v.getAsString()));
				case "usuario_curado" -> usuario.curadoDesdeAcao;
				case "usuario_curou_reserva" -> usuario.curouReserva;
				case "alvo_entrou_por_troca" -> alvo.entrouPorTroca;
				case "alvo_preso" -> alvo.presoAcoes > 0;
				case "alvo_usou_suporte" -> alvo.ultimaCategoria != null
						&& (alvo.ultimaCategoria.startsWith("suporte") || "cura".equals(alvo.ultimaCategoria));
				case "usuario_sofreu_dano_estado" -> usuario.sofreuDanoEstado;
				case "usuario_sofreu_dano_armadilha" -> usuario.sofreuDanoArmadilha;
				case "usuario_esquivou" -> usuario.esquivouDesdeAcao;
				case "usuario_entrou_por_troca" -> usuario.entrouPorTroca;
				case "nao" -> !condicao(v.getAsJsonObject(), usuario, alvo, campo);
				default -> false;
			};
			if (!ok)
				return false;
		}
		return true;
	}

	private static boolean temBonus(Combatente c, Atributo a) {
		for (Modificador m : c.mods)
			if (m.pct.getOrDefault(a, 0) > 0)
				return true;
		return false;
	}

	/** O atributo está reduzido por um redutor temporário (de suporte ou do Jardim da Discórdia)? */
	private static boolean temReducao(Combatente c, Atributo a) {
		for (Modificador m : c.mods)
			if (m.pct.getOrDefault(a, 0) < 0)
				return true;
		return !c.discordia.isEmpty() && (a == Atributo.ATAQUE_FISICO || a == Atributo.ATAQUE_MAGICO);
	}

	/** Base do segundo acerto: o poder nominal quando a regra vale só no primeiro (Arrebento de Raiz-Pedra). */
	static int poderSegundoAcerto(br.galetocraft.dados.Golpe g, Combatente usuario, Combatente alvo, Campo campo) {
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (atq != null && atq.has("poder_se"))
			for (JsonElement el : atq.getAsJsonArray("poder_se")) {
				final JsonObject p = el.getAsJsonObject();
				if (condicao(p.getAsJsonObject("se"), usuario, alvo, campo))
					return p.has("so_primeiro") && p.get("so_primeiro").getAsBoolean() ? g.poder() : p.get("poder").getAsInt();
			}
		return poder(g, usuario, alvo, campo);
	}

	/**
	 * Dano extra em % decidido no começo da ação: [0] em todos os acertos, [1] só no primeiro (Floração da Fornalha:
	 * +12% contra alvo envenenado; Arrasto Magmático, pelo núcleo do banco: +20% contra alvo queimado).
	 */
	static double[] danoExtra(br.galetocraft.dados.Golpe g, Combatente usuario, Combatente alvo, Campo campo) {
		final double[] extra = new double[2];
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (atq != null && atq.has("dano_extra"))
			for (JsonElement el : atq.getAsJsonArray("dano_extra")) {
				final JsonObject d = el.getAsJsonObject();
				if (condicao(d.has("se") ? d.getAsJsonObject("se") : null, usuario, alvo, campo))
					extra[d.has("so_primeiro") && d.get("so_primeiro").getAsBoolean() ? 1 : 0] += d.get("pct").getAsDouble();
			}
		final JsonObject n = g.efeitoNucleo();
		if (n != null && n.has("bonus_dano_se_queimado") && n.get("bonus_dano_se_queimado").isJsonPrimitive()
				&& "Queimadura".equals(alvo.estado))
			extra[0] += n.get("bonus_dano_se_queimado").getAsDouble() * 100;
		return extra;
	}

	/** O estado que o golpe tenta aplicar e a chance, com as regras do golpe (Sopro de Cinzas não queima sob Chuva). */
	record EstadoGolpe(String estado, double chance) {}

	static EstadoGolpe estadoDoGolpe(br.galetocraft.dados.Golpe g, Combatente usuario, Combatente alvo, Campo campo) {
		String estado = g.estado();
		double chance = g.chanceEstado() == null ? 0 : g.chanceEstado();
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (atq != null && atq.has("estado_regras"))
			for (JsonElement el : atq.getAsJsonArray("estado_regras")) {
				final JsonObject r = el.getAsJsonObject();
				if (condicao(r.has("se") ? r.getAsJsonObject("se") : null, usuario, alvo, campo)) {
					if (r.has("estado"))
						estado = r.get("estado").getAsString();
					chance = r.get("chance").getAsDouble();
					break;
				}
			}
		return estado == null || chance <= 0 ? null : new EstadoGolpe(estado, chance);
	}

	/** Efeitos que valem ao fim da ação, mesmo se o golpe errar (Manto de Cinza Viva cria uma proteção). */
	static void aposAcao(br.galetocraft.dados.Golpe g, Combatente usuario, Combatente alvo, Contexto ctx) {
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (atq == null || !atq.has("apos_acao") || !usuario.vivo())
			return;
		for (JsonElement el : atq.getAsJsonArray("apos_acao")) {
			final JsonObject e = el.getAsJsonObject();
			if ("protecao".equals(e.get("tipo").getAsString()))
				protecao(e, g.id(), g.nome(), usuario, ctx);
		}
	}

	/**
	 * Poder do golpe nesta execução: a regra do ataques.json que valer, ou as do núcleo do banco (Sepultamento contra
	 * alvo preso, Julgamento dos Céus com Agilidade 1,5× a do alvo).
	 */
	static int poder(br.galetocraft.dados.Golpe g, Combatente usuario, Combatente alvo, Campo campo) {
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (atq != null && atq.has("poder_se"))
			for (JsonElement el : atq.getAsJsonArray("poder_se")) {
				final JsonObject p = el.getAsJsonObject();
				if (condicao(p.getAsJsonObject("se"), usuario, alvo, campo))
					return p.get("poder").getAsInt();
			}
		final JsonObject n = g.efeitoNucleo();
		if (n != null) {
			if (n.has("poder_contra_alvo_preso") && alvo.presoAcoes > 0)
				return n.get("poder_contra_alvo_preso").getAsInt();
			// Estalo das Brânquias: poder maior se recebeu cura desde a última ação
			if (n.has("bonus_poder_se_recuperou_hp_desde_ultima_acao") && usuario.curadoDesdeAcao)
				return n.get("bonus_poder_se_recuperou_hp_desde_ultima_acao").getAsInt();
			if (n.has("condicao_para_poder_maximo")) {
				final JsonObject c = n.getAsJsonObject("condicao_para_poder_maximo");
				if ("comparacao_velocidade_efetiva".equals(c.get("tipo").getAsString()))
					return usuario.atrEfetivo(Atributo.VELOCIDADE) >= c.get("multiplicador_velocidade_adversario").getAsDouble()
							* alvo.atrEfetivo(Atributo.VELOCIDADE) ? c.get("poder_quando_atendida").getAsInt()
									: c.get("poder_quando_nao_atendida").getAsInt();
			}
		}
		return g.poder();
	}

	/** Fração dos bônus temporários positivos de defesa do alvo que o golpe ignora. */
	static double ignoraBonusDefesa(br.galetocraft.dados.Golpe g) {
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		return atq != null && atq.has("ignora_bonus_defesa") ? atq.get("ignora_bonus_defesa").getAsDouble() : 0;
	}

	/**
	 * Depois de pelo menos um acerto com dano (uma vez por ação): redutores no alvo (sem nova esquiva), fôlego e
	 * remoção de bônus, cada um com a sua condição e chance. Roda antes da tentativa de estado do golpe, para que "se o
	 * alvo já estiver Tonto" veja o estado de antes.
	 */
	static void aposDano(br.galetocraft.dados.Golpe g, Combatente usuario, Combatente alvo, Contexto ctx) {
		final JsonObject atq = br.galetocraft.dados.Suportes.get().ataque(g.id());
		if (atq == null || !atq.has("apos_dano"))
			return;
		final Esquiva semEsquiva = new Esquiva();
		semEsquiva.esquivou = false;
		// as condições são todas vistas antes de aplicar qualquer efeito (Néctar Corrosivo: remove o bônus OU reduz)
		final List<JsonObject> valem = new ArrayList<>();
		for (JsonElement el : atq.getAsJsonArray("apos_dano")) {
			final JsonObject e = el.getAsJsonObject();
			if (condicao(e.has("se") ? e.getAsJsonObject("se") : null, usuario, alvo, ctx.campo()))
				valem.add(e);
		}
		for (JsonObject e : valem) {
			if (e.has("chance") && ctx.sorteio() >= e.get("chance").getAsDouble())
				continue;
			switch (e.get("tipo").getAsString()) {
				case "mod" -> {
					if (alvo.vivo() || !"alvo".equals(e.get("alvo").getAsString()))
						mod(e, g.id(), g.nome(), usuario, alvo, ctx, semEsquiva);
				}
				case "energia" -> {
					final Combatente quem = "alvo".equals(e.get("alvo").getAsString()) ? alvo : usuario;
					final int q = e.get("quanto").getAsInt();
					if (!quem.vivo())
						continue;
					final int antes = quem.energia;
					quem.ganharEnergia(q);
					final int mudou = Math.abs(quem.energia - antes);
					if (mudou > 0)
						ctx.nota(new Nota(ctx.nome(quem) + (q > 0 ? " recuperou " : " perdeu ") + mudou + " de fôlego!", quem,
								q > 0 ? Visual.ENERGIA : Visual.DEBUFF));
				}
				case "remove_bonus" -> {
					final Atributo a = Atributo.valueOf(e.get("atributo").getAsString());
					for (int i = alvo.mods.size() - 1; i >= 0; i--)
						if (alvo.mods.get(i).pct.getOrDefault(a, 0) > 0) {
							final Modificador m = alvo.mods.remove(i);
							ctx.nota(new Nota(g.nome() + " desfez o " + m.nome + " de " + ctx.nome(alvo) + "!", alvo, Visual.DEBUFF));
							break;
						}
				}
				// Chuva de Folhas-Lança: passa um redutor que estava no usuário para o alvo, sem duplicar
				case "transfere_reducao" -> {
					final Atributo a = Atributo.valueOf(e.get("atributo").getAsString());
					for (Modificador m : new ArrayList<>(usuario.mods))
						if (m.pct.getOrDefault(a, 0) < 0 && alvo.vivo()) {
							usuario.mods.remove(m);
							final Modificador passa = new Modificador(m.fonte, m.nome, m.permanente ? 0 : m.acoes);
							passa.pct.put(a, m.pct.get(a));
							if (alvo.aplicarMod(passa))
								ctx.nota(new Nota(g.nome() + " passou a redução de " + nomeAtributo(a) + " de " + ctx.nome(usuario)
										+ " para " + ctx.nome(alvo) + "!", alvo, Visual.DEBUFF));
							break;
						}
				}
				default -> {
				}
			}
		}
	}

	// ------------------------------------------------------------------ gatilhos

	/** O combatente se esquivou de um golpe: dispara os efeitos "ao esquivar" (cada um uma vez). */
	static void aoEsquivar(Combatente c, Contexto ctx) {
		for (Modificador m : new ArrayList<>(c.mods)) {
			final JsonObject a = m.aoEsquivar;
			if (a == null)
				continue;
			m.aoEsquivar = null;
			if (a.has("remove") && a.get("remove").getAsBoolean())
				c.mods.remove(m);
			if (a.has("remove_atributos")) {
				for (JsonElement at : a.getAsJsonArray("remove_atributos"))
					m.pct.remove(Atributo.valueOf(at.getAsString()));
				if (m.vazio())
					c.mods.remove(m);
			}
			if (a.has("energia")) {
				final int en = a.get("energia").getAsInt();
				c.ganharEnergia(en);
				ctx.nota(new Nota(m.nome + ": " + ctx.nome(c) + " recuperou " + en + " de fôlego!", c, Visual.ENERGIA));
			}
			if (a.has("cura"))
				curar(c, a.get("cura").getAsDouble(), ctx);
			if (a.has("mod")) {
				final JsonObject spec = a.getAsJsonObject("mod");
				final Modificador novo = criarMod(spec, m.fonte + "#esquiva", m.nome, spec.get("acoes").getAsInt());
				if (c.aplicarMod(novo))
					ctx.nota(new Nota(descrever(ctx.nome(c), novo), c, Visual.BUFF));
			}
		}
	}

	/** Um galeto entrou por troca voluntária no lado de uma armadilha. Devolve true se a carga foi gasta. */
	static void dispararArmadilha(JsonObject e, String nome, String fonte, Combatente entrante, Contexto ctx) {
		if (e.has("dano")) {
			final int dano = Math.min(entrante.hp, (int) Math.ceil(entrante.hpMax * e.get("dano").getAsDouble()));
			entrante.hp -= dano;
			entrante.sofreuDanoArmadilha = true;
			ctx.nota(new Nota(nome + ": " + ctx.nome(entrante) + " perdeu " + dano + " de " + Nomes.VIGOR + " ao entrar!",
					entrante, Visual.ARMADILHA));
		}
		if (e.has("mod")) {
			JsonObject spec = e.getAsJsonObject("mod");
			if (e.has("se_estado") && e.get("se_estado").getAsString().equals(entrante.estado))
				spec = e.getAsJsonObject("entao");
			if (e.has("sob_clima") && ctx.campo().ativo(e.get("sob_clima").getAsString()))
				spec = e.getAsJsonObject("entao");
			final Modificador m = criarMod(spec, fonte, nome, spec.get("acoes").getAsInt());
			if (entrante.aplicarMod(m))
				ctx.nota(new Nota(nome + " pegou " + ctx.nome(entrante) + "! " + descrever(ctx.nome(entrante), m), entrante,
						Visual.ARMADILHA));
		}
	}
}
