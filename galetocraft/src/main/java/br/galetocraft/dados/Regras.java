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
	 * selvagens ~2–3; golpe forte no espelho ≈ 45% do HP (2 a 3 acertos, no ritmo de 22/12). Sem "esponjas de dano".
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
	 * Golpe Neutro ou sem elemento = 1×.
	 */
	public static double multiplicadorElemental(DadosGaletocraft dados, Elemento ataque, Especie defensor) {
		if (ataque == null || ataque == Elemento.NEUTRO)
			return 1.0;
		double m = 1.0;
		for (Elemento e : defensor.elementos())
			m *= dados.multiplicador(ataque, e);
		return m;
	}

	/**
	 * dano_basico = max(1, ceil(poder × ataque / (ataque + 1.5 × defesa))) (referência nível 50). O banco multiplicava por
	 * 1,2; o dono aprovou em 22/12/2026 o ritmo mais longo (cerca de meia rodada a mais, sem mudar quem ganha de quem).
	 */
	public static int danoBasico(int poder, int ataque, int defesa) {
		return danoBasico(poder, ataque, defesa, 1.0);
	}

	/**
	 * Dano com o fator de nível do atacante (fator(L) da curva: 1 no nível 50). O HP também cresce com fator(L),
	 * então a duração da luta entre galetos do mesmo nível não muda; subir de nível aumenta o dano e o HP.
	 */
	public static int danoBasico(int poder, int ataque, int defesa, double fatorNivelAtacante) {
		return (int) Math.max(1, Math.ceil(poder * (double) ataque / (ataque + 1.5 * defesa) * fatorNivelAtacante - 1e-9));
	}

	// números redondos da revisão de 22/12/2026 (10, 25 e 50): ferramentas/revisao_golpes.py
	/** Queimadura: 10% do HP máximo por rodada e 25% menos dano. */
	public static final double QUEIMADURA_POR_RODADA = 0.10, QUEIMADURA_DANO = 0.25;
	/** Resguardo: quem usa um golpe de apoio recebe metade do dano até agir de novo (a Concentração é descanso, e não conta). */
	public static final double RESGUARDO = 0.5;
	/** Depois desta rodada, apoio não protege mais: dois que só se cuidam não ficam ali para sempre. */
	public static final int RESGUARDO_ATE = 30;
	/** Tontura: 25% de chance de se atrapalhar (golpe falha; ofensivo machuca o usuário com 50% do dano). */
	public static final double TONTURA_CHANCE = 0.25, TONTURA_AUTODANO = 0.5;
	/** Paralisia: 25% de chance de perder a ação (sem gastar energia); facilita a captura, como todo estado ruim. */
	public static final double PARALISIA_CHANCE = 0.25;
	/**
	 * Mira anatômica (regra "mira" V1.5): DESLIGADA em 03/12/2026. Medida em ferramentas/medir_mira.py, ela não decidia
	 * lutas curtas (a melhor estratégia era sempre o Tronco) e virou um clique a mais por ataque; no lugar entrou a
	 * Torcida do Terreiro (rinha/Torcida). O código continua (regiões, pressão, ruptura, Guarda, Pena de Ritmo): ligar
	 * de novo é trocar para true.
	 */
	public static final boolean MIRA_ATIVA = false;

	/** Paralisia: Agilidade × 0,75 enquanto durar (combat_rules.paralisia.velocidade_reducao_fracao). */
	public static final double PARALISIA_VELOCIDADE = 0.25;

	/** Congelamento: perde a próxima vez e descongela; depois passa estas rodadas sem congelar de novo. */
	public static final int CONGELAMENTO_DE_NOVO = 3;

	/** Fúria do Deserto (Cocórak): cada ataque físico gasta 10% do Vigor (não na Tempestade de Areia) e causa +25% de dano. */

	/** dano_elemental = max(1, ceil(dano_basico × multiplicador)) (combat_rules). */
	public static int danoElemental(int danoBasico, double multiplicador) {
		return (int) Math.max(1, Math.ceil(danoBasico * multiplicador - 1e-9));
	}

	/** Chave de raridade usada nas tabelas ("Lendário Original" conta como "Lendário"). */
	public static String raridadeCaptura(String raridade) {
		if (raridade == null)
			return "Comum";
		return raridade.startsWith("Lendário") ? "Lendário" : raridade;
	}

	/** A raridade mais comum dos dados ("Comum") é a que o jogador lê como Caipira. */
	public static boolean caipira(String raridade) {
		return "Comum".equals(raridade);
	}

	/** Da mais comum (0) à Lenda (4). */
	public static int degrau(String raridade) {
		return switch (raridadeCaptura(raridade)) {
			case "Raro" -> 1;
			case "Épico" -> 2;
			case "Mítico" -> 3;
			case "Lendário" -> 4;
			default -> 0;
		};
	}

	public static boolean lendario(String raridade) {
		return "Lendário".equals(raridadeCaptura(raridade));
	}

	/** Nível da Pena de Captura (1..5) guardado como XP: cada nível tem a sua ({@code jogador.PenaDoJogador}). */
	public static int nivelPena(DadosGaletocraft dados, long xp) {
		int nivel = 1;
		while (nivel < 5 && xp >= dados.xpTotalPena(nivel + 1))
			nivel++;
		return nivel;
	}

	/** Nível correspondente a uma XP total (inverso de T(N), v1260). */
	public static int nivelPorXp(DadosGaletocraft dados, long xp) {
		int nivel = NIVEL_MINIMO;
		while (nivel < NIVEL_MAXIMO && xp >= dados.xpTotal(nivel + 1))
			nivel++;
		return nivel;
	}

	// ------------------------------------------------------------------ Rinha (combat_rules)

	/** Energia: começa e entra em campo com 100; teto 100; +20 no início de cada rodada; Concentração +40 e 50% de chance de limpar. */
	public static final int ENERGIA_MAX = 100, ENERGIA_REGEN = 20, ENERGIA_CONCENTRACAO = 40;
	public static final double CONCENTRACAO_LIMPA = 0.5;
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

	/**
	 * XP de Rinha vencida, por oponente derrotado: floor((25 + 15·max(L, P)) · M_raridade · C · M_modo),
	 * C = max(0,5, min(1,5, 1 + 0,03·(L − P))), P = maior nível dos participantes que entraram em campo. A vitória vale pelo nível do
	 * galeto do jogador: contra quem é bem mais fraco, a metade; contra quem é mais forte, mais. É o que faz o mato, que para no 50,
	 * continuar valendo a pena depois dele (pedido do dono, 24/12/2026).
	 */
	public static long xpRinha(DadosGaletocraft dados, String raridadeOponente, int nivelOponente, int maiorNivelParticipante,
			String modalidade) {
		return xp(dados, raridadeOponente, Math.max(nivelOponente, maiorNivelParticipante), nivelOponente - maiorNivelParticipante, 0.5, modalidade);
	}

	/**
	 * A base da captura de espécie repetida: a conta que a vitória tinha até a 0.3.0, só pelo nível de quem foi capturado e com desconto
	 * de até três quartos. Com a conta da vitória, passar a Pena em galeto fraco seria o melhor treino do jogo.
	 */
	public static long xpCapturaRepetida(DadosGaletocraft dados, String raridade, int nivel, int maiorNivelDoBando) {
		return xp(dados, raridade, nivel, nivel - maiorNivelDoBando, 0.25, "PvE_selvagem");
	}

	private static long xp(DadosGaletocraft dados, String raridade, int nivel, int diferenca, double minimo, String modalidade) {
		final double c = Math.max(minimo, Math.min(1.5, 1 + 0.03 * diferenca));
		return (long) Math.floor((25 + 15 * nivel) * dados.xpRinhaRaridade(raridadeCaptura(raridade)) * c * dados.xpRinhaModalidade(modalidade) + 1e-9);
	}
}
