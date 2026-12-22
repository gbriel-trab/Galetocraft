package br.galetocraft.rinha;

import com.google.gson.JsonObject;

/**
 * Proteção contra o próximo golpe recebido ("−25% de dano mágico na próxima ação ofensiva recebida"). Some quando é
 * usada, quando o protegido sai de campo ou, se tiver prazo, depois de N ações próprias dele.
 */
final class Protecao {
	final String fonte, nome;
	/** Que golpe ativa: "fisico", "magico" ou "qualquer". */
	final String gatilho;
	/** Redução em % do dano físico e do mágico; no segundo acerto da mesma ação, quando diferente. */
	final int fisico, magico, segundoAcerto;
	/** "acao": cobre a ação inteira (os dois acertos); "acerto": só o primeiro acerto. */
	final boolean cobreAcao;
	/** Fração do dano sofrido devolvida ao atacante (na ação toda / só no segundo acerto). */
	final double devolve, devolveSegundo;
	/** Golpes cobertos não têm a esquiva universal (Revide das Marés). */
	final boolean semEsquiva;
	/** O golpe coberto não deixa o protegido com menos que isto (Revide das Marés: 1). */
	final int hpMinimo;
	/** Estado que o atacante recebe ao acertar um golpe coberto (Retorno de Cinzas: Chamusca); null = nenhum. */
	final String estadoAtacante;
	/** Só cobre golpes deste elemento (Captador de Faíscas: Elétrico); null = todos. */
	final String elemento;
	/** Só cobre um golpe que tiraria pelo menos esta fração do Vigor (Fivelas de Reserva). */
	final double danoMinimo;
	/** Fôlego que o protegido ganha quando o golpe coberto acerta, só sob este campo, se houver (Maré da Consciência). */
	final int energia;
	final String energiaSob;
	/** Efeitos de quando o golpe coberto acerta: um em quem bateu (Ímã de Retenção), outro no protegido (Polaridade de Retorno). */
	final JsonObject modAtacante, modProprio;
	/** Ações próprias até a proteção sumir (0 = só quando for usada). */
	int expiraAcoes;
	boolean recemCriado;

	Protecao(String fonte, String nome, JsonObject e) {
		this.fonte = fonte;
		this.nome = nome;
		this.gatilho = texto(e, "gatilho", "qualquer");
		this.fisico = inteiro(e, "fisico");
		this.magico = inteiro(e, "magico");
		this.segundoAcerto = inteiro(e, "segundo_acerto");
		this.cobreAcao = !"acerto".equals(texto(e, "consumo", "acao"));
		this.devolve = e.has("devolve") ? e.get("devolve").getAsDouble() : 0;
		this.devolveSegundo = e.has("devolve_segundo_acerto") ? e.get("devolve_segundo_acerto").getAsDouble() : 0;
		this.semEsquiva = e.has("sem_esquiva") && e.get("sem_esquiva").getAsBoolean();
		this.hpMinimo = inteiro(e, "hp_minimo");
		this.estadoAtacante = e.has("estado_atacante") ? e.get("estado_atacante").getAsString() : null;
		this.elemento = texto(e, "elemento", null);
		this.danoMinimo = e.has("dano_minimo") ? e.get("dano_minimo").getAsDouble() : 0;
		this.energia = inteiro(e, "energia");
		this.energiaSob = texto(e, "energia_sob", null);
		this.modAtacante = e.has("mod_atacante") ? e.getAsJsonObject("mod_atacante") : null;
		this.modProprio = e.has("mod_proprio") ? e.getAsJsonObject("mod_proprio") : null;
		this.expiraAcoes = inteiro(e, "expira_acoes");
		this.recemCriado = expiraAcoes > 0;
	}

	boolean cobre(boolean golpeFisico) {
		return switch (gatilho) {
			case "fisico" -> golpeFisico;
			case "magico" -> !golpeFisico;
			default -> true;
		};
	}

	/** Cobre este golpe? {@code elementoGolpe} é o nome do elemento ("Elétrico") ou null. */
	boolean cobre(boolean golpeFisico, String elementoGolpe) {
		return cobre(golpeFisico) && (elemento == null || elemento.equals(elementoGolpe));
	}

	/** Não reduz nem devolve nada: só reage ao golpe (Ímã de Retenção). Não ocupa o lugar de uma proteção de verdade. */
	boolean soReacao() {
		return fisico == 0 && magico == 0 && devolve == 0 && devolveSegundo == 0 && hpMinimo == 0 && estadoAtacante == null;
	}

	/** "golpe Elétrico", "golpe físico", "golpe mágico" ou "golpe". */
	private String golpe() {
		return elemento != null ? "golpe " + elemento : "fisico".equals(gatilho) || fisico > 0 && magico == 0 ? "golpe físico"
				: "magico".equals(gatilho) || magico > 0 && fisico == 0 ? "golpe mágico" : "golpe";
	}

	/** O que mais acontece quando a proteção vale (", +20 de fôlego"). */
	private String reacao() {
		return (energia > 0 ? ", +" + energia + " de fôlego" + (energiaSob != null ? " (" + Campo.nome(energiaSob) + ")" : "") : "")
				+ (modAtacante != null ? ", atrapalha quem acertar" : "") + (modProprio != null ? ", prepara o contra-ataque" : "");
	}

	/** Redução em % para este acerto (0 = primeiro, 1 = segundo). */
	int reducao(boolean golpeFisico, int acerto) {
		if (acerto > 0 && segundoAcerto > 0)
			return segundoAcerto;
		return golpeFisico ? fisico : magico;
	}

	/** "Névoa Protetora: −25% no próximo golpe mágico". */
	String texto() {
		final StringBuilder sb = new StringBuilder(nome).append(": ");
		if (fisico == 0 && magico == 0)
			sb.append("no próximo ").append(golpe()).append(reacao());
		else if (elemento != null)
			sb.append("−").append(Math.max(fisico, magico)).append("% no próximo ").append(golpe()).append(reacao());
		else if (fisico > 0 && magico > 0)
			sb.append("−").append(fisico).append("% físico, −").append(magico).append("% mágico");
		else if (fisico > 0)
			sb.append("−").append(fisico).append("% no próximo golpe físico");
		else
			sb.append("−").append(magico).append("% no próximo golpe mágico");
		if (danoMinimo > 0)
			sb.append(", se for forte");
		if (devolve > 0)
			sb.append(", devolve ").append(Math.round(devolve * 100)).append('%');
		if (estadoAtacante != null)
			sb.append(", ").append(br.galetocraft.dados.Nomes.estado(estadoAtacante)).append(" em quem acertar");
		return sb.toString();
	}

	/** A frase de quando a proteção é armada. */
	String anuncio(String quem) {
		final int pct = Math.max(fisico, magico);
		if (pct == 0)
			return quem + " se prepara para o próximo " + golpe() + ": " + reacao().substring(2) + "!";
		return quem + " se protege: −" + pct + "% no próximo " + golpe() + (danoMinimo > 0 ? " forte" : "") + reacao()
				+ (devolve > 0 ? " e devolve " + Math.round(devolve * 100) + "% do dano" : "")
				+ (estadoAtacante != null ? " e deixa " + br.galetocraft.dados.Nomes.estado(estadoAtacante) + " em quem acertar" : "") + "!";
	}

	private static int inteiro(JsonObject e, String k) {
		return e.has(k) ? e.get(k).getAsInt() : 0;
	}

	private static String texto(JsonObject e, String k, String padrao) {
		return e.has(k) ? e.get(k).getAsString() : padrao;
	}
}
