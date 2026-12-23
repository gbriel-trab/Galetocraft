package br.galetocraft.desafio;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;

/**
 * Quem já lutou com um espantalho.
 *
 * @param dias     em quantos dias diferentes ele já veio
 * @param ultimo   o último desses dias
 * @param pago     o dia da última vitória que deu XP e Têmpera (−1 = nunca)
 * @param jaVenceu venceu alguma vez
 */
record Fregues(UUID quem, int dias, long ultimo, long pago, boolean jaVenceu) {
	static final Codec<Fregues> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("quem").forGetter(Fregues::quem),
			Codec.INT.optionalFieldOf("dias", 0).forGetter(Fregues::dias),
			Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Fregues::ultimo),
			Codec.LONG.optionalFieldOf("pago", -1L).forGetter(Fregues::pago),
			Codec.BOOL.optionalFieldOf("ja_venceu", false).forGetter(Fregues::jaVenceu))
			.apply(i, Fregues::new));

	static Fregues novo(UUID quem) {
		return new Fregues(quem, 0, -1, -1, false);
	}

	/** A primeira vitória do dia ainda está valendo? Um dia que já passou não volta a valer se o relógio do mundo andar para trás. */
	boolean vale(long dia) {
		return pago < dia;
	}

	/** Mais uma Rinha neste dia. Só vitória gasta o prêmio do dia. */
	Fregues depois(long dia, boolean venceu) {
		return new Fregues(quem, dias + (dia == ultimo ? 0 : 1), dia, venceu ? Math.max(pago, dia) : pago, jaVenceu || venceu);
	}
}
