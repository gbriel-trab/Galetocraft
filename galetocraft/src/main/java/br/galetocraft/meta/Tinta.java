package br.galetocraft.meta;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

/** A tinta do carimbo da cartela: muda com 5, 10, 25 e 50 cartelas fechadas. É só enfeite. */
public enum Tinta {
	VERMELHA(0, 0xE0584A), AZUL(5, 0x6FA8F0), VERDE(10, 0x7CC95A), DOURADA(25, 0xFFC23D), DE_FESTA(50, 0xF58AB6);

	/** Quantas cartelas fechadas ela pede. */
	public final int cartelas;
	/** Como ela aparece escrita no chat e no letreiro, em cima de fundo escuro. */
	public final int cor;

	Tinta(int cartelas, int cor) {
		this.cartelas = cartelas;
		this.cor = cor;
	}

	/** A melhor que este número de cartelas já deu. */
	public static Tinta de(int fechadas) {
		Tinta t = VERMELHA;
		for (Tinta outra : values())
			if (fechadas >= outra.cartelas)
				t = outra;
		return t;
	}

	/** A que vem depois, ou null se esta é a última. */
	public @Nullable Tinta proxima() {
		return this == DE_FESTA ? null : values()[ordinal() + 1];
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
