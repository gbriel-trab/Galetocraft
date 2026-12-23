package br.galetocraft.rinha;

import java.util.Arrays;
import java.util.Locale;

import br.galetocraft.dados.Atributo;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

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

	/** Nomes em português (na tela, use {@link #nome(Lingua)} e {@link #curto(Lingua)}). */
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

	/** Texto desta região na língua de quem lê: "exposta" em "regiao.cabeca.exposta". */
	String t(Lingua lingua, String texto, Object... args) {
		return Textos.em(lingua, "regiao." + name().toLowerCase(Locale.ROOT) + "." + texto, args);
	}

	/** "Cabeça/Crina" */
	public String nome(Lingua lingua) {
		return t(lingua, "nome");
	}

	/** "Cabeça" */
	public String curto(Lingua lingua) {
		return t(lingua, "curto");
	}

	/** "−45% Ataque Mágico" */
	public String textoRuptura(Lingua lingua) {
		return menos() + (afetados.length == 1 ? afetados[0].nome(lingua)
				: Textos.em(lingua, "regiao.dois_atributos", afetados[0].nome(lingua), afetados[1].nome(lingua)));
	}

	/** "−45% AtM", "−30% DfF/DfM"... */
	public String textoRupturaCurto(Lingua lingua) {
		return menos() + String.join("/", Arrays.stream(afetados).map(a -> a.sigla(lingua)).toList());
	}

	private String menos() {
		return "−" + Math.round(Math.abs(deltaRuptura) * 100) + "% ";
	}

	/** "na Cabeça", "nas Asas", "no Tronco", "nas Pernas". */
	public String comPreposicao(Lingua lingua) {
		return t(lingua, "em");
	}

	/** "exposta", "exposto" (Tronco), "expostas" (Asas, Pernas). */
	public String exposta(Lingua lingua) {
		return t(lingua, "exposta");
	}

	public String rompida(Lingua lingua) {
		return t(lingua, "rompida");
	}

	// ---- em português, para as telas e as frases da Rinha que ainda não passam a língua

	public String textoRuptura() {
		return textoRuptura(Lingua.PT);
	}

	public String textoRupturaCurto() {
		return textoRupturaCurto(Lingua.PT);
	}

	public String comPreposicao() {
		return comPreposicao(Lingua.PT);
	}

	public String exposta() {
		return exposta(Lingua.PT);
	}

	public String rompida() {
		return rompida(Lingua.PT);
	}

	/** "ficou"/"ficaram", "rompeu"/"romperam", "se recuperou"/"se recuperaram". */
	public String verbo(String singular, String plural) {
		return this == ASAS || this == PERNAS ? plural : singular;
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
