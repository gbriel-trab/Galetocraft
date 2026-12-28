package br.galetocraft.dados;

import java.util.List;
import java.util.Locale;

import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Elementos do Galetocraft (matriz 8×8: cada um vence 3, perde para 3 e empata com 1), Nexo (exclusivo do #023) e Neutro
 * (sempre 1×). Gelo e Escuridão entraram em 27/12/2026: quem vence quem está no COMBATE.md, em "Quem vence quem".
 */
public enum Elemento {
	FOGO("Fogo", 0xFF6A2A),
	AGUA("Água", 0x3A8DFF),
	PLANTA("Planta", 0x4CC24C),
	TERRA("Terra", 0xC8963C),
	AR("Ar", 0xB8E6F0),
	ELETRICO("Elétrico", 0xFFD83A),
	GELO("Gelo", 0x4FD8E8),
	ESCURIDAO("Escuridão", 0x8577BE),
	NEXO("Nexo", 0xB46BFF),
	NEUTRO("Neutro", 0xCFCFCF);

	/** Os oito da matriz, na ordem das listas do jogo (o Nexo é só do #023, e o Neutro não tem vantagem nem desvantagem). */
	public static final List<Elemento> OITO = List.of(FOGO, AGUA, PLANTA, TERRA, AR, ELETRICO, GELO, ESCURIDAO);

	/**
	 * Ordem dos elementos ao redor da roda, começando no topo e seguindo no sentido horário. Quem empata fica de frente um para o
	 * outro: por isso nenhuma seta passa pelo meio. É a roda de seis de antes, com o Gelo no alto e a Escuridão embaixo. As pedras da
	 * coroa do Alectarion seguem a mesma ordem.
	 */
	public static final List<Elemento> RODA = List.of(GELO, FOGO, AR, PLANTA, ESCURIDAO, ELETRICO, AGUA, TERRA);

	/** Nome como está no banco vigente (na tela, use {@link #nome(Lingua)}). */
	public final String nome;
	/** Cor usada nos textos da interface. */
	public final int cor;

	Elemento(String nome, int cor) {
		this.nome = nome;
		this.cor = cor;
	}

	/** Nome na língua de quem lê. */
	public String nome(Lingua l) {
		return Textos.dado(l, "elemento." + name().toLowerCase(Locale.ROOT), nome);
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
