package br.galetocraft.client.golpe;

import java.util.function.Supplier;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Um jorro reto de um lugar a outro, feito de gomos iguais que emendam: raio de luz, jato d'água, relâmpago. Os dois lados podem andar. */
final class Feixe extends Peca {
	/** Cada gomo tem tantos cubinhos de comprimento. */
	private static final int GOMO = 24;

	private final Modelo modelo;
	private final Supplier<Vec3> de, ate;
	private final int chega;

	/** @param tam metade do tamanho inteiro (48 cubinhos), como nos outros filmes @param chega em quantos ticks a ponta alcança o outro lado */
	Feixe(ClientLevel mundo, String filme, String paleta, Supplier<Vec3> de, Supplier<Vec3> ate, double tam, int chega) {
		super(mundo, null, paleta, de.get());
		this.modelo = Modelo.de(filme);
		this.de = de;
		this.ate = ate;
		this.chega = Math.max(1, chega);
		tam(tam);
	}

	@Override
	boolean tapa() {
		return false;
	}

	@Override
	void pinta(Pincel3D b, Vec3 nada) {
		if (b.passada == Pincel3D.Passada.BLOCO || b.passada == Pincel3D.Passada.LUZ)
			return;
		final Vec3 a = de.get(), d = ate.get().subtract(a);
		final float t = vida(b.parcial) * vive(), fim = Mth.clamp((vive() - t) / 4, 0, 1), tam = tamanho(b.parcial) * (0.35f + 0.65f * fim), gomo = tamanhoCheio() * 2 * GOMO / Modelo.INTEIRO;
		final double longe = d.length() * Math.min(1, t / chega);
		if (longe < 0.1 || fim <= 0)
			return;
		final Vec3 e = d.normalize();
		final float[] forma = { 1, tamanhoCheio() / tam, 1 };
		final int n = (int) Math.ceil(longe / gomo);
		for (int i = 0; i < n; i++) {
			final double onde = i * gomo, cabe = Math.min(1, (longe - onde) / gomo);
			forma[1] = (float) (tamanhoCheio() / tam * cabe);
			b.modelo(modelo, modelo.quadro((int) (t * 1.2f) % modelo.quantos(), 0, grossa()), paleta, a.add(e.scale(onde)), base(e, new Vec3(0, 1, 0), new Vec3(1, 0, 0)), tam, cabe > 0.98 ? new float[] { 1, tamanhoCheio() / tam, 1 } : forma, acesa, brilho(), opaco());
		}
	}
}
