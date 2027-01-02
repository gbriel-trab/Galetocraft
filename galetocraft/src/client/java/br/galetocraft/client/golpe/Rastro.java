package br.galetocraft.client.golpe;

import java.util.function.Supplier;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Tinta de cubinhos que uma coisa deixa por onde passa: a garra, a asa, a bola de fogo. Os cubinhos ficam parados no mundo, quentes no
 * miolo e frios na beira, esfriam pela paleta e somem um a um, de fora para dentro. Segue o corpo quadro a quadro, não tick a tick.
 */
final class Rastro extends Peca {
	private static final int CABEM = 1300;
	private static final class Cela {
		float nasceu, forca;
	}

	private final Supplier<@Nullable Vec3> ponta;
	private final double grosso, minimo;
	private final float cubo;
	private final int dura;
	/** De que tick (dela) até que tick a ponta ainda pinta. */
	private final int pinta;
	private final Long2ObjectOpenHashMap<Cela> celas = new Long2ObjectOpenHashMap<>();
	private @Nullable Vec3 antes, maisAntes;
	private float quando = -1;

	/**
	 * @param ponta onde está o que pinta, a cada quadro (null: agora não se sabe)
	 * @param grosso o raio do traço, em blocos
	 * @param pinta por quantos ticks ele pinta @param dura quantos ticks cada cubinho leva para sumir
	 * @param minimo só pinta quando anda mais depressa que isto (blocos por tick): parado, não suja nada
	 */
	Rastro(ClientLevel mundo, String paleta, Supplier<@Nullable Vec3> ponta, double grosso, int pinta, int dura, double minimo) {
		super(mundo, null, paleta, Vec3.ZERO);
		this.ponta = ponta;
		this.grosso = grosso;
		this.minimo = minimo;
		this.cubo = EfeitosDosGolpes.leves() ? 1 / 8f : 1 / 14f;
		this.pinta = pinta;
		this.dura = dura;
		vive(pinta + dura);
	}

	@Override
	boolean tapa() {
		return false;
	}

	private void suja(Vec3 p, float agora) {
		final double r = grosso;
		final int n = (int) Math.ceil(r / cubo), cx = Mth.floor(p.x / cubo), cy = Mth.floor(p.y / cubo), cz = Mth.floor(p.z / cubo);
		for (int i = -n; i <= n; i++)
			for (int j = -n; j <= n; j++)
				for (int k = -n; k <= n; k++) {
					final double dx = (cx + i + 0.5) * cubo - p.x, dy = (cy + j + 0.5) * cubo - p.y, dz = (cz + k + 0.5) * cubo - p.z, d = 1 - Math.sqrt(dx * dx + dy * dy + dz * dz) / Math.max(r, cubo * 0.8);
					if (d <= 0)
						continue;
					final long chave = chave(cx + i, cy + j, cz + k);
					Cela c = celas.get(chave);
					if (c == null) {
						if (celas.size() >= CABEM)
							return;
						celas.put(chave, c = new Cela());
					}
					if (d >= c.forca) {
						c.forca = (float) d;
						c.nasceu = agora;
					}
				}
	}

	private static long chave(int x, int y, int z) {
		return (x & 0x1FFFFFL) << 42 | (y & 0x1FFFFFL) << 21 | z & 0x1FFFFFL;
	}

	private static int solta(long c, int bits) {
		return (int) (c << 43 - bits >> 43);
	}

	@Override
	void pinta(Pincel3D b, Vec3 nada) {
		if (b.passada != Pincel3D.Passada.SOLIDO)
			return;
		final float agora = vida(b.parcial) * vive();
		if (agora < pinta && agora > quando) {
			final Vec3 p = ponta.get();
			if (p != null) {
				if (antes != null) {
					final double longe = p.distanceTo(antes), vel = longe / Math.max(0.05, agora - quando);
					if (vel > minimo && longe < 4) {
						final Vec3 sai = curva(maisAntes, antes, p);
						final double passos = Math.max(longe, longe * 1.35 * (sai == null ? 0 : 1));
						for (double s = 0; s <= passos; s += cubo * 0.9) {
							final double f = s / Math.max(passos, 1e-6);
							suja(sai == null ? antes.lerp(p, f) : arco(antes, sai, p, f), quando + (float) f * (agora - quando));
						}
					}
				}
				maisAntes = antes;
				antes = p;
			}
			quando = agora;
		}
		final var varre = celas.long2ObjectEntrySet().fastIterator();
		while (varre.hasNext()) {
			final var e = varre.next();
			if (idade(e.getValue(), e.getLongKey(), agora) >= 1)
				varre.remove();
		}
		final int luz = brilho();
		for (var e : celas.long2ObjectEntrySet()) {
			final long k = e.getLongKey();
			final int x = solta(k, 42), y = solta(k, 21), z = solta(k, 0);
			final float v = idade(e.getValue(), k, agora), quente = 1.1f - v * 0.9f - 0.35f * (1 - e.getValue().forca);
			final int cor = b.tinta(paleta, quente > 0.78f ? 4 : quente > 0.45f ? 3 : 2);
			final float px = (float) (x * (double) cubo - b.olho.x), py = (float) (y * (double) cubo - b.olho.y), pz = (float) (z * (double) cubo - b.olho.z);
			if (px * px + py * py + pz * pz < 0.5f)
				continue;
			if (px + cubo < 0 ? !celas.containsKey(chave(x + 1, y, z)) : !celas.containsKey(chave(x - 1, y, z)))
				b.lado(px + cubo < 0 ? 0 : 1, px, py, pz, cubo, Pincel3D.escurece(cor, 0.82f, 255), luz);
			if (py + cubo < 0 ? !celas.containsKey(chave(x, y + 1, z)) : !celas.containsKey(chave(x, y - 1, z)))
				b.lado(py + cubo < 0 ? 2 : 3, px, py, pz, cubo, Pincel3D.escurece(cor, py + cubo < 0 ? 1 : 0.73f, 255), luz);
			if (pz + cubo < 0 ? !celas.containsKey(chave(x, y, z + 1)) : !celas.containsKey(chave(x, y, z - 1)))
				b.lado(pz + cubo < 0 ? 4 : 5, px, py, pz, cubo, Pincel3D.escurece(cor, 0.9f, 255), luz);
		}
	}

	/** Para onde a ponta ia quando passou por {@code b}, vindo de {@code a} e indo para {@code c}; null = em linha reta. */
	private static @Nullable Vec3 curva(@Nullable Vec3 a, Vec3 b, Vec3 c) {
		if (a == null)
			return null;
		final Vec3 corda = c.subtract(b), rumo = c.subtract(a);
		final double l = corda.length(), r = rumo.length();
		if (l < 0.05 || r < 0.05)
			return null;
		final double abre = Math.acos(Mth.clamp(corda.dot(rumo) / (l * r), -1, 1));
		return abre < 0.03 || abre > 1.3 ? null : rumo.scale(l / r * abre / Math.sin(abre)); // voltou de repente: é bico, e não curva
	}

	/** O arco de {@code a} a {@code b} que começa no rumo {@code sai}: a chegada é o espelho da saída. Assim o risco é redondo mesmo com poucos quadros por segundo. */
	private static Vec3 arco(Vec3 a, Vec3 sai, Vec3 b, double f) {
		final Vec3 corda = b.subtract(a), chega = corda.scale(2 * corda.dot(sai) / corda.lengthSqr()).subtract(sai);
		final double f2 = f * f, f3 = f2 * f;
		return a.scale(2 * f3 - 3 * f2 + 1).add(sai.scale(f3 - 2 * f2 + f)).add(b.scale(3 * f2 - 2 * f3)).add(chega.scale(f3 - f2));
	}

	/** De 0 (acabou de nascer) a 1 (sumiu). Os da beira e os sorteados vão antes. */
	private float idade(Cela c, long chave, float agora) {
		final float acaso = Modelo.acaso((int) (chave >> 42), (int) (chave >> 21), (int) chave);
		return (agora - c.nasceu) / (dura * (0.12f + 0.55f * c.forca + 0.33f * acaso));
	}
}
