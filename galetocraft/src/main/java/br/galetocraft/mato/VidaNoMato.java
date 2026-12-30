package br.galetocraft.mato;

/**
 * A vida de quem joga no modo sobrevivência: o que os galetos do mato deixam ({@link Despojos}), os que vêm brigar no escuro
 * ({@link Bravos}), os ninhos e os baús ({@link Achados}), o milho ({@link Milho}) e a trilha de metas ({@link Trilha}).
 */
public final class VidaNoMato {
	private VidaNoMato() {}

	public static void registrar() {
		Milho.registrar();
		NinhoDoMatoBlock.registrar();
		Despojos.registrar();
		Bravos.registrar();
		Famosos.registrar();
		br.galetocraft.mato.vida.Conversa.registrar();
		Achados.registrar();
		Trilha.registrar();
	}
}
