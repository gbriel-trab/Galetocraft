package br.galetocraft.client.golpe;

import java.util.function.DoubleFunction;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Uma linha viva entre dois lugares, refeita a cada quadro: o chicote de cipó, a corda de água, a cauda de luz. Quem usa diz por onde ela
 * passa agora ({@code s} de 0, na mão, a 1, na ponta).
 */
final class Cordao extends Peca {
	@FunctionalInterface
	interface Caminho {
		/** A linha neste instante (ticks desde que nasceu), ou null se ainda não existe. */
		DoubleFunction<Vec3> agora(float t);
	}

	private final Caminho caminho;
	private final double grosso;
	private final boolean espinhos;

	Cordao(ClientLevel mundo, String paleta, double grosso, boolean espinhos, Caminho caminho) {
		super(mundo, null, paleta, Vec3.ZERO);
		this.caminho = caminho;
		this.grosso = grosso;
		this.espinhos = espinhos;
	}

	@Override
	boolean tapa() {
		return false;
	}

	@Override
	void pinta(Pincel3D b, Vec3 nada) {
		if (b.passada != Pincel3D.Passada.SOLIDO)
			return;
		final DoubleFunction<Vec3> linha = caminho.agora(vida(b.parcial) * vive());
		if (linha == null)
			return;
		final float cheia = tamanho(b.parcial);
		Vec3 antes = linha.apply(0);
		final double longe = antes.distanceTo(linha.apply(0.5)) + linha.apply(0.5).distanceTo(linha.apply(1));
		final int n = Math.clamp((int) (longe / (grosso * 1.5)), 6, EfeitosDosGolpes.leves() ? 14 : 34);
		for (int i = 1; i <= n; i++) {
			final Vec3 q = linha.apply((double) i / n), d = q.subtract(antes);
			final double r = grosso * cheia * (1.1 - 0.75 * i / n), l = d.length();
			if (l < 1e-4)
				continue;
			final Vec3 e = d.scale(1 / l), lado = Math.abs(e.y) > 0.95 ? new Vec3(1, 0, 0) : e.cross(new Vec3(0, 1, 0)).normalize(), cima = lado.cross(e);
			final double vira = i * 0.7;
			final Vec3 u = lado.scale(Math.cos(vira)).add(cima.scale(Math.sin(vira))), v = u.cross(e), meio = antes.lerp(q, 0.5);
			b.caixa(meio, e.scale(l * 0.58), u.scale(r), v.scale(r), paleta[i == n ? 4 : i % 3 == 0 ? 3 : i % 3 == 1 ? 2 : 1], acesa, brilho(), 1);
			if (espinhos && i % 3 == 0 && i < n)
				b.caixa(meio.add(u.scale(r * 1.7)), e.scale(r * 0.4), u.scale(r * 0.9), v.scale(r * 0.4), paleta[4], acesa, brilho(), 1);
			antes = q;
		}
	}
}
