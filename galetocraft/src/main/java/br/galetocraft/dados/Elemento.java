package br.galetocraft.dados;

/** Elementos do Galetocraft (matriz 6×6 + Nexo, exclusivo do #023) e Neutro (sempre 1×). */
public enum Elemento {
	FOGO("Fogo", 0xFF6A2A),
	AGUA("Água", 0x3A8DFF),
	PLANTA("Planta", 0x4CC24C),
	TERRA("Terra", 0xC8963C),
	AR("Ar", 0xB8E6F0),
	ELETRICO("Elétrico", 0xFFD83A),
	NEXO("Nexo", 0xB46BFF),
	NEUTRO("Neutro", 0xCFCFCF);

	/** Nome como está no banco vigente e na interface. */
	public final String nome;
	/** Cor usada nos textos da interface. */
	public final int cor;

	Elemento(String nome, int cor) {
		this.nome = nome;
		this.cor = cor;
	}

	/** "Água" -> AGUA. Devolve null se o texto não for um elemento. */
	public static Elemento deNome(String nome) {
		if (nome == null)
			return null;
		for (Elemento e : values())
			if (e.nome.equalsIgnoreCase(nome.trim()))
				return e;
		return null;
	}
}
