package br.galetocraft.foto;

import java.util.Locale;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** As doze cenas do álbum: momentos que acontecem sozinhos no mundo, e que só valem para quem está lá com a máquina. Quando valem: {@link Olhar#cenas}. */
public enum Cena implements StringRepresentable {
	/** Dormindo no poleiro. */
	SONO,
	/** Dois compadres dançando. */
	PAR,
	/** O Vagaló aceso no escuro. */
	LUZ,
	/** No meio de um serviço. */
	TRABALHO,
	/** Cantando enquanto o sol nasce. */
	AURORA,
	/** A Revoada de passagem. */
	REVOADA,
	/** Um galeto e alguém da vila, lado a lado. */
	AMIZADE,
	/** Na chuva ou na água. */
	BANHO,
	/** Voando. */
	NO_AR,
	/** Um chefe de perto. */
	CARA,
	/** Cantando na lua cheia. */
	SERENATA,
	/** Na neve. */
	NEVE;

	public static final Codec<Cena> CODEC = StringRepresentable.fromEnum(Cena::values);
	public static final StreamCodec<ByteBuf, Cena> REDE = ByteBufCodecs.idMapper(ByIdMap.continuous(Cena::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Cena::ordinal);

	/** O nome dela nos textos ("foto.cena.sono" e "foto.cena.sono.dica"). */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}
}
