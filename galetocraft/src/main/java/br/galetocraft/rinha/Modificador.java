package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Nomes;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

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
	/** De que golpe ou passiva ele veio: o id e o nome, já na língua da Rinha. */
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
	/** É da luta do chefe (o couro, a zanga, a nuvem): a plaquinha diz que vale, e nenhum golpe ou item o rouba, arranca ou vira. */
	boolean doChefe;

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

	/** Quanto a chance de acertar dos ataques do afetado muda, em % (−25 = um em quatro erra; Fumaça e Espelhos). */
	int precisao;

	// ---- só com a Mira ligada (desligada desde 03/12)
	int focoPressao;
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

	/** Tem alguma coisa que subiu ou desceu (atributo, dano, esquiva, mira)? */
	boolean viravel() {
		return !doChefe && (dano != 0 || recebido != 0 || esquiva != 0 || precisao != 0 || pct.values().stream().anyMatch(v -> v != 0));
	}

	/** Limão em Conserva: o que tinha subido desce, e o que tinha descido sobe. */
	void virar() {
		if (doChefe)
			return;
		dano = -dano;
		recebido = -recebido;
		esquiva = -esquiva;
		precisao = -precisao;
		pct.replaceAll((a, v) -> -v);
	}

	private static String sinal(int v) {
		return (v > 0 ? "+" : "−") + Math.abs(v);
	}

	private static long pct(double fracao) {
		return Math.round(fracao * 100);
	}

	/** Fim da chave dos textos que mudam com a categoria do golpe ("" = qualquer um). */
	private static String da(String categoria) {
		return categoria == null ? "" : "." + categoria;
	}

	/** O que ele faz agora, em pedaços curtos ("causa +50% de dano", "não recupera fôlego"). */
	List<String> partes(Lingua lingua) {
		final List<String> l = new ArrayList<>();
		for (Map.Entry<Atributo, Integer> a : pct.entrySet())
			l.add(Textos.em(lingua, "motor.parte.atributo", a.getKey().nome(lingua), sinal(a.getValue())));
		if (esquiva != 0)
			l.add(Textos.em(lingua, "motor.parte.esquiva", sinal(esquiva)));
		if (dano != 0)
			l.add(Textos.em(lingua, "motor.parte.causa" + da(danoCategoria), sinal(dano)));
		if (recebido != 0)
			l.add(Textos.em(lingua, "motor.parte.recebe" + da(recebidoCategoria), sinal(recebido)));
		if (duplica)
			l.add(Textos.em(lingua, "motor.parte.duplica"));
		if (recuoHp > 0)
			l.add(Textos.em(lingua, "motor.parte.recuo", pct(recuoHp)));
		if (curaAoAcertar > 0)
			l.add(Textos.em(lingua, "motor.parte.cura_ao_acertar", pct(curaAoAcertar)));
		if (espinhos > 0)
			l.add(Textos.em(lingua, "motor.parte.espinhos", pct(espinhos)));
		if (curaAoApanhar > 0)
			l.add(Textos.em(lingua, "motor.parte.cura_ao_apanhar", pct(curaAoApanhar)));
		if (tetoDano > 0)
			l.add(Textos.em(lingua, "motor.parte.teto", pct(tetoDano)));
		if (agePrimeiro)
			l.add(Textos.em(lingua, "motor.parte.primeiro"));
		if (ageDepois)
			l.add(Textos.em(lingua, "motor.parte.por_ultimo"));
		if (custo != 0)
			l.add(Textos.em(lingua, "motor.parte.custo_ataque", sinal(custo)));
		if (custoSuporte != 0)
			l.add(Textos.em(lingua, "motor.parte.custo_suporte", sinal(custoSuporte)));
		if (folegoRodada > 0)
			l.add(Textos.em(lingua, "motor.parte.folego_rodada", folegoRodada));
		if (semFolego)
			l.add(Textos.em(lingua, "motor.parte.sem_folego"));
		if (imuneEstado != null)
			l.add("*".equals(imuneEstado) ? Textos.em(lingua, "motor.parte.imune_estados")
					: Textos.em(lingua, "motor.parte.imune_estado", Nomes.estado(lingua, imuneEstado)));
		if (bloqueiaEstado != null)
			l.add(Textos.em(lingua, devolveEstado ? "motor.parte.devolve_estado" : "motor.parte.barra_estado"));
		if (imuneReducao)
			l.add(Textos.em(lingua, "motor.parte.imune_redutores"));
		if (curaRodada > 0)
			l.add(soSob == null ? Textos.em(lingua, "motor.parte.cura_rodada", pct(curaRodada))
					: Textos.em(lingua, "motor.parte.cura_rodada_sob", pct(curaRodada), Campo.nome(lingua, soSob)));
		if (drenoRodada > 0)
			l.add(Textos.em(lingua, "motor.parte.dreno", pct(drenoRodada)));
		if (semCura)
			l.add(Textos.em(lingua, "motor.parte.sem_cura"));
		if (travaGolpe != null)
			l.add(Textos.em(lingua, "motor.parte.nao_repete"));
		if (soAtaca)
			l.add(Textos.em(lingua, "motor.parte.so_ataca"));
		if (danoAtrasado > 0)
			l.add(Textos.em(lingua, "motor.parte.vai_perder", danoAtrasado));
		if (precisao < 0)
			l.add(Textos.em(lingua, "motor.parte.erra", -precisao));
		if (precisao > 0)
			l.add(Textos.em(lingua, "motor.parte.mira_certeira"));
		if (semGuarda)
			l.add(Textos.em(lingua, "motor.parte.sem_guarda"));
		if (focoPrecisao)
			l.add(Textos.em(lingua, "motor.parte.mira_certeira"));
		if (focoPressao > 0)
			l.add(Textos.em(lingua, "motor.parte.pressao", focoPressao));
		return l;
	}

	/** "2 ataques", "1 golpe", "3 rodadas" ou "até sair de campo". */
	String duracao(Lingua lingua) {
		return ataques > 0 ? Textos.em(lingua, ataques == 1 ? "motor.dura.ataque" : "motor.dura.ataques", ataques)
				: recebidos > 0 ? Textos.em(lingua, recebidos == 1 ? "motor.dura.golpe" : "motor.dura.golpes", recebidos)
						: suportes > 0 ? Textos.em(lingua, suportes == 1 ? "motor.dura.suporte" : "motor.dura.suportes", suportes)
								: rodadas > 0 ? porRodadas(lingua, rodadas) : Textos.em(lingua, "motor.dura.em_campo");
	}

	/** "1 rodada", "3 rodadas". */
	static String porRodadas(Lingua lingua, int n) {
		return Textos.em(lingua, n == 1 ? "motor.dura.rodada" : "motor.dura.rodadas", n);
	}

	/** Linha da lista de efeitos ativos: "Véu de Maré: recebe −25% de dano mágico · até sair de campo". */
	String texto(Lingua lingua) {
		return nome + ": " + String.join(", ", partes(lingua)) + " · " + duracao(lingua);
	}
}
