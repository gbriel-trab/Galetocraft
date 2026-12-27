package br.galetocraft.banda;

/** Quem toca na bandinha, na ordem em que entra, e a Torcida que chama cada um. */
public enum Instrumento {
	ZABUMBA(25), CAIXA(50), TRIANGULO(75), PIFANO(100);

	public final int torcida;

	Instrumento(int torcida) {
		this.torcida = torcida;
	}
}
