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

		/** Igual, mas quem entra não dispara as armadilhas do lado dele (Vórtice de Passagem). */
		default Combatente trocarPorGolpe(Combatente usuario, boolean semArmadilhas) {
			return trocarPorGolpe(usuario);
		}

		void armar(Combatente usuario, String fonte, String nome, JsonObject efeito);

		/** Quem está em campo do outro lado (null se não há). */
		default Combatente adversario(Combatente c) {
			return null;
		}

		/** Soma dano a uma armadilha do outro lado (Espinheiro Territorial): só pega quem troca por vontade própria. */
		default void acumularArmadilha(Combatente dono, String fonte, String nome, double dano) {}

		/** Limpa as armadilhas do lado do usuário. Devolve true se havia alguma. */
		boolean limparArmadilhas(Combatente usuario, JsonObject efeito);

		void confinar(Combatente usuario, JsonObject efeito);

		/**
		 * Tenta deixar o alvo com o estado negativo (máximo 1 por galeto; imunidades valem) e narra. Devolve true se
		 * pegou.
		 */
		boolean darEstado(Combatente alvo, String estado);

		/** Mexe na torcida do lado deste galeto (+ enche, − esfria). Lado sem torcida (indomado): nada. */
		void torcida(Combatente quem, int quanto, String golpe);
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
			else if ("ressuscita".equals(el.getAsJsonObject().get("tipo").getAsString())) {
				if (usuario.juramentoUsado)
					return "só vale uma vez por Rinha";
				if (time.stream().allMatch(Combatente::vivo))
					return "nenhum aliado caiu";
				if (usuario.hp <= Math.ceil(usuario.hpMax * el.getAsJsonObject().get("custo").getAsDouble()))
					return "precisa de mais da metade do " + Nomes.VIGOR;
			} else if ("sacrificio".equals(el.getAsJsonObject().get("tipo").getAsString())) {
				if (usuario.hp <= Math.ceil(usuario.hpMax * el.getAsJsonObject().get("fracao").getAsDouble()))
					return "não tem " + Nomes.VIGOR + " para dividir";
				if (time.stream().noneMatch(c -> c != usuario && c.vivo() && c.hp < c.hpMax))
					return "ninguém na reserva está ferido";
			} else if ("em".equals(el.getAsJsonObject().get("tipo").getAsString())
					&& "reserva".equals(el.getAsJsonObject().get("quem").getAsString())
					&& time.stream().noneMatch(c -> c != usuario && c.vivo()))
				return "não há aliado na reserva";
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
			case "estado" -> {
				if (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				if (e.has("chance") && ctx.sorteio() >= e.get("chance").getAsDouble()) {
					ctx.nota(new Nota("Não pegou em " + ctx.nome(alvo) + ".", alvo, Visual.FALHA));
					return;
				}
				ctx.darEstado(alvo, e.get("estado").getAsString());
			}
			case "cura_estado_bando" -> {
				for (Combatente c : ctx.time(usuario))
					if (c.vivo()) {
						if (c.estado != null) {
							final String est = c.estado;
							c.estado = null;
							ctx.nota(new Nota(ctx.nome(c) + " se livrou da " + Nomes.estado(est) + "!", c, Visual.CURA));
						}
						if (e.has("fracao"))
							curar(c, e.get("fracao").getAsDouble() * Especiais.fatorCura(usuario, c), ctx);
					}
			}
			case "escudo" -> Especiais.blindar(usuario, e.get("fracao").getAsDouble(),
					e.get("rodadas").getAsInt() > 0 ? e.get("rodadas").getAsInt() + 1 : 0, nome, ctx); // 0 = até quebrar
			case "em" -> emAliado(e, fonte, nome, usuario, alvo, ctx, esq);
			// Brasa Compartilhada: paga com o próprio Vigor (o bloqueio garante que não cai)
			case "sacrificio" -> {
				final int perda = Math.min(usuario.hp - 1, (int) Math.ceil(usuario.hpMax * e.get("fracao").getAsDouble()));
				usuario.hp -= perda;
				ctx.nota(new Nota(ctx.nome(usuario) + " dividiu a própria brasa: −" + perda + " de " + Nomes.VIGOR + ".", usuario, Visual.DEBUFF));
			}
			// Selo Antissutura: marca que dura rodadas em quem está em campo
			case "marca" -> {
				if (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				alvo.marcas.put(nome, e.get("rodadas").getAsInt() + 1);
				ctx.nota(new Nota(ctx.nome(alvo) + " ficou com o " + nome + "!", alvo, Visual.DEBUFF));
			}
			case "ascensao" -> {
				usuario.ascensao++;
				ctx.nota(new Nota(ctx.nome(usuario) + " ascendeu: +" + usuario.ascensao * 50 + "% de Ataque Mágico e de " + Nomes.AGILIDADE + "!",
						usuario, Visual.BUFF));
			}
			// Juramento da Fênix: o aliado caído volta para a reserva, sem estados, e quem jura perde metade do Vigor
			case "ressuscita" -> {
				for (Combatente c : ctx.time(usuario))
					if (!c.vivo()) {
						usuario.juramentoUsado = true;
						usuario.hp -= Math.min(usuario.hp - 1, (int) Math.ceil(usuario.hpMax * e.get("custo").getAsDouble()));
						c.hp = Math.max(1, (int) Math.ceil(c.hpMax * e.get("fracao").getAsDouble()));
						c.estado = null;
						c.ocorrenciasVeneno = 0;
						ctx.nota(new Nota(ctx.nome(usuario) + " deu metade da chama: " + ctx.nome(c) + " voltou à vida!", usuario, Visual.CURA));
						break;
					}
			}
			case "alivio" -> alivio(e, usuario, ctx);
			case "expor" -> {
				if (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				pressionar(alvo, regiaoDe(e.get("regiao").getAsString(), alvo, -1), e.get("pressao").getAsInt(), ctx);
			}
			case "romper" -> {
				if (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				romper(alvo, e.get("minimo").getAsInt(), ctx);
			}
			case "dissipa_campo" -> {
				boolean tirou = false;
				for (String id : ctx.campo().dissipar()) {
					tirou = true;
					ctx.nota(new Nota(Campo.fim(id), usuario, Visual.CAMPO, id));
				}
				if (e.has("limpa_armadilhas") && e.get("limpa_armadilhas").getAsBoolean()) {
					final JsonObject quieto = new JsonObject();
					quieto.addProperty("silencioso", true);
					tirou |= ctx.limparArmadilhas(usuario, quieto);
				}
				if (!tirou)
					ctx.nota(new Nota("Não havia clima, santuário nem armadilha para limpar.", usuario, Visual.FALHA));
				else if (e.has("energia"))
					ganhar(usuario, e.get("energia").getAsInt(), ctx);
			}
			case "energia" -> {
				final boolean noAlvo = "alvo".equals(e.get("alvo").getAsString());
				final Combatente quem = noAlvo ? alvo : usuario;
				if (quem == null || noAlvo && alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				int q = e.get("quanto").getAsInt();
				if (e.has("com_estado") && quem.estado != null)
					q = e.get("com_estado").getAsInt();
				ganhar(quem, q, ctx);
			}
			case "limpa_redutores" -> {
				final int antes = usuario.mods.size() + usuario.discordia.size() + (usuario.enfraquecido > 0 ? 1 : 0);
				usuario.mods.removeIf(m -> m.reducao() && !m.bonus());
				usuario.discordia.clear();
				usuario.enfraquecido = 0;
				usuario.enfraquecidoRodadas = 0;
				final boolean tirou = antes > usuario.mods.size();
				ctx.nota(new Nota(tirou ? ctx.nome(usuario) + " se livrou dos redutores!" : ctx.nome(usuario) + " não tinha redutores.",
						usuario, tirou ? Visual.CURA : Visual.FALHA));
			}
			case "torcida" -> {
				final boolean noAlvo = e.has("de") && "alvo".equals(e.get("de").getAsString());
				if (noAlvo && (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq)))
					return;
				ctx.torcida(noAlvo ? alvo : usuario, e.get("quanto").getAsInt(), nome);
			}
			case "prender" -> {
				if (alvo == null || !alvo.vivo() || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				prender(alvo, e.get("acoes").getAsInt(), ctx);
			}
			case "veneno_avanca" -> {
				if (alvo == null || !alvo.vivo() || !"Envenenamento".equals(alvo.estado))
					return;
				alvo.ocorrenciasVeneno += 2 * e.get("estagios").getAsInt();
				ctx.nota(new Nota("O veneno de " + ctx.nome(alvo) + " ficou mais forte!", alvo, Visual.DEBUFF));
			}
			case "remove_bonus" -> {
				if (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				final Atributo a = Atributo.valueOf(e.get("atributo").getAsString());
				for (int i = alvo.mods.size() - 1; i >= 0; i--)
					if (alvo.mods.get(i).pct.getOrDefault(a, 0) > 0) {
						final Modificador m = alvo.mods.remove(i);
						ctx.nota(new Nota(nome + " desfez o " + m.nome + " de " + ctx.nome(alvo) + "!", alvo, Visual.DEBUFF));
						break;
					}
			}
			case "limpa_estado" -> {
				final String est = usuario.estado;
				if (est != null && ("*".equals(e.get("estado").getAsString()) || est.equals(e.get("estado").getAsString()))) {
					usuario.estado = null;
					ctx.nota(new Nota(ctx.nome(usuario) + " se livrou da " + Nomes.estado(est) + "!", usuario, Visual.CURA));
				}
			}
			case "remove_bonus_todos" -> {
				if (alvo == null || alvoEsquivou(usuario, alvo, ctx, esq))
					return;
				final int antes = alvo.mods.size();
				alvo.mods.removeIf(m -> m.bonus() && !m.reducao());
				ctx.nota(alvo.mods.size() < antes ? new Nota("Os bônus de " + ctx.nome(alvo) + " se desfizeram!", alvo, Visual.DEBUFF)
						: new Nota(ctx.nome(alvo) + " não tinha bônus para desfazer.", alvo, Visual.FALHA));
			}

			default -> ctx.nota(new Nota("(efeito \"" + e.get("tipo").getAsString() + "\" ainda não existe no jogo)", usuario, Visual.FALHA));
		}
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
		final String estado = e.has("estado") ? e.get("estado").getAsString() : null;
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
			if ("cura".equals(x.get("tipo").getAsString())) {
				curar(quem, x.get("fracao").getAsDouble() * Especiais.fatorCura(usuario, quem), ctx);
				if (!ctx.emCampo(quem))
					usuario.curouReservaPendente = true;
			} else if (!("energia".equals(x.get("tipo").getAsString()) && !ctx.emCampo(quem))) // quem entra já entra com o fôlego cheio
				efeito(x, fonte, nome, quem, alvo, ctx, esq);
		}
		if (quem != usuario) { // a reserva só começa a contar quando agir
			quem.mods.forEach(m -> m.recemCriado = false);
			quem.protecoes.forEach(p -> p.recemCriado = false);
		}
	}

	private static void campo(JsonObject e, String fonte, String nome, Combatente usuario, Combatente alvo, Contexto ctx,
			Esquiva esq) {
		final String id = e.get("campo").getAsString();
		final String antes = invocar(id, e.has("rodadas") ? e.get("rodadas").getAsInt() : 0, usuario, ctx);
		if (e.has("se_substituir") && antes != null && !antes.equals(id) && antes.equals(e.get("se_substituir").getAsString()))
			for (JsonElement el : e.getAsJsonArray("entao"))
				efeito(el.getAsJsonObject(), fonte, nome, usuario, alvo, ctx, esq);
	}

	/** Invoca o clima ou santuário e narra. Devolve o campo do mesmo tipo que estava ativo antes. */
	static String invocar(String id, Combatente usuario, Contexto ctx) {
		return invocar(id, 0, usuario, ctx);
	}

	/** Invoca por estas rodadas (0 = as do banco). */
	static String invocar(String id, int rodadas, Combatente usuario, Contexto ctx) {
		final String antes = ctx.campo().invocar(id, rodadas);
		final int r = ctx.campo().rodadas(id);
		ctx.nota(new Nota((id.equals(antes) ? Campo.nome(id) + " renovado" : Campo.anuncio(id)) + (r >= Campo.SEM_FIM ? "" : " (" + r + " rodadas)"),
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
		if (e.has("se_campo") && ctx.campo().ativo(e.get("se_campo").getAsString()))
			spec = e.getAsJsonObject("entao");
		final boolean noAlvo = "alvo".equals(spec.get("alvo").getAsString());
		final Combatente quem = noAlvo ? alvo : usuario;
		if (quem == null || noAlvo && alvoEsquivou(usuario, alvo, ctx, esq))
			return;
		int acoes = spec.get("acoes").getAsInt();
		if (e.has("acoes_com_armadilha") && ctx.armadilhaContra(quem))
			acoes = e.get("acoes_com_armadilha").getAsInt();
		final Modificador m = criarMod(spec, fonte, nome, acoes);
		if (m.drenoRodada > 0)
			m.drenoPara = usuario;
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
		m.recemCriado = quem == usuario && m.rodadas <= 0 && !(e.has("conta_ativacao") && e.get("conta_ativacao").getAsBoolean());
		if (m.vazio() && m.ignoraReducao) {
			quem.aplicarMod(m);
			ctx.nota(new Nota(ctx.nome(quem) + " fica firme: ignora a próxima redução"
					+ (m.ignoraAtr == null ? "" : " de " + nomeAtributo(m.ignoraAtr)) + ".", quem, Visual.PROTECAO));
		} else if (quem.aplicarMod(m))
			ctx.nota(new Nota(descrever(ctx.nome(quem), m), quem, m.reducao() && !m.bonus() ? Visual.DEBUFF : Visual.BUFF));
		else
			ctx.nota(new Nota(ctx.nome(quem) + " ignorou a redução!", quem, Visual.PROTECAO));
	}

	static Modificador criarMod(JsonObject spec, String fonte, String nome, int acoes) {
		final Modificador m = new Modificador(fonte, nome, acoes);
		if (spec.has("atributos"))
			for (Map.Entry<String, JsonElement> a : spec.getAsJsonObject("atributos").entrySet())
				m.pct.put(Atributo.valueOf(a.getKey()), a.getValue().getAsInt());
		extras(spec, m);
		return m;
	}

	/** Os campos do balanceamento de 29/11 (dano, recebido, precisão, imunidades, efeitos por rodada, carga, foco). */
	private static void extras(JsonObject e, Modificador m) {
		if (e.has("dano"))
			m.dano = e.get("dano").getAsInt();
		if (e.has("recebido"))
			m.recebido = e.get("recebido").getAsInt();
		if (e.has("recebido_categoria"))
			m.recebidoCategoria = e.get("recebido_categoria").getAsString();
		if (e.has("precisao"))
			m.precisao = e.get("precisao").getAsInt();
		if (e.has("sem_guarda"))
			m.semGuarda = e.get("sem_guarda").getAsBoolean();
		if (e.has("imune_estado"))
			m.imuneEstado = e.get("imune_estado").getAsJsonPrimitive().isBoolean() ? (e.get("imune_estado").getAsBoolean() ? "*" : null)
					: e.get("imune_estado").getAsString();
		if (e.has("imune_reducao"))
			m.imuneReducao = e.get("imune_reducao").getAsBoolean();
		if (e.has("cura_rodada"))
			m.curaRodada = e.get("cura_rodada").getAsDouble();
		if (e.has("so_sob"))
			m.soSob = e.get("so_sob").getAsString();
		if (e.has("dreno_rodada"))
			m.drenoRodada = e.get("dreno_rodada").getAsDouble();
		if (e.has("rodadas"))
			m.rodadas = e.get("rodadas").getAsInt();
		if (e.has("carga"))
			m.carga = e.get("carga").getAsInt();
		if (e.has("carga_categoria"))
			m.cargaCategoria = e.get("carga_categoria").getAsString();
		if (e.has("foco_precisao"))
			m.focoPrecisao = e.get("foco_precisao").getAsBoolean();
		if (e.has("foco_pressao"))
			m.focoPressao = e.get("foco_pressao").getAsInt();
		if (e.has("esquiva"))
			m.esquiva = e.get("esquiva").getAsInt();
		if (e.has("desconto"))
			m.desconto = e.get("desconto").getAsInt();
		if (e.has("desconto_categoria"))
			m.descontoCategoria = e.get("desconto_categoria").getAsString();
		if (e.has("cura_ao_acertar"))
			m.curaAoAcertar = e.get("cura_ao_acertar").getAsDouble();
		if (e.has("folego_rodada"))
			m.folegoRodada = e.get("folego_rodada").getAsInt();
		if (e.has("interferencia"))
			m.interferencia = e.get("interferencia").getAsInt();
	}

	private static boolean temBonus(Modificador m) {
		return m.pct.values().stream().anyMatch(v -> v > 0) || m.esquiva > 0;
	}

	/** "Cocórrego: Defesa Mágica +20% (2 ações)." */
	static String descrever(String quem, Modificador m) {
		final List<String> partes = new ArrayList<>();
		for (Map.Entry<Atributo, Integer> a : m.pct.entrySet())
			partes.add(nomeAtributo(a.getKey()) + " " + (a.getValue() > 0 ? "+" : "−") + Math.abs(a.getValue()) + "%");
		if (m.dano != 0)
			partes.add("dano " + (m.dano > 0 ? "+" : "−") + Math.abs(m.dano) + "%");
		if (m.recebido != 0)
			partes.add("dano " + ("magico".equals(m.recebidoCategoria) ? "mágico " : "fisico".equals(m.recebidoCategoria) ? "físico " : "")
					+ "recebido " + (m.recebido > 0 ? "+" : "−") + Math.abs(m.recebido) + "%");
		if (m.carga > 0)
			partes.add("próximo golpe" + ("fisico".equals(m.cargaCategoria) ? " físico" : "magico".equals(m.cargaCategoria) ? " mágico" : "")
					+ " +" + m.carga + "%");
		if (m.precisao != 0)
			partes.add("mira " + (m.precisao > 0 ? "+" : "−") + Math.abs(m.precisao) + "%");
		if (m.semGuarda)
			partes.add("sem Guarda");
		if (m.imuneEstado != null)
			partes.add("*".equals(m.imuneEstado) ? "imune a estados negativos" : "imune a " + Nomes.estado(m.imuneEstado));
		if (m.imuneReducao)
			partes.add("imune a redutores");
		if (m.curaRodada > 0)
			partes.add("cura " + Math.round(m.curaRodada * 100) + "% do Vigor por rodada" + (m.soSob != null ? " (" + Campo.nome(m.soSob) + ")" : ""));
		if (m.drenoRodada > 0)
			partes.add("perde " + Math.round(m.drenoRodada * 100) + "% do Vigor por rodada");
		if (m.focoPrecisao)
			partes.add("mira sem errar");
		if (m.focoPressao > 0)
			partes.add("+" + m.focoPressao + " de pressão por golpe");
		if (m.esquiva > 0)
			partes.add("esquiva +" + m.esquiva);
		if (m.desconto > 0)
			partes.add("próximo ataque" + ("fisico".equals(m.descontoCategoria) ? " físico" : "") + " gasta −" + m.desconto + " de fôlego");
		if (m.curaAoAcertar > 0)
			partes.add("o próximo ataque que acertar cura " + Math.round(m.curaAoAcertar * 100) + "% do Vigor");
		if (m.folegoRodada > 0)
			partes.add("+" + m.folegoRodada + " de fôlego na próxima rodada");
		if (m.interferencia > 0)
			partes.add("perde " + m.interferencia + " de fôlego se usar um suporte");
		if ("*".equals(m.bloqueiaEstado))
			partes.add("barra o próximo estado negativo");
		final String duracao = m.rodadas > 0 ? m.rodadas + (m.rodadas == 1 ? " rodada" : " rodadas")
				: m.permanente ? "até sair de campo" : m.acoes + (m.acoes == 1 ? " ação" : " ações");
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
		// Reacender, Fotossíntese: cura maior sob um destes campos
		if (e.has("sob") && e.has("fracao_sob"))
			for (JsonElement c : e.getAsJsonArray("sob"))
				if (ctx.campo().ativo(c.getAsString()))
					f = e.get("fracao_sob").getAsDouble();
		switch (e.get("alvo").getAsString()) {
			// Pólen Revigorante: cada aliado vivo fora de campo
			case "reserva" -> {
				boolean alguem = false;
				for (Combatente c : ctx.time(usuario))
					if (c != usuario && c.vivo() && !ctx.emCampo(c) && c.hp < c.hpMax) {
						curar(c, f * Especiais.fatorCura(usuario, c), ctx);
						usuario.curouReservaPendente = true;
						alguem = true;
					}
				if (!alguem && ctx.time(usuario).size() > 1)
					ctx.nota(new Nota("Ninguém na reserva precisava de cura.", usuario, Visual.FALHA));
				return;
			}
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
		curar(quem, f * Especiais.fatorCura(usuario, quem), ctx);
		if (quem != usuario && !ctx.emCampo(quem))
			usuario.curouReservaPendente = true; // Espiral de Clorofila fica mais forte na próxima ação
		if (e.has("cura_usuario_se_outro") && quem != usuario
				&& (!e.has("cura_usuario_sob") || ctx.campo().ativo(e.get("cura_usuario_sob").getAsString())))
			curar(usuario, e.get("cura_usuario_se_outro").getAsDouble(), ctx);
		if (e.has("remove_estado") && quem.estado != null
				&& (e.get("remove_estado").getAsJsonPrimitive().isBoolean() ? e.get("remove_estado").getAsBoolean()
						: e.get("remove_estado").getAsString().equals(quem.estado))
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
		// Muralha Escavada: redução maior se o campo estiver ativo na hora de armar
		if (e.has("sob_campo")) {
			final JsonObject sc = e.getAsJsonObject("sob_campo");
			if (ctx.campo().ativo(sc.get("campo").getAsString())) {
				e = e.deepCopy();
				for (String k : List.of("fisico", "magico"))
					if (sc.has(k))
						e.add(k, sc.get(k));
			}
		}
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

	/** O golpe coberto acertou: o que a proteção faz além de reduzir o dano (Captador de Faíscas, Ímã de Retenção...). */
	static void reagir(Protecao p, Combatente protegido, Combatente atacante, Contexto ctx) {
		if (p.energia > 0 && protegido.vivo() && (p.energiaSob == null || ctx.campo().ativo(p.energiaSob)))
			ganhar(protegido, p.energia, ctx);
		if (p.modAtacante != null && atacante.vivo()) {
			final Modificador m = criarMod(p.modAtacante, p.fonte, p.nome, p.modAtacante.get("acoes").getAsInt());
			m.recemCriado = true; // o golpe que disparou a reação não conta
			ctx.nota(atacante.aplicarMod(m) ? new Nota(p.nome + " pegou " + descrever(ctx.nome(atacante), m), atacante, Visual.DEBUFF)
					: new Nota(ctx.nome(atacante) + " ignorou a redução!", atacante, Visual.PROTECAO));
		}
		if (p.modProprio != null && protegido.vivo()) {
			final Modificador m = criarMod(p.modProprio, p.fonte, p.nome, p.modProprio.get("acoes").getAsInt());
			protegido.aplicarMod(m);
			ctx.nota(new Nota(p.nome + ": " + descrever(ctx.nome(protegido), m), protegido, Visual.BUFF));
		}
	}

	private static void troca(JsonObject e, String fonte, String nome, Combatente usuario, Contexto ctx) {
		// Pedra de Revezamento: os bônus de quem sai passam para quem entra (sair de campo apaga os de quem sai)
		final List<Modificador> bonus = new ArrayList<>();
		if (e.has("passa_bonus") && e.get("passa_bonus").getAsBoolean())
			for (Modificador m : usuario.mods)
				if (m.bonus() && !m.reducao())
					bonus.add(m);
		final Combatente entra = ctx.trocarPorGolpe(usuario, e.has("sem_armadilhas") && e.get("sem_armadilhas").getAsBoolean());
		if (entra == null) {
			ctx.nota(new Nota("Não havia ninguém na reserva para trocar.", usuario, Visual.FALHA));
			return;
		}
		if (!bonus.isEmpty()) {
			for (Modificador m : bonus) {
				m.recemCriado = false;
				entra.aplicarMod(m);
			}
			ctx.nota(new Nota(ctx.nome(entra) + " recebeu " + (bonus.size() == 1 ? "o bônus" : "os bônus") + " do revezamento!", entra, Visual.BUFF));
		} else if (e.has("passa_bonus"))
			ctx.nota(new Nota("Não havia bônus para passar.", entra, Visual.FALHA));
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
				case "usuario_renasceu" -> usuario.renasceu;
				case "usuario_atingido" -> usuario.atingidoDesdeAcao;
				case "defesa_vence_ataque" -> usuario.atrEfetivo(Atributo.DEFESA_FISICA) >= v.getAsDouble() * alvo.atrEfetivo(Atributo.ATAQUE_FISICO);
				case "alvo_vigor_menor" -> alvo.hp < alvo.hpMax * v.getAsDouble();
				case "alvo_mais_folego" -> alvo.energia > usuario.energia;
				case "alvo_menos_folego" -> alvo.energia < usuario.energia;
				case "torcida_minima" -> usuario.torcida >= v.getAsInt();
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
		final Esquiva semEsquiva = new Esquiva();
		semEsquiva.esquivou = false;
		for (JsonElement el : atq.getAsJsonArray("apos_acao"))
			efeito(el.getAsJsonObject(), g.id(), g.nome(), usuario, alvo, ctx, semEsquiva);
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
		aposDano(g, usuario, alvo, ctx, Regiao.TRONCO.ordinal());
	}

	/** Com a região mirada (para "pressao" na região "mira"). */
	static void aposDano(br.galetocraft.dados.Golpe g, Combatente usuario, Combatente alvo, Contexto ctx, int mira) {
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
					if (quem.vivo())
						ganhar(quem, e.get("quanto").getAsInt(), ctx);
				}
				case "pressao" -> {
					if (alvo.vivo())
						pressionar(alvo, regiaoDe(e.get("regiao").getAsString(), alvo, mira), e.get("quanto").getAsInt(), ctx);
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
				// os outros (enfraquece, prender, veneno_avanca, remove_bonus_todos, limpar_armadilhas...) são os
				// mesmos dos suportes, sem nova esquiva
				default -> efeito(e, g.id(), g.nome(), usuario, alvo, ctx, semEsquiva);
			}
		}
	}

	// ------------------------------------------------------------------ Mira, fôlego e prisão (balanceamento de 29/11)

	/** Muda o fôlego e narra ("recuperou 15 de fôlego" / "perdeu 30 de fôlego"). */
	static void ganhar(Combatente quem, int q, Contexto ctx) {
		final int antes = quem.energia;
		quem.ganharEnergia(q);
		final int mudou = Math.abs(quem.energia - antes);
		if (mudou > 0)
			ctx.nota(new Nota(ctx.nome(quem) + (q > 0 ? " recuperou " : " perdeu ") + mudou + " de fôlego!", quem,
					q > 0 ? Visual.ENERGIA : Visual.DEBUFF));
	}

	/** O alvo não pode trocar por vontade própria por N ações (não encurta uma prisão maior). */
	static void prender(Combatente alvo, int acoes, Contexto ctx) {
		if (alvo.presoAcoes >= acoes)
			return;
		alvo.presoAcoes = acoes;
		ctx.nota(new Nota(ctx.nome(alvo) + " ficou preso: não pode trocar por " + acoes + (acoes == 1 ? " ação!" : " ações!"), alvo,
				Visual.DEBUFF));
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
				ctx.nota(new Nota(r.curto + " de " + ctx.nome(alvo) + " " + r.verbo("ficou", "ficaram") + " " + r.exposta()
						+ "! (+15% de dano ali)", alvo, Visual.DEBUFF));
		}
		if (subiu && regiao < 0)
			ctx.nota(new Nota("O corpo todo de " + ctx.nome(alvo) + " sentiu o golpe: +" + quanto + " de pressão em cada região.", alvo,
					Visual.DEBUFF));
		else if (subiu)
			ctx.nota(new Nota("+" + quanto + " de pressão " + Regiao.values()[regiao].comPreposicao() + " de " + ctx.nome(alvo) + ".",
					alvo, Visual.DEBUFF));
	}

	/** Fissura Absoluta: a região mais pressionada rompe na hora, se tiver ao menos o mínimo de pressão. */
	static void romper(Combatente alvo, int minimo, Contexto ctx) {
		if (alvo.rompida >= 0) {
			ctx.nota(new Nota(ctx.nome(alvo) + " já tem uma região rompida.", alvo, Visual.FALHA));
			return;
		}
		final int i = regiaoDe("mais_pressionada", alvo, -1);
		if (alvo.pressao[i] < minimo) {
			ctx.nota(new Nota("Não abriu: nenhuma região de " + ctx.nome(alvo) + " tinha " + minimo + " de pressão.", alvo, Visual.FALHA));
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
		ctx.nota(new Nota("RUPTURA! " + r.curto + " de " + ctx.nome(alvo) + " " + r.verbo("rompeu", "romperam") + ": " + r.textoRuptura() + "!",
				alvo, Visual.DEBUFF));
	}

	/** Pouso Estratégico: tira pressão de todas as regiões e encerra a ruptura. */
	private static void alivio(JsonObject e, Combatente usuario, Contexto ctx) {
		final int q = e.get("pressao").getAsInt();
		for (int i = 0; i < usuario.pressao.length; i++)
			usuario.pressao[i] = Math.max(0, usuario.pressao[i] - q);
		String extra = "";
		if (e.has("encerra_ruptura") && e.get("encerra_ruptura").getAsBoolean() && usuario.rompida >= 0) {
			final Regiao r = Regiao.values()[usuario.rompida];
			usuario.pressao[usuario.rompida] = 0;
			usuario.rompida = -1;
			usuario.rupturaRestante = 0;
			usuario.finalizador = false;
			extra = " " + r.curto + " " + r.verbo("se recuperou", "se recuperaram") + ".";
		}
		ctx.nota(new Nota(ctx.nome(usuario) + " se recompôs: −" + q + " de pressão no corpo." + extra, usuario, Visual.CURA));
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
		// a favor, no próprio lado (Círculo de Rebentos, Escolta das Nuvens, Sinal de Revezamento...)
		final boolean aFavor = e.has("lado") && "proprio".equals(e.get("lado").getAsString());
		if (e.has("cura")) {
			ctx.nota(new Nota(nome + " acolhe " + ctx.nome(entrante) + "!", entrante, Visual.CURA));
			curar(entrante, e.get("cura").getAsDouble(), ctx);
		}
		if (e.has("estado")) {
			ctx.nota(new Nota(nome + " pegou " + ctx.nome(entrante) + " na entrada!", entrante, Visual.ARMADILHA));
			ctx.darEstado(entrante, e.get("estado").getAsString());
		}
		if (e.has("energia")) {
			ctx.nota(new Nota(nome + " pegou " + ctx.nome(entrante) + " na entrada!", entrante, Visual.ARMADILHA));
			ganhar(entrante, e.get("energia").getAsInt(), ctx);
		}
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
				ctx.nota(new Nota(nome + (aFavor ? " ajuda " : " pegou ") + ctx.nome(entrante) + "! " + descrever(ctx.nome(entrante), m), entrante,
						aFavor ? Visual.BUFF : Visual.ARMADILHA));
		}
	}
}
