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
		m.recemCriado = quem == usuario && !(e.has("conta_ativacao") && e.get("conta_ativacao").getAsBoolean());
		if (quem.aplicarMod(m))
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
