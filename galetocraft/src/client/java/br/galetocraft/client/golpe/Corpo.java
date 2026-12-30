package br.galetocraft.client.golpe;

import java.util.Map;
import java.util.WeakHashMap;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * O que a pancada faz na cor do galeto: clareia por um instante, e depois ele fica com a cor do elemento que o pegou, que vai embora em
 * meio segundo. À noite, a luz do golpe também bate nele.
 */
public final class Corpo {
	/** @param tinta a cor que multiplica a dele @param clarao o quanto clareia (0 a 1) @param luz de 0 a 15 */
	private record Tinta(int cor, float quanto, float clarao, int luz, float desde, int dura) {}

	private static final Map<GaloEntity, Tinta> TINTAS = new WeakHashMap<>();
	/** Quantos ticks dura o clarão: um piscar só, e fraco, para não incomodar quem é sensível. */
	private static final float CLARAO = 2.4f;

	private Corpo() {}

	/** @param quanto de 0 a 1, o quanto da cor pega nele */
	static void tinge(GaloEntity g, int rgb, double quanto, double clarao, int dura) {
		TINTAS.put(g, new Tinta(rgb, (float) quanto, (float) clarao, 13, g.tickCount, dura));
	}

	private static float idade(GaloEntity g, Tinta t, float parcial) {
		return g.tickCount + parcial - t.desde;
	}

	/** A cor que multiplica a dele agora; branco é "nada". */
	public static int cor(GaloEntity g, float parcial) {
		final Tinta t = TINTAS.get(g);
		if (t == null)
			return -1;
		final float i = idade(g, t, parcial), f = i < 0 || i > t.dura ? 0 : t.quanto * (1 - i / t.dura) * Math.min(1, i / 1.5f);
		if (f < 0.01f) {
			if (i > t.dura)
				TINTAS.remove(g);
			return -1;
		}
		return ARGB.color(255, Math.round(Mth.lerp(f, 255, t.cor >> 16 & 255)), Math.round(Mth.lerp(f, 255, t.cor >> 8 & 255)), Math.round(Mth.lerp(f, 255, t.cor & 255)));
	}

	/** O quanto ele clareia agora, de 0 a 1. */
	public static float clareia(GaloEntity g, float parcial) {
		final Tinta t = TINTAS.get(g);
		return t == null ? 0 : t.clarao * Mth.clamp(1 - idade(g, t, parcial) / CLARAO, 0, 1);
	}

	/** A luz do golpe batendo nele, de 0 a 15. */
	public static int luz(GaloEntity g, float parcial) {
		final Tinta t = TINTAS.get(g);
		return t == null ? 0 : (int) (t.luz * Mth.clamp(1 - idade(g, t, parcial) / t.dura, 0, 1));
	}
}
