package br.galetocraft.rasgado;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * O que esta pessoa já desenterrou.
 *
 * @param quais   um bit para cada tesouro
 * @param quantos quantos baús já abriu
 * @param balaio  o último dia em que um balaio lhe deu um pedaço
 * @param revoada o dia da última Revoada que lhe deixou um
 * @param mala    o último dia em que a troca com um mascate veio embrulhada num
 */
public record Achados(int quais, int quantos, long balaio, long revoada, long mala) {
	static final Achados NENHUM = new Achados(0, 0, 0, 0, 0);
	static final Codec<Achados> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("quais", 0).forGetter(Achados::quais), Codec.INT.optionalFieldOf("quantos", 0).forGetter(Achados::quantos),
			Codec.LONG.optionalFieldOf("balaio", 0L).forGetter(Achados::balaio), Codec.LONG.optionalFieldOf("revoada", 0L).forGetter(Achados::revoada),
			Codec.LONG.optionalFieldOf("mala", 0L).forGetter(Achados::mala)).apply(i, Achados::new));
	static final StreamCodec<ByteBuf, Achados> REDE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Achados::quais, ByteBufCodecs.VAR_INT, Achados::quantos, (a, b) -> new Achados(a, b, 0, 0, 0));

	public boolean tem(int tesouro) {
		return (quais >> tesouro & 1) != 0;
	}

	Achados com(int tesouro) {
		return new Achados(quais | 1 << tesouro, quantos + 1, balaio, revoada, mala);
	}

	Achados doBalaio(long dia) {
		return new Achados(quais, quantos, dia, revoada, mala);
	}

	Achados daRevoada(long dia) {
		return new Achados(quais, quantos, balaio, dia, mala);
	}

	Achados daMala(long dia) {
		return new Achados(quais, quantos, balaio, revoada, dia);
	}
}
