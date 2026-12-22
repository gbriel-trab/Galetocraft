package br.galetocraft.rinha;

import br.galetocraft.dados.Nomes;

import com.google.gson.JsonObject;

/**
 * Proteção armada por um golpe de suporte: vale no próximo golpe coberto que acertar e some (a ação inteira conta como um
 * golpe). Não tem prazo: fica até ser usada ou até o galeto sair de campo.
 */
final class Protecao {
	final String fonte, nome;
	/** Que golpe ativa: "fisico", "magico" ou "qualquer". */
	final String gatilho;
	/** Redução em % do dano físico e do mágico. */
	final int fisico, magico;
	/** Fração do dano sofrido devolvida a quem bateu. */
	final double devolve;
	/** Golpes cobertos não têm a esquiva universal (Revide das Marés). */
	final boolean semEsquiva;
	/** O golpe coberto não deixa o protegido com menos que isto (Revide das Marés, Asas da Vigília: 1). */
	final int hpMinimo;
	/** Só é gasta quando o golpe derrubaria o protegido (Asas da Vigília: vale para qualquer golpe até lá). */
	final boolean soSeDerrubar;
	/** Estado que o atacante recebe ao acertar um golpe coberto (Retorno de Cinzas: Chamusca); null = nenhum. */
	final String estadoAtacante;
	/** Fôlego que o protegido ganha quando o golpe coberto acerta (Captador de Faíscas). */
	final int energia;
	/** Efeitos de quando o golpe coberto acerta: um em quem bateu (Ímã de Retenção), outro no protegido (Ombreira de Cascalho). */
	final JsonObject modAtacante, modProprio;

	Protecao(String fonte, String nome, JsonObject e) {
		this.fonte = fonte;
		this.nome = nome;
		this.gatilho = e.has("gatilho") ? e.get("gatilho").getAsString() : "qualquer";
		this.fisico = inteiro(e, "fisico");
		this.magico = inteiro(e, "magico");
		this.devolve = e.has("devolve") ? e.get("devolve").getAsDouble() : 0;
		this.semEsquiva = e.has("sem_esquiva") && e.get("sem_esquiva").getAsBoolean();
		this.hpMinimo = inteiro(e, "hp_minimo");
		this.soSeDerrubar = e.has("so_se_derrubar") && e.get("so_se_derrubar").getAsBoolean();
		this.estadoAtacante = e.has("estado_atacante") ? e.get("estado_atacante").getAsString() : null;
		this.energia = inteiro(e, "energia");
		this.modAtacante = e.has("mod_atacante") ? e.getAsJsonObject("mod_atacante") : null;
		this.modProprio = e.has("mod_proprio") ? e.getAsJsonObject("mod_proprio") : null;
	}

	boolean cobre(boolean golpeFisico) {
		return switch (gatilho) {
			case "fisico" -> golpeFisico;
			case "magico" -> !golpeFisico;
			default -> true;
		};
	}

	/** Não reduz, não devolve nem segura: só reage ao golpe (Ímã de Retenção). Não ocupa o lugar de uma proteção de verdade. */
	boolean soReacao() {
		return fisico == 0 && magico == 0 && devolve == 0 && hpMinimo == 0 && estadoAtacante == null;
	}

	/** Redução em % para este golpe. */
	int reducao(boolean golpeFisico) {
		return golpeFisico ? fisico : magico;
	}

	private String golpe() {
		return "fisico".equals(gatilho) ? "golpe físico" : "magico".equals(gatilho) ? "golpe mágico" : "golpe";
	}

	private String partes() {
		final StringBuilder sb = new StringBuilder();
		if (Math.max(fisico, magico) > 0)
			sb.append(", −").append(Math.max(fisico, magico)).append("% de dano");
		if (soSeDerrubar)
			sb.append(", não cai");
		if (devolve > 0)
			sb.append(", devolve ").append(Math.round(devolve * 100)).append('%');
		if (estadoAtacante != null)
			sb.append(", ").append(Nomes.estado(estadoAtacante)).append(" em quem bater");
		if (energia > 0)
			sb.append(", +").append(energia).append(" de fôlego");
		if (modAtacante != null)
			sb.append(", atrapalha quem bater");
		if (modProprio != null)
			sb.append(", prepara o contra-ataque");
		return sb.substring(2);
	}

	/** Linha da lista de efeitos ativos: "Névoa Protetora: −50% de dano · próximo golpe mágico". */
	String texto() {
		return nome + ": " + partes() + " · próximo " + golpe();
	}

	/** A frase de quando a proteção é armada. */
	String anuncio(String quem) {
		return quem + " se prepara para o próximo " + golpe() + ": " + partes() + "!";
	}

	private static int inteiro(JsonObject e, String k) {
		return e.has(k) ? e.get(k).getAsInt() : 0;
	}
}
