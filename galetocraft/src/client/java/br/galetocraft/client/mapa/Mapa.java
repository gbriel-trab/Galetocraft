package br.galetocraft.client.mapa;

/** O mapa do jogador: o chão que ele já viu, os galetos por perto e os lugares que conhece. */
public final class Mapa {
	private Mapa() {}

	public static void registrar() {}

	/** O Apito de Taquara achou este galeto: ele aparece aceso no mapa por um tempo, mesmo com o filtro desligado. */
	public static void destacar(int entidade, int tiques) {}
}
