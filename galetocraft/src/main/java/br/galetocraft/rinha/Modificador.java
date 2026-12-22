package br.galetocraft.rinha;

import java.util.EnumMap;
import java.util.Map;

import com.google.gson.JsonObject;

import br.galetocraft.dados.Atributo;

/**
 * Bônus ou redutor temporário vindo de um golpe ("Eleva Defesa Mágica própria em 20% por 2 ações"). Dura N ações do
 * galeto afetado (ou N rodadas, nos efeitos de fim de rodada); sai junto quando ele deixa o campo
 * (combat_rules.modificadores_temporarios). Reaplicar o mesmo golpe renova o efeito, sem acumular; golpes diferentes
 * somam.
 * <p>
 * Desde o grande balanceamento (29/11) os bônus de golpe também podem ser em <b>% de dano</b> (linear, fácil de ler:
 * "+40% de dano"), em vez de % de atributo, que rende menos dano do que parece (dano = ataque/(ataque + 1,5·defesa)).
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
	/** Anula a primeira tentativa deste estado (Manto da Fornalha: Queimadura); "*" = qualquer (Guarda da Primeira Luz). */
	String bloqueiaEstado;
	/** Protege estes pontos da próxima perda de fôlego pelo Afogamento (Véu de Maré). */
	int protegeAfogamento;
	/** Ignora a primeira redução de atributo recebida (Seiva de Ferro no Santuário das Raízes). */
	boolean ignoraReducao;
	/** Só a redução deste atributo (Pancada de Maré: Velocidade); null = qualquer. */
	Atributo ignoraAtr;

	// ---- balanceamento de 29/11 ----
	/** % no dano dos golpes do afetado (+40 = +40%; −30 = os golpes dele causam 30% menos). */
	int dano;
	/** % no dano que o afetado recebe (−30 = recebe 30% menos); só da categoria, se houver ("magico"). */
	int recebido;
	String recebidoCategoria;
	/** Pontos percentuais na precisão da Mira dos golpes do afetado (−25 = a região mirada acerta 25% menos). */
	int precisao;
	/** O afetado não consegue usar a Guarda (Cinza nos Olhos). */
	boolean semGuarda;
	/** Imune a estados negativos: "*" = todos, ou só um ("Queimadura"); null = não. */
	String imuneEstado;
	/** Ignora todo redutor de atributo enquanto durar (Seiva de Ferro). */
	boolean imuneReducao;
	/** Fim de rodada: cura esta fração do Vigor (Elo Regenerativo), só sob este campo, se houver (Coroa de Aguaceiro). */
	double curaRodada;
	String soSob;
	/** Fim de rodada: perde esta fração do Vigor e quem lançou recupera o mesmo (Raízes na Espora). */
	double drenoRodada;
	Combatente drenoPara;
	/** Duração em rodadas (efeitos de fim de rodada); 0 = conta em ações. */
	int rodadas;
	/** +% de dano no próximo golpe desta categoria ("fisico"/"magico"/null = qualquer); depois o efeito some. */
	int carga;
	String cargaCategoria;
	/** Instinto de Briga: golpes acertam a região mirada sem errar e geram pressão extra. */
	boolean focoPrecisao;
	int focoPressao;

	// ---- golpes de suporte de #019 e #020 ----
	/** O próximo ataque desta categoria (null = qualquer) gasta este fôlego a menos; depois some. */
	int desconto;
	String descontoCategoria;
	/** O próximo ataque que acertar cura esta fração do Vigor (Pacto da Retomada); depois some. */
	double curaAoAcertar;
	/** Fôlego a mais no começo da próxima rodada (Bobina de Reserva); depois some. */
	int folegoRodada;
	/** Perde este fôlego depois do próximo golpe de suporte (Arco de Interferência); depois some. */
	int interferencia;

	Modificador(String fonte, String nome, int acoes) {
		this.fonte = fonte;
		this.nome = nome;
		this.permanente = acoes <= 0;
		this.acoes = Math.max(0, acoes);
	}

	/** Tem alguma parte que atrapalha o afetado (redutor de atributo ou de dano, menos precisão, sem Guarda...). */
	boolean reducao() {
		return pct.values().stream().anyMatch(v -> v < 0) || dano < 0 || recebido > 0 || precisao < 0 || semGuarda
				|| drenoRodada > 0 || interferencia > 0;
	}

	/** Tem alguma parte que ajuda o afetado. */
	boolean bonus() {
		return pct.values().stream().anyMatch(v -> v > 0) || esquiva > 0 || dano > 0 || recebido < 0 || imuneEstado != null
				|| imuneReducao || curaRodada > 0 || carga > 0 || focoPrecisao || focoPressao > 0 || desconto > 0
				|| curaAoAcertar > 0 || folegoRodada > 0 || "*".equals(bloqueiaEstado);
	}

	boolean vazio() {
		return pct.isEmpty() && esquiva == 0 && dano == 0 && recebido == 0 && precisao == 0 && !semGuarda
				&& imuneEstado == null && !imuneReducao && curaRodada == 0 && drenoRodada == 0 && carga == 0
				&& !focoPrecisao && focoPressao == 0 && desconto == 0 && curaAoAcertar == 0 && folegoRodada == 0 && interferencia == 0
				&& !"*".equals(bloqueiaEstado);
	}

	/** "Véu de Maré: DfM +20% · 2 ações". */
	String texto() {
		final StringBuilder sb = new StringBuilder(nome).append(':');
		for (Map.Entry<Atributo, Integer> e : pct.entrySet())
			sb.append(' ').append(e.getKey().sigla).append(' ').append(e.getValue() > 0 ? "+" : "").append(e.getValue()).append('%');
		if (dano != 0)
			sb.append(" dano ").append(dano > 0 ? "+" : "").append(dano).append('%');
		if (recebido != 0)
			sb.append(" dano ").append("magico".equals(recebidoCategoria) ? "mágico " : "fisico".equals(recebidoCategoria) ? "físico " : "")
					.append("recebido ").append(recebido > 0 ? "+" : "").append(recebido).append('%');
		if (carga != 0)
			sb.append(" próximo golpe").append("fisico".equals(cargaCategoria) ? " físico" : "magico".equals(cargaCategoria) ? " mágico" : "")
					.append(" +").append(carga).append('%');
		if (precisao != 0)
			sb.append(" mira ").append(precisao).append('%');
		if (semGuarda)
			sb.append(" sem Guarda");
		if (imuneEstado != null)
			sb.append(" imune a ").append("*".equals(imuneEstado) ? "estados" : br.galetocraft.dados.Nomes.estado(imuneEstado));
		if (imuneReducao)
			sb.append(" imune a redutores");
		if (curaRodada > 0)
			sb.append(" +").append(Math.round(curaRodada * 100)).append("% de Vigor por rodada");
		if (drenoRodada > 0)
			sb.append(" −").append(Math.round(drenoRodada * 100)).append("% de Vigor por rodada");
		if (focoPrecisao)
			sb.append(" mira certeira");
		if (focoPressao > 0)
			sb.append(" +").append(focoPressao).append(" de pressão");
		if (esquiva != 0)
			sb.append(" esquiva +").append(esquiva);
		if (desconto > 0)
			sb.append(" próximo ataque").append("fisico".equals(descontoCategoria) ? " físico" : "").append(" −").append(desconto).append(" de fôlego");
		if (curaAoAcertar > 0)
			sb.append(" próximo acerto cura ").append(Math.round(curaAoAcertar * 100)).append('%');
		if (folegoRodada > 0)
			sb.append(" +").append(folegoRodada).append(" de fôlego na próxima rodada");
		if (interferencia > 0)
			sb.append(" próximo suporte −").append(interferencia).append(" de fôlego");
		if ("*".equals(bloqueiaEstado))
			sb.append(" barra o próximo estado");
		if (vazio() && ignoraReducao)
			sb.append(" ignora a próxima redução").append(ignoraAtr == null ? "" : " de " + ignoraAtr.sigla);
		sb.append(" · ").append(rodadas > 0 ? rodadas + (rodadas == 1 ? " rodada" : " rodadas")
				: permanente ? "até sair de campo" : acoes + (acoes == 1 ? " ação" : " ações"));
		return sb.toString();
	}
}
