package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Nomes;
import br.galetocraft.dados.Suportes;

/**
 * Aplica as regras dos golpes: os efeitos dos suportes ({@code suportes.json}) e o que os ataques fazem além do dano
 * ({@code ataques.json}). Os dois usam o mesmo vocabulário de efeitos ({@link #efeito}) e de condições
 * ({@link #condicao}). Não depende do Minecraft: a Rinha entrega um {@link Contexto} e recebe cada linha da narração em
 * ordem, por {@link Contexto#nota}. Troca e armadilha mexem no lado de cada jogador e ficam com a Rinha.
 * <p>
 * Os dois arquivos saem de ferramentas/revisao_combate.py, que escreve o texto do cartão a partir da mesma regra.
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
	static String bloqueio(JsonObject sup, Combatente usuario, Combatente alvo, Campo campo, List<Combatente> time) {
		if (sup == null)
			return null;
		final JsonObject ex = sup.has("exige") ? sup.getAsJsonObject("exige") : new JsonObject();
		for (String k : List.of("clima", "santuario"))
			if (ex.has(k) && !campo.ativo(ex.get(k).getAsString()))
				return "precisa " + Campo.comDe(ex.get(k).getAsString());
		if (ex.has("estado_alvo") && (alvo == null || alvo.estado == null))
			return "o adversário precisa estar com um estado negativo";
		if (ex.has("bonus_alvo") && (alvo == null || alvo.mods.stream().noneMatch(MotorSuporte::roubavel)))
			return "o adversário não tem bônus";
		for (JsonElement el : sup.getAsJsonArray("efeitos")) {
			final JsonObject e = el.getAsJsonObject();
			switch (e.get("tipo").getAsString()) {
				case "troca" -> {
					if (time.stream().noneMatch(c -> c != usuario && c.vivo()))
						return "não há galeto na reserva para trocar";
				}
				case "ressuscita" -> {
					if (usuario.juramentoUsado)
						return "só vale uma vez por Rinha";
					if (time.stream().allMatch(Combatente::vivo))
						return "nenhum aliado caiu";
					if (usuario.hp <= Math.ceil(usuario.hpMax * numero(e, "custo")))
						return "precisa de mais da metade do " + Nomes.VIGOR;
				}
				case "sacrificio" -> {
					if (usuario.hp <= Math.ceil(usuario.hpMax * numero(e, "fracao")))
						return "não tem " + Nomes.VIGOR + " para dividir";
					if (time.stream().noneMatch(c -> c != usuario && c.vivo() && c.hp < c.hpMax))
						return "ninguém na reserva está ferido";
				}
				case "em" -> {
					if ("reserva".equals(texto(e, "quem", "")) && time.stream().noneMatch(c -> c != usuario && c.vivo()))
						return "não há aliado na reserva";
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
				ctx.nota(new Nota(ctx.nome(alvo) + " se esquivou!", alvo, Visual.FALHA));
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
				ctx.nota(new Nota(p.anuncio(ctx.nome(usuario)), usuario, Visual.PROTECAO));
			}
			case "troca" -> troca(e, fonte, nome, usuario, ctx);
			case "armadilha" -> ctx.armar(usuario, fonte, nome, e);
			case "limpar_armadilhas" -> ctx.limparArmadilhas(usuario, e);
			case "estado" -> {
				if ("usuario".equals(texto(e, "alvo", "alvo")))
					ctx.darEstado(usuario, e.get("estado").getAsString());
				else if (pega(usuario, alvo, ctx, esq))
					ctx.darEstado(alvo, e.get("estado").getAsString());
			}
			case "cura_estado_bando" -> {
				boolean alguem = false;
				for (Combatente c : ctx.time(usuario))
					if (c.vivo())
						alguem |= livrar(c, ctx);
				if (!alguem)
					ctx.nota(new Nota("Ninguém do bando tinha estado negativo.", usuario, Visual.FALHA));
			}
			case "escudo" -> Especiais.blindar(usuario, numero(e, "fracao"), inteiro(e, "rodadas"), nome, ctx);
			case "em" -> emAliado(e, fonte, nome, usuario, alvo, ctx, esq);
			// Brasa Compartilhada: paga com o próprio Vigor (o bloqueio garante que não cai)
			case "sacrificio" -> {
				final int perda = Math.min(usuario.hp - 1, (int) Math.ceil(usuario.hpMax * numero(e, "fracao")));
				usuario.hp -= perda;
				ctx.nota(new Nota(ctx.nome(usuario) + " dividiu a própria brasa: −" + perda + " de " + Nomes.VIGOR + ".", usuario, Visual.DEBUFF));
			}
			case "ascensao" -> {
				if (usuario.ascensao >= Especiais.ASCENSAO_MAX) {
					ctx.nota(new Nota(ctx.nome(usuario) + " já está no plano mais alto.", usuario, Visual.FALHA));
					return;
				}
				usuario.ascensao++;
				ctx.nota(new Nota(ctx.nome(usuario) + " ascendeu: +" + usuario.ascensao * 50 + "% de Ataque Mágico e de " + Nomes.AGILIDADE + "!",
						usuario, Visual.BUFF));
			}
			// Juramento da Fênix: o aliado caído volta para a reserva, sem estados, e quem jura paga com o próprio Vigor
			case "ressuscita" -> {
				for (Combatente c : ctx.time(usuario))
					if (!c.vivo()) {
						usuario.juramentoUsado = true;
						usuario.hp -= Math.min(usuario.hp - 1, (int) Math.ceil(usuario.hpMax * numero(e, "custo")));
						c.hp = Math.max(1, (int) Math.ceil(c.hpMax * numero(e, "fracao")));
						c.estado = null;
						c.ocorrenciasVeneno = 0;
						ctx.nota(new Nota(ctx.nome(usuario) + " deu metade da chama: " + ctx.nome(c) + " voltou à vida!", usuario, Visual.CURA));
						break;
					}
			}
			case "dissipa_campo" -> {
				boolean tirou = false;
				for (String id : ctx.campo().dissipar()) {
					tirou = true;
					ctx.nota(new Nota(Campo.fim(id), usuario, Visual.CAMPO, id));
				}
				if (marca(e, "limpa_armadilhas")) {
					final JsonObject quieto = new JsonObject();
					quieto.addProperty("silencioso", true);
					tirou |= ctx.limparArmadilhas(usuario, quieto);
				}
				if (!tirou)
					ctx.nota(new Nota("Não havia clima, santuário nem armadilha para limpar.", usuario, Visual.FALHA));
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
				ctx.nota(new Nota(ctx.nome(usuario) + (tirou ? " se livrou dos redutores!" : " não tinha redutores."), usuario,
						tirou ? Visual.CURA : Visual.FALHA));
			}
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
				ctx.nota(new Nota("O veneno de " + ctx.nome(alvo) + " ficou mais forte!", alvo, Visual.DEBUFF));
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
					ctx.nota(new Nota(ctx.nome(usuario) + " roubou " + m.nome + " de " + ctx.nome(alvo) + "!", usuario, Visual.BUFF));
			}
			case "arranca_defesas" -> {
				if (pega(usuario, alvo, ctx, esq))
					ctx.nota(arrancarDefesas(alvo) ? new Nota(nome + " arrancou as defesas de " + ctx.nome(alvo) + "!", alvo, Visual.DEBUFF)
							: new Nota(ctx.nome(alvo) + " não tinha defesas para arrancar.", alvo, Visual.FALHA));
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
		ctx.nota(new Nota(ctx.nome(c) + " se livrou " + Nomes.doEstado(c.estado) + "!", c, Visual.CURA));
		c.estado = null;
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
		final String antes = ctx.campo().invocar(id);
		final int r = ctx.campo().rodadas(id);
		ctx.nota(new Nota((id.equals(antes) ? Campo.nome(id) + " renovado" : Campo.anuncio(id)) + (r >= Campo.SEM_FIM ? "" : " (" + r + " rodadas)"),
				usuario, Visual.CAMPO, id));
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
				ctx.nota(new Nota(ctx.nome(quem) + " ainda não usou nenhum golpe.", quem, Visual.FALHA));
				return;
			}
			m.travaGolpe = quem.ultimoGolpe;
		}
		darMod(quem, m, ctx);
	}

	/** Aplica e narra ("Cocórak: causa +50% de dano (2 ataques)."). Devolve false se o alvo ignora redutores. */
	static boolean darMod(Combatente quem, Modificador m, Contexto ctx) {
		if (!quem.aplicarMod(m)) {
			ctx.nota(new Nota(ctx.nome(quem) + " ignorou a redução!", quem, Visual.PROTECAO));
			return false;
		}
		ctx.nota(new Nota(ctx.nome(quem) + ": " + String.join(", ", m.partes()) + " (" + m.duracao() + ").", quem,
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

	private static void curar(Combatente quem, double fracao, Contexto ctx) {
		if (!quem.vivo())
			return;
		final boolean cheio = quem.hp >= quem.hpMax;
		final int c = quem.curar((int) Math.ceil(quem.hpMax * fracao - 1e-9));
		final String nome = ctx.nome(quem) + (ctx.emCampo(quem) ? "" : " (reserva)");
		ctx.nota(new Nota(nome + (c > 0 ? " recuperou " + c + " de " + Nomes.VIGOR + "!"
				: cheio ? " já está com o " + Nomes.VIGOR + " cheio." : " não consegue recuperar " + Nomes.VIGOR + "!"), quem,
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
			ctx.nota(new Nota("Não havia ninguém na reserva para trocar.", usuario, Visual.FALHA));
			return;
		}
		if (!bonus.isEmpty()) {
			bonus.forEach(entra::aplicarMod);
			ctx.nota(new Nota(ctx.nome(entra) + " recebeu " + (bonus.size() == 1 ? "o bônus" : "os bônus") + " do revezamento!", entra, Visual.BUFF));
		} else if (marca(e, "passa_bonus"))
			ctx.nota(new Nota("Não havia bônus para passar.", entra, Visual.FALHA));
		if (e.has("cura_entrante"))
			curar(entra, numero(e, "cura_entrante"), ctx);
		if (e.has("mod_entrante") && entra.vivo())
			darMod(entra, criarMod(e.getAsJsonObject("mod_entrante"), fonte, nome), ctx);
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

	/** O atributo está reduzido por um golpe (ou, na Agilidade, pelo Choque)? */
	private static boolean perdeu(Combatente c, Atributo a) {
		return c.mods.stream().anyMatch(m -> m.pct.getOrDefault(a, 0) < 0) || a == Atributo.VELOCIDADE && "Paralisia".equals(c.estado);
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
			efeitos(atq.getAsJsonArray("apos_acao"), g.id(), g.nome(), usuario, alvo, ctx, Esquiva.jaAcertou());
	}

	/** Depois de pelo menos um acerto (uma vez por ação), antes da tentativa de estado do golpe. */
	static void aposDano(Golpe g, Combatente usuario, Combatente alvo, Contexto ctx) {
		final JsonObject atq = Suportes.get().ataque(g.id());
		if (atq != null && atq.has("apos_dano"))
			efeitos(atq.getAsJsonArray("apos_dano"), g.id(), g.nome(), usuario, alvo, ctx, Esquiva.jaAcertou());
	}

	// ------------------------------------------------------------------ fôlego, prisão e (desligada) Mira

	/** Muda o fôlego e narra ("recuperou 15 de fôlego" / "perdeu 30 de fôlego"). */
	static void ganhar(Combatente quem, int q, Contexto ctx) {
		final int antes = quem.energia;
		quem.ganharEnergia(q);
		final int mudou = Math.abs(quem.energia - antes);
		if (mudou > 0)
			ctx.nota(new Nota(ctx.nome(quem) + (q > 0 ? " recuperou " : " perdeu ") + mudou + " de fôlego!", quem,
					q > 0 ? Visual.ENERGIA : Visual.DEBUFF));
	}

	/** Preso: não troca por vontade própria nem esquiva, pelas próximas N rodadas (não encurta uma prisão maior). */
	static void prender(Combatente alvo, int rodadas, Contexto ctx) {
		if (alvo.preso >= rodadas)
			return;
		alvo.preso = rodadas;
		alvo.presoNovo = true;
		ctx.nota(new Nota(ctx.nome(alvo) + " ficou Preso: não troca nem esquiva por " + rodadas + (rodadas == 1 ? " rodada!" : " rodadas!"), alvo,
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

	/** O combatente se esquivou de um golpe: o que cada esquiva dá (Corrente de Evasão). */
	static void aoEsquivar(Combatente c, Contexto ctx) {
		for (Modificador m : new ArrayList<>(c.mods))
			if (m.aoEsquivar != null && m.aoEsquivar.has("energia"))
				ganhar(c, inteiro(m.aoEsquivar, "energia"), ctx);
	}

	/** A armadilha tem o que fazer com este galeto agora? (veneno em quem já está com um estado não gasta carga) */
	static boolean armadilhaServe(JsonObject e, Combatente quem) {
		return !e.has("cura_rodada") && !(e.has("estado") && quem.estado != null);
	}

	/** O galeto entrou (ou atacou) no lado de uma armadilha: ela pega o adversário, ou ajuda o aliado (Círculo de Rebentos...). */
	static void dispararArmadilha(JsonObject e, String nome, String fonte, Combatente quem, Contexto ctx) {
		final boolean aFavor = "proprio".equals(texto(e, "lado", ""));
		ctx.nota(new Nota(nome + (aFavor ? " ajuda " : " pegou ") + ctx.nome(quem) + "!", quem, aFavor ? Visual.BUFF : Visual.ARMADILHA));
		if (e.has("cura"))
			curar(quem, numero(e, "cura"), ctx);
		if (e.has("estado"))
			ctx.darEstado(quem, e.get("estado").getAsString());
		if (e.has("energia"))
			ganhar(quem, inteiro(e, "energia"), ctx);
		if (e.has("prende"))
			prender(quem, inteiro(e, "prende"), ctx);
		if (e.has("dano")) {
			final int dano = Math.min(quem.hp, (int) Math.ceil(quem.hpMax * numero(e, "dano") - 1e-9));
			quem.hp -= dano;
			ctx.nota(new Nota(ctx.nome(quem) + " perdeu " + dano + " de " + Nomes.VIGOR + "!", quem, Visual.ARMADILHA));
		}
		if (e.has("mod") && quem.vivo())
			darMod(quem, criarMod(e.getAsJsonObject("mod"), fonte, nome), ctx);
	}
}
