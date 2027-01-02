package br.galetocraft.client.golpe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import br.galetocraft.dados.Efeitos;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A claridade de um golpe: um halo em degraus, feito de bolas de cubinhos que só somam luz, e o clarão que ele joga no chão em volta.
 * Acende depressa, tem o pico cedo e apaga devagar, como luz de verdade; nunca pisca.
 */
final class Luz extends Peca {
	/** Só cabem tantas ao mesmo tempo: luz demais lava a tela. */
	private static final int CABEM = 14;
	private static final Modelo HALO = Modelo.de("halo");
	/** O quanto cada matéria brilha: fogo, raio e ouro são luz de verdade; água e gelo só refletem; terra e folha, nada. */
	private static final Map<String, Double> BRILHO = Map.of("agua", 0.5, "gelo", 0.65, "ar", 0.3, "som", 0.55, "neutro", 0.4, "escuridao", 0.7, "veneno", 0.6, "terra", 0.0, "planta", 0.35);
	/** Quanto do tamanho do desenho a bola grande ocupa. */
	private static final float CHEIA = 11.8f / 24;
	private static final float CELA = 0.25f;

	private static final List<Luz> ACESAS = new ArrayList<>();

	private final int rgb;
	private final double raio;
	private final float forca;
	private boolean noChao = true, laco;
	private int sobe = 2;
	/** De dia a luz de um golpe quase não se vê; de noite e na caverna ela manda. */
	private float escuro = 1;
	private @Nullable Supplier<Vec3> segue;
	/** As celas claras do chão: x, y, z e a força (0 a 1), em torno de onde a luz está. */
	private List<float[]> celas = List.of();
	/** De cada cela, o bloco em que ela está. */
	private long[] blocos = {};
	private @Nullable Vec3 medida;

	private Luz(ClientLevel mundo, int rgb, Vec3 onde, double raio, double forca) {
		super(mundo, null, "neutro", onde);
		this.rgb = rgb;
		this.raio = raio;
		this.forca = (float) forca;
	}

	/** @param raio até onde o clarão alcança, em blocos @param forca 1 = o de uma pancada boa */
	static Luz acende(Cena c, String paleta, int tom, Vec3 onde, double raio, double forca, int dura) {
		return acende(c.mundo, paleta, tom, onde, raio, c.receita.calmo() ? forca * 0.5 : forca, dura);
	}

	static Luz acende(ClientLevel mundo, String paleta, int tom, Vec3 onde, double raio, double forca, int dura) {
		// acelerada, as pancadas de um golpe em sequência vêm a cada quarto de segundo, e o chão acenderia e apagaria com elas
		final double f = forca * BRILHO.getOrDefault(Efeitos.get().familia(paleta), 1.0) * (EfeitosDosGolpes.calmos() ? 0.4 : 1);
		final Luz l = new Luz(mundo, Efeitos.get().paleta(paleta)[tom], onde, raio, f > 0.05 && EfeitosDosGolpes.quantaLuz(CABEM) ? f : 0);
		l.vive(dura);
		if (l.forca > 0)
			ACESAS.add(l);
		EfeitosDosGolpes.solta(l);
		return l;
	}

	/** A luz que chega neste corpo agora, de 0 a 1: o fogo de um clareia o rosto do outro. */
	static float em(ClientLevel mundo, Vec3 meio, double corpo, float parcial) {
		float f = 0;
		for (int i = ACESAS.size() - 1; i >= 0; i--) {
			final Luz l = ACESAS.get(i);
			if (l.morta() || l.mundo != mundo) {
				ACESAS.remove(i);
				continue;
			}
			final double longe = Math.max(0, Math.sqrt(meio.distanceToSqr(l.x, l.y, l.z)) - corpo) / (l.raio * 1.7);
			if (longe < 1)
				f = Math.max(f, Math.min(1, l.brilha(parcial) * 1.15f) * (float) (1 - longe));
		}
		return f;
	}

	/** Vai junto com alguma coisa. */
	Luz segue(Supplier<Vec3> onde) {
		segue = onde;
		return this;
	}

	/** Em quantos ticks chega ao pico. */
	Luz sobe(int ticks) {
		sobe = Math.max(1, ticks);
		return this;
	}

	/** Fica acesa por igual até perto do fim. */
	Luz firme() {
		laco = true;
		return this;
	}

	/** Só o halo, sem clarear o chão. */
	Luz soNoAr() {
		noChao = false;
		return this;
	}

	boolean acesa() {
		return forca > 0;
	}

	@Override
	void tick() {
		super.tick();
		if (segue != null)
			vai(segue.get());
		if (forca > 0 && (medida == null || medida.distanceToSqr(x, y, z) > 0.09))
			medir();
	}

	private void medir() {
		escuro = 1 - mundo.getMaxLocalRawBrightness(net.minecraft.core.BlockPos.containing(x, y + 0.5, z)) / 15f;
		medida = new Vec3(x, y, z);
		if (!noChao)
			return;
		final List<float[]> c = new ArrayList<>();
		final it.unimi.dsi.fastutil.longs.LongArrayList de = new it.unimi.dsi.fastutil.longs.LongArrayList();
		final double r = raio * 1.25;
		Chao.Piso p = null;
		for (double i = Math.floor((x - r) / CELA) * CELA; i < x + r; i += CELA)
			for (double j = Math.floor((z - r) / CELA) * CELA; j < z + r; j += CELA) {
				final double mx = i + CELA / 2, mz = j + CELA / 2, longe = Math.hypot(mx - x, mz - z);
				if (longe > r)
					continue;
				if (p == null || p.onde().getX() != Mth.floor(mx) || p.onde().getZ() != Mth.floor(mz))
					p = Chao.piso(mundo, mx, y - 0.2, mz);
				if (p == null)
					continue;
				final double d = Math.sqrt(longe * longe + (y - p.alto()) * (y - p.alto()) * 0.6) / r;
				final int degrau = (int) Math.ceil((1 - d) * 5); // em degraus, como tudo aqui
				if (degrau > 0) {
					c.add(new float[] { (float) i, (float) p.alto(), (float) j, degrau / 5f });
					de.add(p.onde().asLong());
				}
			}
		celas = c;
		blocos = de.toLongArray();
	}

	private float brilha(float parcial) {
		final float t = vida(parcial) * vive();
		final float acende = Math.min(1, t / sobe), apaga = laco ? Math.min(1, (vive() - t) / 5) : 1 - Math.max(0, t - sobe) / Math.max(1, vive() - sobe);
		return forca * acende * (laco ? apaga : apaga * apaga);
	}

	@Override
	boolean tapa() {
		return false;
	}

	@Override
	void pinta(Pincel3D b, Vec3 p) {
		if (b.passada != Pincel3D.Passada.LUZ || forca <= 0)
			return;
		final Vec3 onde = segue == null ? p : segue.get();
		final float f = brilha(b.parcial), perto = (float) Mth.clamp((onde.distanceTo(b.olho) - raio * 0.55) / 1.5, 0, 1);
		if (f < 0.02f)
			return;
		if (perto > 0)
			for (int k = 0; k < HALO.quantos(); k++)
				b.claridade(HALO, HALO.quadro(k, 0, false), onde, (float) (raio * 0.52 / CHEIA * (0.85 + 0.15 * f)), cor(rgb, f * perto * (0.3f + 0.7f * escuro) * (0.032f + 0.014f * k)));
		for (int i = 0; i < blocos.length; i++) {
			final float[] c = celas.get(i);
			b.poca((float) (c[0] - b.olho.x), (float) (c[1] - b.olho.y) + 0.011f + Chao.erguido(blocos[i], c[0] + CELA / 2, c[2] + CELA / 2), (float) (c[2] - b.olho.z), CELA, cor(rgb, f * c[3] * c[3] * (0.3f + 0.16f * escuro)));
		}
	}

	private static int cor(int rgb, float quanto) {
		return Mth.clamp((int) (255 * quanto), 0, 255) << 24 | rgb & 0xFFFFFF;
	}
}
