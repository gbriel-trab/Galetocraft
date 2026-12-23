package br.galetocraft.desafio;

import java.util.Locale;

/** A fita da escada do galinheiro: muda de cor a cada cinco degraus. É enfeite e orgulho, nunca força. */
public enum Fita {
	CRUA(0xEFE3C6, "white_wool"), VERDE(0x74B43C, "lime_wool"), AZUL(0x3F86D8, "blue_wool"), VERMELHA(0xC8362A, "red_wool"),
	DOURADA(0xFFC23D, "gold_block"), DE_FESTA(0xF26CA0, "pink_wool");

	public static final int A_CADA = 5;

	/** Cor do pano e o bloco que faz as vezes dele no estandarte da arena. */
	public final int cor;
	public final String bloco;

	Fita(int cor, String bloco) {
		this.cor = cor;
		this.bloco = bloco;
	}

	/** A cor de quem está neste degrau: crua até o 4º, verde do 5º em diante, azul do 10º... */
	public static Fita de(int degrau) {
		return values()[Math.clamp(degrau / A_CADA, 0, values().length - 1)];
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
