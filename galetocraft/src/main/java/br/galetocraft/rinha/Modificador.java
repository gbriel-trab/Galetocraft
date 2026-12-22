package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Nomes;

import com.google.gson.JsonObject;

/**
 * Bônus ou redutor deixado por um golpe. Reusar o mesmo golpe renova (não acumula); efeitos de golpes diferentes somam,
 * até o teto de {@link Combatente}.
 * <p>
 * Revisão de 22/12/2026: o que mexe em dano é sempre em <b>% de dano</b> (nunca em % de atributo) e a duração conta o que o
 * jogador vê acontecer: os próximos {@link #ataques} do afetado, os próximos golpes {@link #recebidos} por ele, ou
 * {@link #rodadas}. Sem contagem nenhuma, vale até sair de campo.
 */
final class Modificador {
	final String fonte, nome;

	// ---- duração (tudo zero = até sair de campo)
	/** Próximos ataques do afetado em que vale. */
	int ataques;
	/** Próximos golpes recebidos pelo afetado em que vale (da categoria {@link #recebidoCategoria}, se houver). */
	int recebidos;
	/** Próximos golpes de suporte do afetado em que vale. */
	int suportes;
	/** Rodadas, além da rodada em que foi criado; o que age no fim da rodada já conta nela ({@link #porRodada}). */
	int rodadas;
	boolean recemCriado;

	// ---- dano
	/** % no dano dos ataques do afetado (+50 = +50%; −25 = causam 25% menos); só da categoria, se houver. */
	int dano;
	String danoCategoria;
	/** % no dano que o afetado recebe; só da categoria, se houver ("fisico", "magico"). */
	int recebido;
	String recebidoCategoria;
	/** O ataque acerta mais uma vez, com metade do dano (Descarga Sináptica). */
	boolean duplica;
	/** Depois de cada ataque que acerta, o afetado perde esta fração do Vigor (Coração de Duas Chamas). */
	double recuoHp;
	/** O próximo ataque que acertar cura esta fração do Vigor (Pacto da Retomada). */
	double curaAoAcertar;
	/** Quem bate no afetado perde esta fração do Vigor (Armadura de Brasa). */
	double espinhos;
	/** O afetado recupera esta fração do Vigor depois de cada golpe recebido (Refúgio do Manto). */
	double curaAoApanhar;
	/** Nenhum golpe tira mais que esta fração do Vigor do afetado (Fivelas de Reserva); 0 = sem limite. */
	double tetoDano;

	// ---- ritmo
	/** Variação em % por atributo; nos golpes de hoje, só a Agilidade. */
	final Map<Atributo, Integer> pct = new EnumMap<>(Atributo.class);
	/** Pontos percentuais extras de esquiva, e o que cada esquiva dá (Corrente de Evasão). */
	int esquiva;
	JsonObject aoEsquivar;
	boolean agePrimeiro, ageDepois;

	// ---- fôlego
	/** Fôlego a mais (ou a menos, se negativo) em cada ataque / em cada suporte do afetado. */
	int custo, custoSuporte;
	/** Fôlego a mais no começo de cada rodada (Bobina de Reserva). */
	int folegoRodada;
	/** Não recupera o fôlego do fim da rodada (Arco de Interferência). */
	boolean semFolego;

	// ---- estados, cura e travas
	/** Imune a estados negativos: "*" = todos, ou só um ("Queimadura"); null = não. */
	String imuneEstado;
	/** Barra a próxima tentativa deste estado ("*" = qualquer) e, com {@link #devolveEstado}, manda de volta. */
	String bloqueiaEstado;
	boolean devolveEstado;
	/** Ignora todo redutor novo enquanto durar (Seiva de Ferro). */
	boolean imuneReducao;
	/** Fim de rodada: cura esta fração do Vigor (Elo Regenerativo), só sob este campo, se houver (Coroa de Aguaceiro). */
	double curaRodada;
	String soSob;
	/** Fim de rodada: perde esta fração do Vigor; {@code drenoPara}, se houver, recupera o mesmo (Raízes na Espora). */
	double drenoRodada;
	Combatente drenoPara;
	/** Não recupera Vigor de jeito nenhum (Selo Antissutura). */
	boolean semCura;
	/** Não pode usar este golpe (Silêncio do Selo) / só pode usar ataques (Cocoricó Desafiador). */
	String travaGolpe;
	boolean soAtaca;
	/** Dano guardado que cai quando a contagem de rodadas acaba (Pena de Eco). */
	int danoAtrasado;

	// ---- só com a Mira ligada (desligada desde 03/12)
	int precisao, focoPressao;
	boolean semGuarda, focoPrecisao;

	Modificador(String fonte, String nome) {
		this.fonte = fonte;
		this.nome = nome;
	}

	boolean permanente() {
		return ataques == 0 && recebidos == 0 && suportes == 0 && rodadas == 0;
	}

	/** Age no fim da rodada em que foi criado (cura, dreno, fôlego): essa rodada já conta. */
	boolean porRodada() {
		return curaRodada > 0 || drenoRodada > 0 || folegoRodada > 0;
	}

	/** Tem alguma parte que atrapalha o afetado. */
	boolean reducao() {
		return pct.values().stream().anyMatch(v -> v < 0) || dano < 0 || recebido > 0 || drenoRodada > 0 || custo > 0
				|| semFolego || semCura || travaGolpe != null || soAtaca || ageDepois || danoAtrasado > 0 || precisao < 0 || semGuarda;
	}

	/** Tem alguma parte que ajuda o afetado. */
	boolean bonus() {
		return pct.values().stream().anyMatch(v -> v > 0) || esquiva > 0 || dano > 0 || recebido < 0 || duplica || espinhos > 0
				|| curaAoApanhar > 0 || tetoDano > 0 || agePrimeiro || custo < 0 || custoSuporte < 0 || folegoRodada > 0
				|| imuneEstado != null || bloqueiaEstado != null || imuneReducao || curaRodada > 0 || curaAoAcertar > 0
				|| focoPrecisao || focoPressao > 0;
	}

	/** Bônus de defesa: some com Quebra-Forja, Cipó Descascador e não vale contra a Lança de Obsidiana. */
	boolean defende() {
		return recebido < 0 || tetoDano > 0 || pct.getOrDefault(Atributo.DEFESA_FISICA, 0) > 0
				|| pct.getOrDefault(Atributo.DEFESA_MAGICA, 0) > 0;
	}

	private static String sinal(int v) {
		return (v > 0 ? "+" : "−") + Math.abs(v);
	}

	private static String pct(double fracao) {
		return Math.round(fracao * 100) + "%";
	}

	private static String categoria(String c) {
		return "fisico".equals(c) ? " físico" : "magico".equals(c) ? " mágico" : "";
	}

	/** O que ele faz agora, em pedaços curtos ("causa +50% de dano", "não recupera fôlego"). */
	List<String> partes() {
		final List<String> l = new ArrayList<>();
		for (Map.Entry<Atributo, Integer> a : pct.entrySet())
			l.add(MotorSuporte.nomeAtributo(a.getKey()) + " " + sinal(a.getValue()) + "%");
		if (esquiva != 0)
			l.add("esquiva " + sinal(esquiva) + "%");
		if (dano != 0)
			l.add("causa " + sinal(dano) + "% de dano" + categoria(danoCategoria));
		if (recebido != 0)
			l.add("recebe " + sinal(recebido) + "% de dano" + categoria(recebidoCategoria));
		if (duplica)
			l.add("acerta mais 1 vez");
		if (recuoHp > 0)
			l.add("perde " + pct(recuoHp) + " do Vigor ao bater");
		if (curaAoAcertar > 0)
			l.add("o próximo acerto cura " + pct(curaAoAcertar));
		if (espinhos > 0)
			l.add("quem bate perde " + pct(espinhos) + " do Vigor");
		if (curaAoApanhar > 0)
			l.add("recupera " + pct(curaAoApanhar) + " a cada golpe recebido");
		if (tetoDano > 0)
			l.add("no máximo " + pct(tetoDano) + " do Vigor por golpe");
		if (agePrimeiro)
			l.add("age primeiro");
		if (ageDepois)
			l.add("age por último");
		if (custo != 0)
			l.add("ataque " + sinal(custo) + " de fôlego");
		if (custoSuporte != 0)
			l.add("suporte " + sinal(custoSuporte) + " de fôlego");
		if (folegoRodada > 0)
			l.add("+" + folegoRodada + " de fôlego por rodada");
		if (semFolego)
			l.add("não recupera fôlego");
		if (imuneEstado != null)
			l.add("imune a " + ("*".equals(imuneEstado) ? "estados negativos" : Nomes.estado(imuneEstado)));
		if (bloqueiaEstado != null)
			l.add((devolveEstado ? "devolve" : "barra") + " o próximo estado negativo");
		if (imuneReducao)
			l.add("imune a redutores");
		if (curaRodada > 0)
			l.add("recupera " + pct(curaRodada) + " do Vigor por rodada" + (soSob != null ? " (" + Campo.nome(soSob) + ")" : ""));
		if (drenoRodada > 0)
			l.add("perde " + pct(drenoRodada) + " do Vigor por rodada");
		if (semCura)
			l.add("não recupera Vigor");
		if (travaGolpe != null)
			l.add("não repete o último golpe");
		if (soAtaca)
			l.add("só pode atacar");
		if (danoAtrasado > 0)
			l.add("vai perder " + danoAtrasado + " de Vigor");
		if (precisao != 0)
			l.add("mira " + sinal(precisao) + "%");
		if (semGuarda)
			l.add("sem Guarda");
		if (focoPrecisao)
			l.add("mira certeira");
		if (focoPressao > 0)
			l.add("+" + focoPressao + " de pressão");
		return l;
	}

	/** "2 ataques", "1 golpe", "3 rodadas" ou "até sair de campo". */
	String duracao() {
		return ataques > 0 ? ataques + (ataques == 1 ? " ataque" : " ataques")
				: recebidos > 0 ? recebidos + (recebidos == 1 ? " golpe" : " golpes")
						: suportes > 0 ? suportes + (suportes == 1 ? " suporte" : " suportes")
								: rodadas > 0 ? rodadas + (rodadas == 1 ? " rodada" : " rodadas") : "até sair de campo";
	}

	/** Linha da lista de efeitos ativos: "Véu de Maré: recebe −25% de dano mágico · até sair de campo". */
	String texto() {
		return nome + ": " + String.join(", ", partes()) + " · " + duracao();
	}
}
