package br.galetocraft.dados;

/** Os seis atributos das fichas do Galetário (valores-base no nível 50). */
public enum Atributo {
	HP("hp", "Vig"),
	ATAQUE_FISICO("ataque_fisico", "AtF"),
	ATAQUE_MAGICO("ataque_magico", "AtM"),
	DEFESA_FISICA("defesa_fisica", "DfF"),
	DEFESA_MAGICA("defesa_magica", "DfM"),
	VELOCIDADE("velocidade", "Agi");

	/** Chave em especies.json. */
	public final String chave;
	/** Sigla curta para a ficha. */
	public final String sigla;

	Atributo(String chave, String sigla) {
		this.chave = chave;
		this.sigla = sigla;
	}
}
