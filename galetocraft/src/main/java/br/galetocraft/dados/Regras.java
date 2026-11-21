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
	// qualquer nível (~4 rodadas no espelho), e a Mira anatômica tem tempo de expor e romper regiões.

	/**
	 * HP = (1,4 × (HP da ficha + bônus) + 30) × fator(L) + 10. Escolhido por simulação dos 36 confrontos entre os
	 * iniciais (21/11, receio do dono de "esponjas de dano"): mediana de 5 rodadas para derrubar, espelho ~4,
	 * vantagem forte de elemento ~2, sem nocaute no 1º turno; só o tanque (Cocórrego) passa de 10.
	 */
	public static final double HP_MULTIPLICADOR = 1.4, HP_CONSTANTE = 30, HP_FIXO = 10;
	/** Cada ponto de IV (1..40) soma 0,5 ao valor da ficha (até +20); EVs somam 0,5 × √EV (combat_rules). */
	public static final double PESO_IV = 0.5, PESO_EV = 0.5;

	/** Fator da curva de nível R5.4: 1/4 no nível 1, 1 no 50, 3/2 no 100. */
	public static double fatorNivel(DadosGaletocraft dados, int nivel) {
		return dados.fatorNumerador(nivel) / (double) dados.fatorDenominador(nivel);
	}

	/** Atributo sem IV/EV (referência da ficha). */
	public static int atributo(DadosGaletocraft dados, Especie especie, Atributo atributo, int nivel) {
		return atributo(dados, especie, atributo, nivel, 0, 0);
	}

	/**
	 * Atributo no nível L: (ficha + 0,5·IV + 0,5·√EV) × fator(L), com piso e mínimo 1 (curva R5.4).
	 * O HP usa a fórmula de equilíbrio: (1,4 × valor + 30) × fator(L) + 10, arredondado.
	 */
	public static int atributo(DadosGaletocraft dados, Especie especie, Atributo atributo, int nivel, int iv, int ev) {
		final double base = especie.base(atributo) + PESO_IV * Math.max(0, iv) + PESO_EV * Math.sqrt(Math.max(0, ev));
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
			final Double fixo = dados.eficaciaQuetzacoco(ataque);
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

	/**
	 * Amortecimento (equilíbrio 21/11): a parte de UM golpe que passa de 35% do HP máximo do alvo vale só 40%.
	 * Golpes normais (~20%) não mudam; golpes finais com vantagem de elemento continuam enormes, mas nenhum
	 * golpe de até ~1,9× o HP do alvo o derruba de uma vez (1,5× o HP vira 81%).
	 */
	public static final double LIMITE_GOLPE = 0.35, AMORTECIMENTO = 0.4;

	public static double amortecer(double dano, int hpMax) {
		final double limite = LIMITE_GOLPE * hpMax;
		return dano <= limite ? dano : limite + AMORTECIMENTO * (dano - limite);
	}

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
