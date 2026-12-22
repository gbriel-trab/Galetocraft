package br.galetocraft.dados;

/**
 * Fórmulas oficiais do banco vigente, em funções puras (testáveis sem abrir o jogo).
 * Cada método cita a regra de origem. Onde o banco ainda marca pendência, a escolha provisória está comentada.
 */
public final class Regras {
	public static final int NIVEL_MINIMO = 1;
	public static final int NIVEL_MAXIMO = 100;

	private Regras() {}

	public static int limitarNivel(int nivel) {
		return Math.max(NIVEL_MINIMO, Math.min(NIVEL_MAXIMO, nivel));
	}

	// ------------------------------------------------------------------ equilíbrio (21/11/2026, pedido do dono)
	// O dano oficial depende só da razão ataque/defesa; com o HP seguindo a curva (25% no nível 1) quase todo golpe
	// derrubava de uma vez. Ajuste: HP com mais corpo e dano que cresce com o nível do atacante (fator 1 no nível 50,
	// então a fórmula oficial fica idêntica na referência). Mesmo nível dos dois lados = a luta dura o mesmo em
	// qualquer nível (~3 rodadas no espelho), e a Mira anatômica expõe no 1º acerto e rompe no 2º.

	/**
	 * HP = (1,1 × (HP da ficha + bônus) + 20) × fator(L) + 10. Escolhido por duelos simulados entre os iniciais
	 * (ferramentas/simular_duelos.py, 21/11): duelo ofensivo ~2,5 rodadas, espelho ~3, tanque × ofensivo ~2,4,
	 * selvagens ~2–3; golpe forte no espelho ≈ 53% do HP (2 acertos). Sem "esponjas de dano".
	 */
	public static final double HP_MULTIPLICADOR = 1.1, HP_CONSTANTE = 20, HP_FIXO = 10;
	/** Cada ponto de Sangue (1..40) soma 0,5 ao valor da ficha (até +20); a Têmpera soma 0,5 × √Têmpera (combat_rules). */
	public static final double PESO_SANGUE = 0.5, PESO_TEMPERA = 0.5;

	/** Fator da curva de nível R5.4: 1/4 no nível 1, 1 no 50, 3/2 no 100. */
	public static double fatorNivel(DadosGaletocraft dados, int nivel) {
		return dados.fatorNumerador(nivel) / (double) dados.fatorDenominador(nivel);
	}

	/** Atributo sem Sangue nem Têmpera (referência da ficha). */
	public static int atributo(DadosGaletocraft dados, Especie especie, Atributo atributo, int nivel) {
		return atributo(dados, especie, atributo, nivel, 0, 0);
	}

	/**
	 * Atributo no nível L: (ficha + 0,5·Sangue + 0,5·√Têmpera) × fator(L), com piso e mínimo 1 (curva R5.4).
	 * O HP usa a fórmula de equilíbrio: (1,1 × valor + 20) × fator(L) + 10, arredondado.
	 */
	public static int atributo(DadosGaletocraft dados, Especie especie, Atributo atributo, int nivel, int sangue, int tempera) {
		final double base = especie.base(atributo) + PESO_SANGUE * Math.max(0, sangue) + PESO_TEMPERA * Math.sqrt(Math.max(0, tempera));
		final double f = fatorNivel(dados, nivel);
		if (atributo == Atributo.HP)
			return (int) Math.max(1, Math.round((HP_MULTIPLICADOR * base + HP_CONSTANTE) * f + HP_FIXO));
		return (int) Math.max(1, Math.floor(base * f + 1e-9));
	}

	/**
	 * Multiplicador elemental de um golpe contra o defensor (Tipagem Dupla V1, 13/11/2026):
	 * multiplica os fatores 0,5/1/2 de cada elemento do alvo uma única vez (4× só se ambos forem fracos).
	 * Golpe Neutro ou sem elemento = 1×. O #023 recebe a eficácia final fixada pela norma do Nexo.
	 */
	public static double multiplicadorElemental(DadosGaletocraft dados, Elemento ataque, Especie defensor) {
		if (ataque == null || ataque == Elemento.NEUTRO)
			return 1.0;
		if (defensor.elementos().size() > 2) {
			final Double fixo = dados.eficaciaQuetzalcoco(ataque);
			if (fixo != null)
				return fixo;
		}
		double m = 1.0;
		for (Elemento e : defensor.elementos())
			m *= dados.multiplicador(ataque, e);
		return m;
	}

	/** dano_basico = max(1, ceil(1.2 × poder × ataque / (ataque + 1.5 × defesa))) (combat_rules, referência nível 50). */
	public static int danoBasico(int poder, int ataque, int defesa) {
		return danoBasico(poder, ataque, defesa, 1.0);
	}

	/**
	 * Dano com o fator de nível do atacante (fator(L) da curva: 1 no nível 50). O HP também cresce com fator(L),
	 * então a duração da luta entre galetos do mesmo nível não muda; subir de nível aumenta o dano e o HP.
	 */
	public static int danoBasico(int poder, int ataque, int defesa, double fatorNivelAtacante) {
		return (int) Math.max(1, Math.ceil(1.2 * poder * ataque / (ataque + 1.5 * defesa) * fatorNivelAtacante - 1e-9));
	}

	/** Queimadura: ~8% (1/12) do HP máximo por rodada e −20% nos ataques (o dano por rodada subiu de 5% em 21/11). */
	public static final double QUEIMADURA_POR_RODADA = 1.0 / 12, QUEIMADURA_ATAQUES = 0.2;
	/** Tontura: 30% de chance de se atrapalhar (golpe falha; ofensivo machuca o usuário com 50% do dano). */
	public static final double TONTURA_CHANCE = 0.3, TONTURA_AUTODANO = 0.5;
	/** Paralisia: 20% de chance de perder a ação (sem gastar energia); facilita a captura (S = 1,25). */
	public static final double PARALISIA_CHANCE = 0.2, PARALISIA_CAPTURA = 1.25;
	/**
	 * Mira anatômica (regra "mira" V1.5): DESLIGADA em 03/12/2026. Medida em ferramentas/medir_mira.py, ela não decidia
	 * lutas curtas (a melhor estratégia era sempre o Tronco) e virou um clique a mais por ataque; no lugar entrou a
	 * Torcida do Terreiro (rinha/Torcida). O código continua (regiões, pressão, ruptura, Guarda, Pena de Ritmo): ligar
	 * de novo é trocar para true.
	 */
	public static final boolean MIRA_ATIVA = false;

	/** Paralisia: Agilidade × 0,75 enquanto durar (combat_rules.paralisia.velocidade_reducao_fracao). */
	public static final double PARALISIA_VELOCIDADE = 0.25;

	// ------------------------------------------------------------------ passivas do Cocórak e do Cocórion
	// Oficiais no banco (passives / gc161_galetario, 11–12/11) e só aplicadas no jogo no balanceamento de 29/11.
	/** Fúria do Deserto (Cocórak): a cada golpe físico ofensivo, sacrifica 10% do Vigor máx. (mínimo 1) e causa +30%
	 * de dano (+40% com Tempestade de Areia ativa). */
	public static final double FURIA_SACRIFICIO = 0.10, FURIA_BONUS = 0.30, FURIA_BONUS_AREIA = 0.40;
	/** Dançarino dos Ventos (Cocórion): 25% de esquiva extra depois do teste universal; depois de esquivar, o próximo
	 * golpe físico que acertar causa +20%; o 2º golpe da mesma ação tem 75% do poder (em vez de 50%). */
	public static final double DANCARINO_ESQUIVA = 0.25, DANCARINO_BONUS = 0.20, DANCARINO_SEGUNDO_GOLPE = 0.75;

	/** dano_elemental = max(1, ceil(dano_basico × multiplicador)) (combat_rules). */
	public static int danoElemental(int danoBasico, double multiplicador) {
		return (int) Math.max(1, Math.ceil(danoBasico * multiplicador - 1e-9));
	}

	/** Chave de raridade usada nas tabelas de captura ("Lendário Original" conta como "Lendário"). */
	public static String raridadeCaptura(String raridade) {
		if (raridade == null)
			return "Comum";
		return raridade.startsWith("Lendário") ? "Lendário" : raridade;
	}

	public static boolean lendario(String raridade) {
		return "Lendário".equals(raridadeCaptura(raridade));
	}

	/**
	 * Chance de captura em % (Pena de Captura v1256/v1258):
	 * força = R × F (no mundo) ou R × F × H × S (na Rinha); D = 1 + (nível_alvo − 1)/60; P = 100 × força/(força + D).
	 * Lendário exige Pena nível 5 (senão 0%).
	 *
	 * @param fatorHp     H = 1 + 1,5 × (1 − hp/hpMax) na Rinha; use 1 no mundo
	 * @param fatorStatus S da Rinha (estado negativo do alvo); use 1 no mundo
	 */
	public static double chanceCaptura(DadosGaletocraft dados, String raridade, int nivelAlvo, int nivelPena,
			double fatorHp, double fatorStatus) {
		if (lendario(raridade) && nivelPena < 5)
			return 0.0;
		final double forca = dados.fatorRaridadeCaptura(raridadeCaptura(raridade)) * dados.fatorForcaPena(nivelPena)
				* fatorHp * fatorStatus;
		final double d = 1.0 + (limitarNivel(nivelAlvo) - 1) / dados.divisorNivelCaptura();
		return 100.0 * forca / (forca + d);
	}

	/** Nível da Pena de Captura (1..5) pela XP acumulada; XP excedente fica guardada (v1222). */
	public static int nivelPena(DadosGaletocraft dados, long xp) {
		int nivel = 1;
		while (nivel < 5 && xp >= dados.xpTotalPena(nivel + 1))
			nivel++;
		return nivel;
	}

	/** XP que a Pena ganha numa captura: XP-base da raridade + 2 × nível do capturado (v1256). */
	public static int xpCaptura(DadosGaletocraft dados, String raridade, int nivelAlvo) {
		return dados.xpBaseRaridade(raridadeCaptura(raridade)) + dados.xpPorNivelAlvo() * limitarNivel(nivelAlvo);
	}

	/** Nível correspondente a uma XP total (inverso de T(N), v1260). */
	public static int nivelPorXp(DadosGaletocraft dados, long xp) {
		int nivel = NIVEL_MINIMO;
		while (nivel < NIVEL_MAXIMO && xp >= dados.xpTotal(nivel + 1))
			nivel++;
		return nivel;
	}

	// ------------------------------------------------------------------ Rinha (combat_rules)

	/** Energia: começa e entra em campo com 100; teto 100; +20 no início de cada rodada; Concentração +35. */
	public static final int ENERGIA_MAX = 100, ENERGIA_REGEN = 20, ENERGIA_CONCENTRACAO = 35;
	/** Pena de Ritmo, Canto Ofensivo: +12% de dano no primeiro acerto direto válido (Concentração V2.3). */
	public static final double BONUS_PENA_RITMO = 0.12;
	/** Segundo golpe da mesma ação: metade do poder (golpes_multiplos). */
	public static final double FRACAO_SEGUNDO_GOLPE = 0.5;

	/** Esquiva universal em %: clamp(7,5 + 5·(vD − vA)/(vD + vA), 5, 10). */
	public static double chanceEsquiva(int velAtacante, int velDefensor) {
		final double soma = Math.max(1, velAtacante + velDefensor);
		return Math.max(5, Math.min(10, 7.5 + 5.0 * (velDefensor - velAtacante) / soma));
	}

	/** Golpe adicional por velocidade em %: 0 se vA ≤ vD; senão min(50, max(15, 100·(vA − vD)/(vA + vD))). */
	public static double chanceGolpeAdicional(int velAtacante, int velDefensor) {
		if (velAtacante <= velDefensor)
			return 0;
		return Math.min(50, Math.max(15, 100.0 * (velAtacante - velDefensor) / (velAtacante + velDefensor)));
	}

	/** Fator de HP da captura na Rinha: H = 1 + 1,5 × (1 − hp/hpMax). */
	public static double fatorHpCaptura(int hp, int hpMax) {
		return 1.0 + 1.5 * (1.0 - hp / (double) Math.max(1, hpMax));
	}

	/**
	 * XP de Rinha vencida por oponente derrotado (v1260): floor((25 + 15·L) · M_raridade · C · M_modo),
	 * C = max(0,25, min(1,5, 1 + 0,03·(L − P))), P = maior nível dos participantes que entraram em campo.
	 */
	public static long xpRinha(DadosGaletocraft dados, String raridadeOponente, int nivelOponente, int maiorNivelParticipante,
			String modalidade) {
		final double c = Math.max(0.25, Math.min(1.5, 1 + 0.03 * (nivelOponente - maiorNivelParticipante)));
		return (long) Math.floor((25 + 15 * nivelOponente) * dados.xpRinhaRaridade(raridadeCaptura(raridadeOponente)) * c
				* dados.xpRinhaModalidade(modalidade));
	}
}
