package br.galetocraft.desafio;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

/**
 * A fita da escada do galinheiro: muda de cor a cada cinco degraus, até o 30, e cada cor traz um desenho para o estandarte do
 * terreiro. É enfeite e orgulho, nunca força.
 */
public enum Fita {
	CRUA(0xEFE3C6, "white_wool", null), VERDE(0x74B43C, "lime_wool", "escada"), AZUL(0x3F86D8, "blue_wool", "ferradura"), VERMELHA(0xC8362A, "red_wool", "viola"),
	DOURADA(0xFFC23D, "gold_block", "catavento"), DE_FESTA(0xF26CA0, "pink_wool", "galinheiro"), ESTRELADA(0x8A6BE0, "purple_wool", "coroa");

	public static final int A_CADA = 5;

	/** Cor do pano e o bloco que faz as vezes dele no estandarte da arena. */
	public final int cor;
	public final String bloco;
	/** O desenho de estandarte que ela dá na primeira vez, ou null na crua. */
	public final @Nullable String prenda;

	Fita(int cor, String bloco, @Nullable String prenda) {
		this.cor = cor;
		this.bloco = bloco;
		this.prenda = prenda;
	}

	/** A cor de quem está neste degrau: crua até o 4º, verde do 5º em diante, azul do 10º... e estrelada do 30º para cima. */
	public static Fita de(int degrau) {
		return values()[Math.clamp(degrau / A_CADA, 0, values().length - 1)];
	}

	/** A fita que dá este desenho de estandarte, ou null se ele é de todo mundo. */
	public static @Nullable Fita daPrenda(String desenho) {
		for (Fita f : values())
			if (desenho.equals(f.prenda))
				return f;
		return null;
	}

	/** O degrau em que ela começa. */
	public int degrau() {
		return ordinal() * A_CADA;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
