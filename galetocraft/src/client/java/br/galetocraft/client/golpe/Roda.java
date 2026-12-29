package br.galetocraft.client.golpe;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * O que é em roda, montado pedra por pedra para crescer sem engrossar: a onda de choque (blocos que pulam e se afastam), o aro (um anel
 * fino) e o círculo do terreiro (dois aros e as pedras de pé entre eles). O tamanho da peça é o raio.
 */
final class Roda extends Peca {
	enum Jeito { ANEL, ARO, CIRCULO }

	/** Quando nasceram os últimos anéis grandes: mais de dois em um segundo, um atrás do outro no chão, e a tela pisca. */
	private static final Deque<Long> GRANDES = new ArrayDeque<>();
	private static final int SEGUNDO = 20, CABEM = 2;
	private static final float GRANDE = 1.2f;

	private final Jeito jeito;

	Roda(ClientLevel mundo, Jeito jeito, String paleta, Vec3 p) {
		super(mundo, null, paleta, p);
		this.jeito = jeito;
		deitada(0, 0);
	}

	@Override
	boolean pedeLugar() {
		return jeito == Jeito.ANEL && tamanhoCheio() >= GRANDE;
	}

	@Override
	boolean cabe() {
		final long agora = mundo.getGameTime();
		GRANDES.removeIf(t -> t > agora || t <= agora - SEGUNDO);
		return GRANDES.size() < CABEM && GRANDES.add(agora);
	}

	@Override
	void pinta(Pincel3D b, Vec3 p) {
		final Vec3 n = eixo(b.parcial), u = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(new Vec3(0, 1, 0)).normalize(), w = n.cross(u);
		final double r = tamanho(b.parcial), f = vida(b.parcial), gira = rolo(b.parcial);
		final int luz = brilho();
		switch (jeito) {
			case ANEL -> {
				final int q = Mth.clamp((int) (tamanhoCheio() * 14), 18, 56); // roda grande tem mais pedras, não pedras maiores
				final double e = Mth.clamp(0.085 * Math.sqrt(r), 0.03, 0.11) * (1.15 - f), meia = Math.PI * r / q;
				for (int i = 0; i < q; i++) {
					final double a = gira + i * Math.PI * 2 / q, pula = (0.5 + 0.5 * Math.sin(i * 2.4)) * Math.sin(Math.min(1, f * 1.3) * Math.PI) * Math.min(0.16 * r, 0.3);
					final Vec3 fora = u.scale(Math.cos(a)).add(w.scale(Math.sin(a))), tan = w.scale(Math.cos(a)).subtract(u.scale(Math.sin(a)));
					final Vec3 deita = fora.scale(0.8).add(n.scale(0.6)), sobe = n.scale(0.8).subtract(fora.scale(0.6));
					final Vec3 pedra = p.add(fora.scale(r)).add(n.scale(pula + e * 0.6));
					final double k = rente(pedra, b.olho);
					b.caixa(pedra, tan.scale(k * meia * (i % 3 == 0 ? 0.95 : 0.72)), sobe.scale(k * e * (i % 2 == 0 ? 1.5 : 0.9)), deita.scale(k * e * 1.2), paleta[2 + i % 3], acesa, luz, opaco());
				}
			}
			case ARO -> aro(b, p, n, u, w, r, Mth.clamp(0.03 * Math.sqrt(r), 0.018, 0.05) * (1.1 - 0.6 * f), gira, Mth.clamp((int) (tamanhoCheio() * 18), 24, 56), luz);
			case CIRCULO -> {
				aro(b, p.add(n.scale(0.02)), n, u, w, r, 0.024, gira, 32, luz);
				aro(b, p.add(n.scale(0.02)), n, u, w, r * 0.68, 0.02, -gira * 1.4, 24, luz);
				for (int i = 0; i < 8; i++) {
					final double a = gira + i * Math.PI / 4, h = r * (0.09 + 0.07 * Math.sin(f * 14 + i * 1.6));
					final Vec3 fora = u.scale(Math.cos(a)).add(w.scale(Math.sin(a))), tan = w.scale(Math.cos(a)).subtract(u.scale(Math.sin(a)));
					b.caixa(p.add(fora.scale(r * 0.84)).add(n.scale(0.02 + h)), tan.scale(r * (i % 2 == 0 ? 0.075 : 0.045)), n.scale(h), fora.scale(r * 0.04), paleta[i % 2 == 0 ? 4 : 3], acesa, luz, opaco());
				}
			}
		}
	}

	private void aro(Pincel3D b, Vec3 p, Vec3 n, Vec3 u, Vec3 w, double r, double e, double gira, int q, int luz) {
		final double meia = Math.PI * r / q * 1.06;
		for (int i = 0; i < q; i++) {
			final double a = gira + i * Math.PI * 2 / q;
			final Vec3 fora = u.scale(Math.cos(a)).add(w.scale(Math.sin(a))), tan = w.scale(Math.cos(a)).subtract(u.scale(Math.sin(a)));
			b.caixa(p.add(fora.scale(r)), tan.scale(meia), n.scale(e), fora.scale(e), paleta[i % 4 == 0 ? 4 : 3], acesa, luz, opaco());
		}
	}
}
