package br.galetocraft.trabalho.obra;

import java.util.Locale;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

/** A quantas anda uma obra: tirar o mato, levantar, pronta; ou desfazer o que se levantou. */
public enum Fase implements StringRepresentable {
	LIMPAR, LEVANTAR, PRONTA, DESFAZER;

	static final Codec<Fase> CODEC = StringRepresentable.fromEnum(Fase::values);

	/** Há gente trabalhando nela, ou à espera de material? */
	public boolean emObra() {
		return this != PRONTA;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
