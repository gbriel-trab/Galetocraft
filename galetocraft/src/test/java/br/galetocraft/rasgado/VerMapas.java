package br.galetocraft.rasgado;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Optional;

import javax.imageio.ImageIO;

import br.galetocraft.client.rasgado.Cartografo;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Desenha folhas de verdade para olhar, e diz quanto custaram. Argumentos: SAIDA.png semente quantas [ampliação]. */
public final class VerMapas {
	private static final String TELAS = "src/main/resources/assets/galetocraft/textures/gui/";

	public static void main(String[] a) throws Exception {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		final long semente = Long.parseLong(a[1]);
		final int n = Integer.parseInt(a[2]), k = a.length > 3 ? Integer.parseInt(a[3]) : 2, colunas = Math.min(4, n), lado = Cartografo.FOLHA * k + 10;
		final BufferedImage saida = new BufferedImage(colunas * lado, (n + colunas - 1) / colunas * lado, BufferedImage.TYPE_INT_RGB), s = ImageIO.read(new File(TELAS + "rasgado/sinais.png")),
				norte = ImageIO.read(new File(TELAS + "sprites/mapa/norte.png"));
		final Sondagem chao = ChaoDeVerdade.com(semente);
		final RandomSource sorte = RandomSource.create(it.unimi.dsi.fastutil.HashCommon.murmurHash3(semente + 5));
		int lisas = 0, nada = 0;
		for (int q = 0; q < n; q++) {
			final BlockPos daqui = new BlockPos(sorte.nextInt(20000) - 10000, 70, sorte.nextInt(20000) - 10000);
			final long t = System.nanoTime();
			final Optional<Rascunho> r = Procura.comecar(chao, ChaoDeVerdade::jeito, daqui, List.of(), 63, sorte.nextLong()).join();
			final double levou = (System.nanoTime() - t) / 1e6;
			if (r.isEmpty()) {
				nada++;
				System.out.printf("%s: só água (%.0f ms)%n", daqui.toShortString(), levou);
				continue;
			}
			final Rascunho m = r.get();
			if (m.liso())
				lisas++;
			System.out.printf("%s: X a %.0f blocos, liso %s, ordem %s, %.0f ms%n", daqui.toShortString(), Math.sqrt(m.xisNoMundo().atY(0).distSqr(daqui.atY(0))), m.liso(), Integer.toString(m.ordem(), 4), levou);
			final int[] cor = Cartografo.desenhar(new Cartografo.Chao(m.altura(), m.agua(), m.jeito(), m.xis().getX(), m.xis().getZ(), null, m.semente()),
					s.getRGB(0, 0, s.getWidth(), s.getHeight(), null, 0, s.getWidth()), s.getWidth(), norte.getRGB(0, 0, 13, 12, null, 0, 13));
			for (int y = 0; y < Cartografo.FOLHA * k; y++)
				for (int x = 0; x < Cartografo.FOLHA * k; x++)
					saida.setRGB(q % colunas * lado + 5 + x, q / colunas * lado + 5 + y, cor[y / k * Cartografo.FOLHA + x / k]);
		}
		System.out.printf("%d folhas: %d lisas, %d só com água em volta%n", n, lisas, nada);
		ImageIO.write(saida, "png", new File(a[0]));
	}
}
