package br.galetocraft.client.golpe;

import java.util.Map;
import java.util.WeakHashMap;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * O que a pancada faz na cor do galeto: clareia por um instante, e depois ele fica com a cor do elemento que o pegou, que vai embora em
 * meio segundo. À noite, a luz do golpe também bate nele. Quem prepara um golpe acende aos poucos, e apaga quando o solta.
 */
public final class Corpo {
	/** @param tinta a cor que multiplica a dele @param clarao o quanto clareia (0 a 1) @param luz de 0 a 15 */
	private record Tinta(int cor, float quanto, float clarao, int luz, float desde, int dura, boolean junta) {}
	/** Em quantos ticks a força que ele juntou se solta. */
	private static final int SOLTA = 4;

	private static final Map<GaloEntity, Tinta> TINTAS = new WeakHashMap<>();
	/** Quantos ticks dura o clarão: um piscar só, e fraco, para não incomodar quem é sensível. */
	private static final float CLARAO = 2.4f;

	private Corpo() {}

	/** @param quanto de 0 a 1, o quanto da cor pega nele */
	static void tinge(GaloEntity g, int rgb, double quanto, double clarao, int dura) {
		TINTAS.put(g, new Tinta(rgb, (float) quanto, (float) clarao, 13, g.tickCount, dura, false));
	}

	/** Ele junta força por tantos ticks: a cor e a luz sobem devagar e se soltam de uma vez. */
	static void junta(GaloEntity g, int rgb, double quanto, int dura) {
		TINTAS.put(g, new Tinta(rgb, (float) quanto, 0.16f, 12, g.tickCount, dura + SOLTA, true));
	}

	/** O quanto da força já está nele: sobe em curva e cai de uma vez. */
	private static float cheio(Tinta t, float i) {
		final float f = Mth.clamp(i / (t.dura - SOLTA), 0, 1);
		return i < 0 ? 0 : f * f * Mth.clamp((t.dura - i) / SOLTA, 0, 1);
	}

	private static float idade(GaloEntity g, Tinta t, float parcial) {
		return g.tickCount + parcial - t.desde;
	}

	/** A cor que multiplica a dele agora; branco é "nada". */
	public static int cor(GaloEntity g, float parcial) {
		final Tinta t = TINTAS.get(g);
		if (t == null)
			return -1;
		final float i = idade(g, t, parcial), f = i < 0 || i > t.dura ? 0 : t.junta ? t.quanto * cheio(t, i) : t.quanto * (1 - i / t.dura) * Math.min(1, i / 1.5f);
		if (f < 0.01f) {
			if (i > t.dura || i < -5)
				TINTAS.remove(g);
			return -1;
		}
		return ARGB.color(255, Math.round(Mth.lerp(f, 255, t.cor >> 16 & 255)), Math.round(Mth.lerp(f, 255, t.cor >> 8 & 255)), Math.round(Mth.lerp(f, 255, t.cor & 255)));
	}

	/** O quanto ele clareia agora, de 0 a 1. */
	public static float clareia(GaloEntity g, float parcial) {
		final Tinta t = TINTAS.get(g);
		return t == null ? 0 : t.junta ? t.clarao * cheio(t, idade(g, t, parcial)) : t.clarao * Mth.clamp(1 - idade(g, t, parcial) / CLARAO, 0, 1);
	}

	/** A luz do golpe batendo nele, de 0 a 15: a da pancada que levou e a do que está aceso por perto. */
	public static int luz(GaloEntity g, float parcial) {
		final Tinta t = TINTAS.get(g);
		final int perto = g.level() instanceof net.minecraft.client.multiplayer.ClientLevel mundo ? (int) (14 * Luz.em(mundo, g.position().add(0, g.alturaDoDesenho() * 0.5, 0), g.getBbWidth() * 0.5, parcial)) : 0;
		return Math.max(perto, t == null ? 0 : t.junta ? (int) (t.luz * cheio(t, idade(g, t, parcial))) : (int) (t.luz * Mth.clamp(1 - idade(g, t, parcial) / t.dura, 0, 1)));
	}
}
