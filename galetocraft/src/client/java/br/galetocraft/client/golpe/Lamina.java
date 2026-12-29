package br.galetocraft.client.golpe;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * O fio de um golpe no ar: uma lua de cubinhos que corre em arco em volta de quem levou, com a ponta fina, a barriga grossa e o fio
 * aceso. Nasce na ponta e some pela cauda, como o rastro de uma espada. O tamanho da peça é o raio do arco.
 */
final class Lamina extends Peca {
	private final Vec3 frente, lado, cima;
	private final double de, ate, larga;
	private final int varre;

	/** @param frente do meio do arco para onde ele passa; {@code lado}: para onde a lâmina corre; {@code de}/{@code ate}: os ângulos, a partir da frente */
	Lamina(ClientLevel mundo, String paleta, Vec3 centro, Vec3 frente, Vec3 lado, double de, double ate, double larga, int varre) {
		super(mundo, null, paleta, centro);
		this.frente = frente.normalize();
		this.lado = lado.subtract(this.frente.scale(lado.dot(this.frente))).normalize();
		this.cima = this.frente.cross(this.lado);
		this.de = de;
		this.ate = ate;
		this.larga = larga;
		this.varre = varre;
	}

	@Override
	void pinta(Pincel3D b, Vec3 p) {
		final float t = vida(b.parcial) * vive();
		final double r = tamanho(b.parcial), cabeca = Mth.clamp(t / varre, 0, 1), rabo = Mth.clamp((t - varre * 0.8) / (vive() - varre * 0.8), 0, 1);
		final double ini = rabo * rabo, fim = 1 - (1 - cabeca) * (1 - cabeca);
		if (fim - ini < 0.02)
			return;
		final int q = 24;
		for (int i = 0; i < q; i++) {
			final double s = (i + 0.5) / q;
			if (s < ini || s > fim)
				continue;
			final double na = (s - ini) / (fim - ini), corpo = Math.pow(Math.sin(Math.PI * Math.min(1, 0.06 + na * 0.94)), 0.8), a = Mth.lerp(s, de, ate);
			final Vec3 fora = frente.scale(Math.cos(a)).add(lado.scale(Math.sin(a))), tan = lado.scale(Math.cos(a)).subtract(frente.scale(Math.sin(a)));
			final double l = larga * r * corpo, meia = Math.abs(ate - de) * r / q * 0.56;
			if (l < 0.012)
				continue;
			for (int k = 0; k < 3; k++) { // de fora para dentro: o fio, o meio e a cauda
				final double w = l * (k == 0 ? 0.26 : k == 1 ? 0.36 : 0.38), rr = r - l * (k == 0 ? 0.13 : k == 1 ? 0.44 : 0.81), e = l * (k == 0 ? 0.09 : k == 1 ? 0.2 : 0.13);
				b.caixa(p.add(fora.scale(rr)), tan.scale(meia), cima.scale(e), fora.scale(w / 2), paleta[4 - k], acesa, brilho(), opaco());
			}
		}
	}
}
