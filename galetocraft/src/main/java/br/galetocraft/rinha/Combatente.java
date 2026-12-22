package br.galetocraft.rinha;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.galo.Individuo;

/** Um galeto dentro da Rinha: HP, energia, estado negativo, bônus e redutores temporários. */
final class Combatente {
	final Especie especie;
	final Individuo individuo;
	/** null para o selvagem. */
	final EquipeTreinador.Guardado guardado;
	/**
	 * Golpes equipados: Concentração fixa + os 4 escolhidos na tela de golpes (ou, sem escolha, os 4 de nível mais
	 * alto que ele já aprendeu pela grade oficial v1261). Espécie sem grade no banco usa os 5 originais.
	 */
	final List<Golpe> golpes;
	final int hpMax;
	int hp;
	int energia = Regras.ENERGIA_MAX;
	boolean entrouEmCampo;

	/** Estado negativo persistente (no máximo 1): "Queimadura", "Envenenamento", "Afogamento"; null = nenhum. */
	String estado;
	/** Quantas vezes o veneno já causou dano (10% → 20% → 30% a cada duas ocorrências). */
	int ocorrenciasVeneno;
	/** Chama Reencarnada (Pirococó): renasce uma vez por Rinha. */
	boolean renasceu;
	/** Bônus de Ataque Mágico da Chama Reencarnada: ações restantes. */
	int bonusAtmAcoes;
	/** Jardim da Discórdia: ações restantes de cada acúmulo (−20% AtF e AtM cada, até 3). */
	final List<Integer> discordia = new ArrayList<>();

	// ---- golpes de suporte e campo ----
	/** O clima e o santuário da Rinha (o mesmo objeto para todos os combatentes; null fora de uma Rinha). */
	Campo campo;
	/** Bônus e redutores de atributo dos golpes de suporte. */
	final List<Modificador> mods = new ArrayList<>();
	/** Proteções contra o próximo golpe recebido. */
	final List<Protecao> protecoes = new ArrayList<>();
	/** Ruído Branco: a próxima ação ofensiva causa menos dano (%), por até N rodadas. */
	int enfraquecido, enfraquecidoRodadas;
	/** Categoria do último golpe executado ("fisico", "magico", "suporte"...), para Rugido de Sufoco. */
	String ultimaCategoria;
	/** Prisão das Areias: oportunidades de ação em que não pode trocar por vontade própria. */
	int presoAcoes;
	/** "Desde a última ação": sofreu dano de estado, de armadilha, esquivou de um golpe. */
	boolean sofreuDanoEstado, sofreuDanoArmadilha, esquivouDesdeAcao;
	/** Entrou em campo por troca voluntária nesta rodada. */
	boolean entrouPorTroca;
	/** Recebeu cura desde a última ação (Gota Disparada, Estalo das Brânquias). */
	boolean curadoDesdeAcao;
	/** Curou um aliado da reserva na última ação (Espiral de Clorofila); "pendente" vale a partir da ação seguinte. */
	boolean curouReserva, curouReservaPendente;
	/** Levou dano direto de um golpe desde a última ação própria (Costura Tectônica). */
	boolean atingidoDesdeAcao;
	/** Dançarino dos Ventos (Cocórion): depois de se esquivar, o próximo golpe físico que acertar causa +20%. */
	boolean bonusDanca;
	// ---- passivas e golpes de #019 a #024 (Especiais) ----
	/** Escudo que absorve dano direto e as rodadas que ele dura (0 rodadas = até quebrar). */
	int escudo, escudoRodadas;
	/** Fôlego a mais no próximo golpe ofensivo (Circuito Travado, Contracanto Abissal). */
	int custoExtra, custoExtraRodadas;
	/** Marcas deixadas pelo adversário → rodadas que faltam. */
	final java.util.Map<String, Integer> marcas = new java.util.LinkedHashMap<>();
	/** Sirenocó: notas da melodia aberta (D, R, M), melodias já feitas, Crescendo (rodadas) e Grande Finale (1 = pronto, 2 = usado). */
	String partitura = "";
	final java.util.Set<String> melodias = new java.util.HashSet<>();
	int crescendo, grandeFinale;
	boolean usouEco, finaleNaAcao;
	/** Quetzalcocó: usos da Ascensão do Nexo. Wukocó: quantas vezes o bastão cresceu (0 a 4). */
	int ascensao, bastao;
	/** Uma vez por Rinha: Juramento da Fênix, Último Remendo e a Ventania do Quetzalcocó. */
	boolean juramentoUsado, remendoUsado, ventaniaInvocada;
	// ---- passivas de #006 a #018 (Passivas) ----
	/** Já entrou em campo nesta Rinha; Carga Termoelétrica do Faíscocó; já tentou bloquear nesta rodada (Taturico). */
	boolean jaEntrou, cargaTermo, tentouBloqueio;
	/** Axococó: Vigor guardado para a próxima ação. Vagaló: pulsos (0 a 2). */
	int reservaCura, pulsos;
	/** Torcida: este golpe está embalado (+50%, age primeiro, sem esquiva). */
	boolean embalado;
	/** Valor da torcida do lado deste galeto na ação atual (−1 = o lado não tem torcida, como o indomado). */
	int torcida = -1;
	/** Soma máxima dos bônus e redutores de suporte num mesmo atributo (provisório: o banco não define o teto). */
	static final int TETO_BONUS = 100, PISO_REDUCAO = -60;
	/** Teto e piso do "% de dano" dos golpes (balanceamento de 29/11): causado −60..+100; recebido −60..+50. */
	static final int TETO_DANO = 100, PISO_DANO = -60, TETO_RECEBIDO = 50, PISO_RECEBIDO = -60, PISO_PRECISAO = -60;

	// ---- Mira Anatômica V1.5 ----
	/** Pressão de cada região (0..100), na ordem de {@link Regiao}. */
	final int[] pressao = new int[Regiao.values().length];
	/** Região rompida (−1 = nenhuma), oportunidades restantes e se o golpe final (+25%) ainda está disponível. */
	int rompida = -1, rupturaRestante;
	boolean finalizador;
	/** Leitura Perfeita: +8 de pressão no próximo ataque com dano. */
	boolean bonusLeitura;
	/** Levou acerto nesta rodada (sem acerto, a pressão decai 10). */
	boolean acertadoNaRodada;
	/** Guarda escolhida para a rodada (−1 = neutra). */
	int guarda = -1;

	Combatente(Especie especie, Individuo individuo, EquipeTreinador.Guardado guardado) {
		this(especie, individuo, guardado, null);
	}

	/**
	 * Com {@code demonstracao}: galeto de um Mestre num treino (Competência Didática oficial): ele demonstra o golpe
	 * escolhido pelo jogador só nesta batalha, no lugar do último dos 5 espaços (a Concentração fica).
	 */
	Combatente(Especie especie, Individuo individuo, EquipeTreinador.Guardado guardado, Golpe demonstracao) {
		this.especie = especie;
		this.individuo = individuo;
		this.guardado = guardado;
		final List<Golpe> daGrade = br.galetocraft.dados.Aprendizado.get().equipados(especie.numero(), individuo.nivel(),
				individuo.golpesEscolhidos(), individuo.golpesDeMestre());
		final List<Golpe> base = !daGrade.isEmpty() ? daGrade
				: DadosGaletocraft.get().golpes(especie.numero()).stream().filter(Golpe::original).limit(5).toList();
		if (demonstracao == null || base.stream().anyMatch(g -> g.id().equals(demonstracao.id())))
			this.golpes = base;
		else {
			final List<Golpe> l = new ArrayList<>(base);
			if (l.size() >= 5)
				l.remove(l.size() - 1);
			l.add(demonstracao);
			this.golpes = List.copyOf(l);
		}
		this.hpMax = individuo.atributo(especie, Atributo.HP);
		this.hp = hpMax;
	}

	/** Atributo base pelo nível, sem modificadores. */
	int atr(Atributo a) {
		return individuo.atributo(especie, a);
	}

	/**
	 * Atributo com Queimadura (−20% ataques), Chama Reencarnada (+20% AtM), Jardim da Discórdia (−20% por acúmulo),
	 * bônus e redutores dos golpes de suporte e o bônus de defesa do clima.
	 */
	int atrEfetivo(Atributo a) {
		return atrEfetivo(a, 0);
	}

	/**
	 * Atributo efetivo ignorando esta fração dos bônus temporários positivos (Lança de Obsidiana ignora 20% dos bônus
	 * de Defesa Física do alvo).
	 */
	int atrEfetivo(Atributo a, double ignoraBonus) {
		double v = atr(a);
		final boolean ataque = a == Atributo.ATAQUE_FISICO || a == Atributo.ATAQUE_MAGICO;
		if (ataque && "Queimadura".equals(estado))
			v *= 1 - br.galetocraft.dados.Regras.QUEIMADURA_ATAQUES;
		if (a == Atributo.ATAQUE_MAGICO && bonusAtmAcoes > 0)
			v *= 1.2;
		if (ataque && !discordia.isEmpty())
			v *= Math.max(0.4, 1 - 0.2 * discordia.size());
		// golpes de suporte: os de fontes diferentes somam (o mesmo golpe renova, não acumula)
		double soma = 0;
		for (Modificador m : mods) {
			final int p = m.pct.getOrDefault(a, 0);
			soma += p > 0 ? p * (1 - ignoraBonus) : p;
		}
		if (soma != 0)
			v *= 1 + Math.max(PISO_REDUCAO, Math.min(TETO_BONUS, soma)) / 100.0;
		// campo: Ventania dá +10% DfM aos galetos de Ar; Tempestade de Areia, +10% DfF aos de Terra
		if (campo != null)
			v *= 1 + campo.bonusAtributo(especie, a);
		v *= Especiais.fatorAtributo(this, a);
		final Regiao r = Regiao.de(rompida);
		if (r != null)
			for (Atributo af : r.afetados)
				if (af == a)
					v *= 1 + r.deltaRuptura;
		// Choque (Paralisia): Agilidade × 0,75 (combat_rules.paralisia.velocidade_reducao_fracao)
		if (a == Atributo.VELOCIDADE && "Paralisia".equals(estado))
			v *= 1 - Regras.PARALISIA_VELOCIDADE;
		return (int) Math.max(1, Math.round(v));
	}

	/** Fim de uma ação própria: consome as durações contadas em ações. */
	void contarAcao() {
		if (bonusAtmAcoes > 0)
			bonusAtmAcoes--;
		if (presoAcoes > 0)
			presoAcoes--;
		sofreuDanoEstado = false;
		sofreuDanoArmadilha = false;
		esquivouDesdeAcao = false;
		curadoDesdeAcao = false;
		atingidoDesdeAcao = false;
		curouReserva = curouReservaPendente;
		curouReservaPendente = false;
		discordia.replaceAll(n -> n - 1);
		discordia.removeIf(n -> n <= 0);
		mods.removeIf(m -> {
			if (m.recemCriado) {
				m.recemCriado = false;
				return false;
			}
			return !m.permanente && m.rodadas <= 0 && --m.acoes <= 0;
		});
		protecoes.removeIf(p -> {
			if (p.expiraAcoes <= 0)
				return false;
			if (p.recemCriado) {
				p.recemCriado = false;
				return false;
			}
			return --p.expiraAcoes <= 0;
		});
	}

	/**
	 * Aplica um bônus ou redutor; o do mesmo golpe é renovado. Devolve false se a redução foi ignorada (Seiva de
	 * Ferro no Santuário das Raízes ignora a primeira).
	 */
	boolean aplicarMod(Modificador novo) {
		// Seiva de Ferro: imune a redutores (só os que são só redução; o próprio custo de um bônus passa)
		if (novo.reducao() && !novo.bonus() && mods.stream().anyMatch(m -> m.imuneReducao))
			return false;
		if (novo.reducao())
			for (Modificador m : mods)
				if (m.ignoraReducao && (m.ignoraAtr == null || novo.pct.getOrDefault(m.ignoraAtr, 0) < 0)) {
					m.ignoraReducao = false;
					return false;
				}
		mods.removeIf(m -> m.fonte.equals(novo.fonte));
		mods.add(novo);
		return true;
	}

	/** A proteção que vale contra um golpe físico ou mágico (a mais antiga primeiro), ou null. */
	Protecao protecaoPara(boolean golpeFisico) {
		return protecaoPara(golpeFisico, null);
	}

	/** Idem, contando as que só valem para um elemento (Captador de Faíscas). */
	Protecao protecaoPara(boolean golpeFisico, String elemento) {
		for (Protecao p : protecoes)
			if (!p.soReacao() && p.cobre(golpeFisico, elemento))
				return p;
		return null;
	}

	/** As reações armadas que este golpe dispara, já gastas (Ímã de Retenção, Polaridade de Retorno, Maré da Consciência). */
	List<Protecao> gastarReacoes(boolean golpeFisico, String elemento) {
		final List<Protecao> l = new ArrayList<>();
		for (Protecao p : protecoes)
			if (p.soReacao() && p.cobre(golpeFisico, elemento) && (p.energiaSob == null || campo != null && campo.ativo(p.energiaSob)))
				l.add(p);
		protecoes.removeAll(l);
		return l;
	}

	/** Pontos percentuais de esquiva somados pelos golpes de suporte. */
	int esquivaExtra() {
		int s = 0;
		for (Modificador m : mods)
			s += m.esquiva;
		return s;
	}

	/** % no dano dos golpes deste galeto (bônus e redutores de dano dos golpes), com teto e piso. */
	int danoCausado() {
		int s = 0;
		for (Modificador m : mods)
			s += m.dano;
		return Math.max(PISO_DANO, Math.min(TETO_DANO, s));
	}

	/** % no dano que este galeto recebe de um golpe físico ou mágico. */
	int danoRecebido(boolean fisico) {
		int s = 0;
		for (Modificador m : mods)
			if (m.recebidoCategoria == null || m.recebidoCategoria.equals(fisico ? "fisico" : "magico"))
				s += m.recebido;
		return Math.max(PISO_RECEBIDO, Math.min(TETO_RECEBIDO, s));
	}

	/** Pontos percentuais na precisão da Mira (Neblina de Contrafoco, Sopro de Cinzas). */
	int precisaoExtra() {
		int s = 0;
		for (Modificador m : mods)
			s += m.precisao;
		return Math.max(PISO_PRECISAO, s);
	}

	boolean semGuarda() {
		return mods.stream().anyMatch(m -> m.semGuarda);
	}

	boolean focoPrecisao() {
		return mods.stream().anyMatch(m -> m.focoPrecisao);
	}

	int focoPressao() {
		int s = 0;
		for (Modificador m : mods)
			s += m.focoPressao;
		return s;
	}

	/** Imune a este estado agora (Redoma de Orvalho: todos; Manto da Fornalha: Chamusca)? Devolve o efeito, ou null. */
	Modificador imuneA(String estado) {
		for (Modificador m : mods)
			if (m.imuneEstado != null && ("*".equals(m.imuneEstado) || m.imuneEstado.equals(estado)))
				return m;
		return null;
	}

	/** Gasta a carga do próximo golpe desta categoria (Fúria da Bigorna, Foco Centelhante): devolve o % e tira o efeito. */
	int gastarCarga(boolean fisico) {
		for (Modificador m : mods)
			if (m.carga > 0 && (m.cargaCategoria == null || m.cargaCategoria.equals(fisico ? "fisico" : "magico"))) {
				mods.remove(m);
				return m.carga;
			}
		return 0;
	}

	/** Ao sair de campo, bônus e redutores temporários somem (modificadores_temporarios). */
	void sairDeCampo() {
		bonusAtmAcoes = 0;
		discordia.clear();
		mods.clear();
		protecoes.clear();
		Especiais.sairDeCampo(this);
		Passivas.sairDeCampo(this);
		enfraquecido = 0;
		enfraquecidoRodadas = 0;
		presoAcoes = 0;
		bonusDanca = false;
		embalado = false;
		// troca: mantém metade da pressão e perde a ruptura e o golpe final
		for (int i = 0; i < pressao.length; i++)
			pressao[i] = (int) Math.floor(pressao[i] * Regiao.PRESSAO_MANTIDA_NA_TROCA);
		if (rompida >= 0)
			pressao[rompida] = 0;
		rompida = -1;
		rupturaRestante = 0;
		finalizador = false;
		bonusLeitura = false;
		guarda = -1;
	}

	boolean vivo() {
		return hp > 0;
	}

	boolean podeUsar(Golpe g) {
		return custo(g) <= energia;
	}

	/** Fôlego que o golpe gasta agora (Circuito Travado e Contracanto Abissal encarecem o próximo ataque). */
	int custo(Golpe g) {
		final int base = g.energia() == null ? 0 : g.energia();
		if (!Rinha.ofensivo(g))
			return base;
		int menos = 0;
		for (Modificador m : mods)
			if (desconta(m, g))
				menos += m.desconto;
		return Math.max(0, base + custoExtra - menos);
	}

	private static boolean desconta(Modificador m, Golpe g) {
		return m.desconto > 0 && (m.descontoCategoria == null || m.descontoCategoria.equals(g.categoria()));
	}

	/** O ataque saiu: o fôlego a mais e os descontos valiam só para ele. */
	void gastarCusto(Golpe g) {
		if (!Rinha.ofensivo(g))
			return;
		custoExtra = custoExtraRodadas = 0;
		for (Modificador m : new ArrayList<>(mods))
			if (desconta(m, g)) {
				m.desconto = 0;
				if (m.vazio())
					mods.remove(m);
			}
	}

	/** Cura do próximo ataque que acertar (Pacto da Retomada): devolve a fração e gasta o efeito. */
	double gastarCuraAoAcertar() {
		double f = 0;
		for (Modificador m : new ArrayList<>(mods))
			if (m.curaAoAcertar > 0) {
				f = Math.max(f, m.curaAoAcertar);
				m.curaAoAcertar = 0;
				if (m.vazio())
					mods.remove(m);
			}
		return f;
	}

	/** Bobina de Reserva: o fôlego guardado para o começo desta rodada. */
	int gastarFolegoRodada() {
		int q = 0;
		for (Modificador m : new ArrayList<>(mods))
			if (m.folegoRodada > 0) {
				q += m.folegoRodada;
				mods.remove(m);
			}
		return q;
	}

	void ganharEnergia(int quanto) {
		energia = Math.max(0, Math.min(Regras.ENERGIA_MAX, energia + quanto));
	}

	int curar(int quanto) {
		final int antes = hp;
		hp = Math.min(hpMax, hp + Math.max(0, Especiais.curaRecebida(this, quanto)));
		if (quanto > 0)
			marcas.remove(Especiais.ANTISSUTURA); // vale para uma cura só
		if (hp > antes)
			curadoDesdeAcao = true;
		return hp - antes;
	}

	String nome() {
		return especie.nome();
	}

	String id() {
		return especie.id();
	}

	/** Efeitos ativos para mostrar na tela ("Ataque Mágico +20% · 2 ações"...). */
	List<String> efeitosAtivos() {
		final List<String> l = new ArrayList<>();
		if (bonusAtmAcoes > 0)
			l.add("AtM +20% · " + bonusAtmAcoes + (bonusAtmAcoes == 1 ? " ação" : " ações"));
		if (!discordia.isEmpty())
			l.add("Discórdia ×" + discordia.size());
		for (Modificador m : mods)
			l.add(m.texto());
		for (Protecao p : protecoes)
			l.add(p.texto());
		Especiais.efeitosAtivos(this, l);
		Passivas.efeitosAtivos(this, l);
		if (enfraquecido > 0)
			l.add("Próximo ataque −" + enfraquecido + "% de dano");
		if (presoAcoes > 0)
			l.add("Preso nas areias: não troca · " + presoAcoes + (presoAcoes == 1 ? " ação" : " ações"));
		if (bonusLeitura)
			l.add("Leitura Perfeita");
		if (bonusDanca)
			l.add("Dançarino dos Ventos: próximo golpe físico +20%");
		return l;
	}

	static boolean concentracao(Golpe g) {
		return "concentracao".equals(g.id()) || "Concentração".equalsIgnoreCase(g.nome());
	}
}
