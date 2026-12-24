package br.galetocraft.client.mapa;

import java.util.Arrays;

import br.galetocraft.client.mapa.Radar.Visto;

/** Abre às cenas de teste (que ficam em outro pacote) o que o mapa guarda para si. */
public final class AcessoMapa {
	private AcessoMapa() {}

	/** Pinta um pedaço numa folha longe de tudo. Falso enquanto ela ainda vem do disco. */
	public static boolean pintar(int folhaX, int folhaZ) {
		final int[] cores = new int[256];
		Arrays.fill(cores, 0xFF3A7A2C);
		return Mapa.caderno().guardar(folhaX << 4, folhaZ << 4, cores);
	}

	/** Quantos blocos o mapinha diz que faltam até o que a pessoa segue; −1 = ela não segue nada. */
	public static int falta(net.minecraft.client.player.LocalPlayer eu) {
		return Rumo.falta(eu, Mapa.radar());
	}

	/** Este desenho é de um galeto que ainda está no mundo do jogador? */
	public static boolean vivo(Visto v) {
		return v.quem.level().getEntity(v.quem.getId()) == v.quem;
	}
}
