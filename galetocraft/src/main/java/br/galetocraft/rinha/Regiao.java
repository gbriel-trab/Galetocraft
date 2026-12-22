package br.galetocraft.rinha;

import br.galetocraft.dados.Atributo;

/**
 * As 4 regiões da Mira Anatômica Estratégica V1.5 (regra "mira" do banco vigente, aprovada em 12/11/2026).
 * Precisão = hit_multiplier (chance de o golpe acertar a região mirada); pressão = pressure_factor;
 * ruptura = atributo do alvo reduzido por 2 oportunidades dele.
 */
public enum Regiao {
	CABECA("Cabeça/Crina", "Cabeça", 0.78, 1.10, -0.45, "corpo_cabeca", Atributo.ATAQUE_MAGICO),
	ASAS("Asas", "Asas", 0.86, 1.00, -0.40, "corpo_asas", Atributo.VELOCIDADE),
	TRONCO("Tronco", "Tronco", 1.00, 0.55, -0.30, "corpo_tronco", Atributo.DEFESA_FISICA, Atributo.DEFESA_MAGICA),
	PERNAS("Pernas/Garras", "Pernas", 0.90, 1.00, -0.45, "corpo_pernas", Atributo.ATAQUE_FISICO);

	public final String nome, curto;
	public final double precisao, fatorPressao, deltaRuptura;
	/** Nome do sprite da região (textures/gui/sprites/rinha/). */
	public final String sprite;
	public final Atributo[] afetados;

	Regiao(String nome, String curto, double precisao, double fatorPressao, double deltaRuptura, String sprite,
			Atributo... afetados) {
		this.nome = nome;
		this.curto = curto;
		this.precisao = precisao;
		this.fatorPressao = fatorPressao;
		this.deltaRuptura = deltaRuptura;
		this.sprite = sprite;
		this.afetados = afetados;
	}

	/** "−45% Ataque Mágico" */
	public String textoRuptura() {
		final StringBuilder s = new StringBuilder(Math.round(deltaRuptura * 100) + "% ");
		for (int i = 0; i < afetados.length; i++)
			s.append(i > 0 ? " e " : "").append(nomeAtributo(afetados[i]));
		return s.toString().replace("-", "−");
	}

	/** "−45% AtM", "−30% DfF/DfM"... */
	public String textoRupturaCurto() {
		final StringBuilder s = new StringBuilder("−" + Math.round(Math.abs(deltaRuptura) * 100) + "% ");
		for (int i = 0; i < afetados.length; i++)
			s.append(i > 0 ? "/" : "").append(afetados[i].sigla);
		return s.toString();
	}

	private static String nomeAtributo(Atributo a) {
		return switch (a) {
			case ATAQUE_FISICO -> "Ataque Físico";
			case ATAQUE_MAGICO -> "Ataque Mágico";
			case DEFESA_FISICA -> "Defesa Física";
			case DEFESA_MAGICA -> "Defesa Mágica";
			case VELOCIDADE -> "Agilidade";
			case HP -> "Vigor";
		};
	}

	/** "na Cabeça", "nas Asas", "no Tronco", "nas Pernas". */
	public String comPreposicao() {
		return switch (this) {
			case CABECA -> "na Cabeça";
			case ASAS -> "nas Asas";
			case TRONCO -> "no Tronco";
			case PERNAS -> "nas Pernas";
		};
	}

	private boolean plural() {
		return this == ASAS || this == PERNAS;
	}

	/** "exposta", "exposto" (Tronco), "expostas" (Asas, Pernas). */
	public String exposta() {
		return plural() ? "expostas" : this == TRONCO ? "exposto" : "exposta";
	}

	public String rompida() {
		return plural() ? "rompidas" : this == TRONCO ? "rompido" : "rompida";
	}

	/** "ficou"/"ficaram", "rompeu"/"romperam", "se recuperou"/"se recuperaram". */
	public String verbo(String singular, String plural) {
		return plural() ? plural : singular;
	}

	public static Regiao de(int i) {
		return i >= 0 && i < values().length ? values()[i] : null;
	}

	// ---- números da regra (pressure, guard, rupture, perfect_read) ----
	public static final int PRESSAO_FIXA = 18, FATOR_PROPORCIONAL = 200, MAX_POR_ACAO = 65, EXPOSTA = 50, RUPTURA = 100,
			TETO_OUTRAS_DURANTE_RUPTURA = 99, DECAIMENTO = 10, DURACAO_RUPTURA = 2, PENA_PRESSAO = 6, LEITURA_PERFEITA = 8,
			GUARDA_ERRADA_PRESSAO = 10, PENA_GUARDA_ENERGIA = 15;
	public static final double GUARDA_CERTA_DANO = 0.65, GUARDA_CERTA_PRESSAO = 0.2, GUARDA_ERRADA_DANO = 1.1,
			BONUS_EXPOSTA = 0.15, BONUS_FINALIZADOR = 0.25, TETO_ANATOMIA = 1.4, PRESSAO_MANTIDA_NA_TROCA = 0.5;
}
