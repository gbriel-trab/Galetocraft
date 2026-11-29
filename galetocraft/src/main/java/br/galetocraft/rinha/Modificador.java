package br.galetocraft.rinha;

import java.util.EnumMap;
import java.util.Map;

import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;

/**
 * Bônus ou redutor temporário de atributo vindo de um golpe de suporte ("Eleva Defesa Mágica própria em 20% por 2
 * ações"). Dura N ações do galeto afetado; sai junto quando ele deixa o campo (combat_rules.modificadores_temporarios).
 * Reaplicar o mesmo golpe renova o efeito, sem acumular; golpes diferentes somam.
 */
final class Modificador {
	final String fonte, nome;
	/** Variação em % por atributo (+20 = +20%; −12 = −12%). */
	final Map<Atributo, Integer> pct = new EnumMap<>(Atributo.class);
	/** Até sair de campo (sem contagem de ações). */
	final boolean permanente;
	/** Ações restantes do afetado. */
	int acoes;
	/**
	 * Criado durante a ação do próprio afetado: essa ação não conta ("por 2 ações próprias" = as 2 seguintes).
	 */
	boolean recemCriado;
	/** Pontos percentuais extras de esquiva (Corrente de Evasão). */
	int esquiva;
	/** O que acontece quando o afetado se esquiva de um golpe (uma vez). */
	JsonObject aoEsquivar;
	/** Perde esta fração do Vigor depois de cada golpe com dano (Coração de Duas Chamas). */
	double recuoHp;
	/** Anula a primeira tentativa deste estado (Manto da Fornalha: Queimadura). */
	String bloqueiaEstado;
	/** Protege estes pontos da próxima perda de fôlego pelo Afogamento (Véu de Maré). */
	int protegeAfogamento;
	/** Ignora a primeira redução de atributo recebida (Seiva de Ferro no Santuário das Raízes). */
	boolean ignoraReducao;
	/** Só a redução deste atributo (Pancada de Maré: Velocidade); null = qualquer. */
	Atributo ignoraAtr;

	Modificador(String fonte, String nome, int acoes) {
		this.fonte = fonte;
		this.nome = nome;
		this.permanente = acoes <= 0;
		this.acoes = Math.max(0, acoes);
	}

	boolean reducao() {
		return pct.values().stream().anyMatch(v -> v < 0);
	}

	boolean vazio() {
		return pct.isEmpty() && esquiva == 0;
	}

	/** "Véu de Maré: DfM +20% · 2 ações". */
	String texto() {
		final StringBuilder sb = new StringBuilder(nome).append(':');
		for (Map.Entry<Atributo, Integer> e : pct.entrySet())
			sb.append(' ').append(e.getKey().sigla).append(' ').append(e.getValue() > 0 ? "+" : "").append(e.getValue()).append('%');
		if (esquiva != 0)
			sb.append(" esquiva +").append(esquiva);
		if (vazio() && ignoraReducao)
			sb.append(" ignora a próxima redução").append(ignoraAtr == null ? "" : " de " + ignoraAtr.sigla);
		sb.append(" · ").append(permanente ? "até sair de campo" : acoes + (acoes == 1 ? " ação" : " ações"));
		return sb.toString();
	}
}
