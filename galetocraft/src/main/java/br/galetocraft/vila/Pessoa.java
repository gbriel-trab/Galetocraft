package br.galetocraft.vila;

import net.minecraft.network.chat.Component;

/**
 * Quem é uma pessoa das vilas ou da estrada. A roupa, o nome e o cumprimento dela são do mesmo povo, more ela onde morar.
 *
 * @param corpo qual dos corpos do ofício é o dela. Quem é de um povo do mundo tem aqui o que se parece mais com ela
 * @param cara  "estepe/estepe_3": o povo e o desenho dela ({@link PovoDoMundo.Corpo}); vazia = a gente de sempre
 */
public record Pessoa(Oficio oficio, int corpo, String cara, Component nome) {
	/** De que povo do mundo ela é; vazio = a gente de sempre. */
	public String povo() {
		return povo(cara);
	}

	public static String povo(String cara) {
		return cara.substring(0, Math.max(0, cara.indexOf('/')));
	}
}
