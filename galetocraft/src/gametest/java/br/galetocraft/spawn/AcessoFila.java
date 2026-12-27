package br.galetocraft.spawn;

/** Abre às cenas de teste os números da fila de cantos. */
public final class AcessoFila {
	public static final int CANTORES = FilaDeCantos.N.cantores(), ESPERA = FilaDeCantos.N.espera(), ATE_ONDE = FilaDeCantos.N.ateOnde();

	private AcessoFila() {}

	public static double altura(double longe) {
		return FilaDeCantos.altura(longe);
	}
}
