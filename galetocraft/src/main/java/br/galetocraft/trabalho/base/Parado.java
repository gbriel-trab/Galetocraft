package br.galetocraft.trabalho.base;

import java.util.Locale;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;

/** Por que um posto está parado: um desenho por cima dele e uma frase para quem olha, que diz o que fazer. */
public enum Parado implements StringRepresentable {
	/** Ninguém da base que esteja livre sabe este trabalho. */
	SEM_GENTE,
	/** O que ele faz não cabe mais em lugar nenhum. */
	CHEIO,
	/** Falta água encostada. */
	SEM_AGUA,
	/** Falta material nos baús. */
	SEM_MATERIAL,
	/** Falta dizer o que fazer: a pedra de amostra, a muda, a planta da obra. */
	SEM_PEDIDO,
	/** Está tudo feito, de vez. */
	PRONTO,
	/** Nada a fazer por enquanto: a roça está crescendo, a fornalha está vazia. */
	ESPERANDO,
	/** Quem trabalha aqui está dormindo: volta de manhã. */
	DORMINDO,
	/** Alguém desligou. */
	DESLIGADO;

	static final Codec<Parado> CODEC = StringRepresentable.fromEnum(Parado::values);

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}

	public Component frase() {
		return Textos.t("trabalho.parado." + id());
	}

	/** O desenho de 16 x 16 (sprite de interface). */
	public Identifier desenho() {
		return GaletocraftMod.id("trabalho/parado/" + id());
	}
}
