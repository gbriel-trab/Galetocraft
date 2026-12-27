package br.galetocraft.foto;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.imageio.ImageIO;

import br.galetocraft.client.foto.Revelar;

/** Revela fotos para olhar. Argumentos: SAIDA.png colunas ampliação "especie pose fundo hora clima cena|- outro|- [dourada]" ... */
public final class VerFotos {
	public static void main(String[] a) throws Exception {
		final int colunas = Integer.parseInt(a[1]), k = Integer.parseInt(a[2]), l = Revelar.LARG * k + 6, h = Revelar.ALT * k + 6;
		final List<Foto> fotos = new ArrayList<>();
		for (int i = 3; i < a.length; i++) {
			final String[] q = a[i].split(" ");
			fotos.add(new Foto(q[0], Pose.valueOf(q[1].toUpperCase()), q[2], Foto.Hora.valueOf(q[3].toUpperCase()), Foto.Clima.valueOf(q[4].toUpperCase()), q.length > 7, "", "", i,
					q[5].equals("-") ? Optional.empty() : Optional.of(Cena.valueOf(q[5].toUpperCase())), q[6].equals("-") ? "" : q[6]));
		}
		final BufferedImage s = new BufferedImage(colunas * l, (fotos.size() + colunas - 1) / colunas * h, BufferedImage.TYPE_INT_RGB);
		final AcervoDosArquivos acervo = new AcervoDosArquivos();
		long gasto = 0;
		for (int i = 0; i < fotos.size(); i++) {
			final long t = System.nanoTime();
			final int[] p = Revelar.foto(fotos.get(i), acervo);
			gasto = System.nanoTime() - t;
			for (int y = 0; y < Revelar.ALT * k; y++)
				for (int x = 0; x < Revelar.LARG * k; x++)
					s.setRGB(i % colunas * l + 3 + x, i / colunas * h + 3 + y, p[y / k * Revelar.LARG + x / k]);
		}
		ImageIO.write(s, "png", new File(a[0]));
		System.out.printf("%d fotos; a última levou %.1f ms%n", fotos.size(), gasto / 1e6);
	}
}
