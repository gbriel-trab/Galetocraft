package br.galetocraft.rasgado;

import java.util.Optional;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/**
 * A mesa em que se juntam os quatro pedaços. O pedaço 0 é o do noroeste, o 1 o do nordeste, o 2 o do sudoeste e o 3 o do sudeste. Cada um está
 * num lugar (0 a 3 = nos cantos da mesa; 4 a 7 = na moldura, no quarto 0 a 3 dela) e girado de zero a três quartos de volta.
 *
 * @param pedacos    um bit para cada pedaço que a pessoa tem
 * @param arrumacao  cinco bits por pedaço: o lugar e o giro
 * @param fechada    os quatro estão certos: o papel é um só
 * @param encaixe    o canto do papel no mundo, quando a pessoa já achou onde ele encaixa
 */
public record Mesa(int pedacos, int arrumacao, boolean fechada, Optional<BlockPos> encaixe) {
	public static final int PEDACOS = 4, LUGARES = 8, MOLDURA = 4;
	public static final Mesa VAZIA = new Mesa(0, 0, false, Optional.empty());

	static final Codec<Mesa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("pedacos").forGetter(Mesa::pedacos), Codec.INT.fieldOf("arrumacao").forGetter(Mesa::arrumacao),
			Codec.BOOL.optionalFieldOf("fechada", false).forGetter(Mesa::fechada), BlockPos.CODEC.optionalFieldOf("encaixe").forGetter(Mesa::encaixe)).apply(i, Mesa::new));
	static final StreamCodec<ByteBuf, Mesa> REDE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Mesa::pedacos, ByteBufCodecs.VAR_INT, Mesa::arrumacao, ByteBufCodecs.BOOL, Mesa::fechada,
			ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Mesa::encaixe, Mesa::new);

	public boolean tem(int pedaco) {
		return (pedacos >> pedaco & 1) != 0;
	}

	public int quantos() {
		return Integer.bitCount(pedacos & 15);
	}

	public int lugar(int pedaco) {
		return arrumacao >> 5 * pedaco & 7;
	}

	/** Quartos de volta no sentido do relógio. */
	public int giro(int pedaco) {
		return arrumacao >> 5 * pedaco + 3 & 3;
	}

	/** Quem está neste lugar, ou -1. */
	public int em(int lugar) {
		return IntStream.range(0, PEDACOS).filter(p -> tem(p) && lugar(p) == lugar).findFirst().orElse(-1);
	}

	public boolean certo(int pedaco) {
		return tem(pedaco) && lugar(pedaco) == MOLDURA + pedaco && giro(pedaco) == 0;
	}

	private Mesa por(int pedaco, int lugar, int giro) {
		return new Mesa(pedacos | 1 << pedaco, arrumacao & ~(31 << 5 * pedaco) | (lugar & 7 | (giro & 3) << 3) << 5 * pedaco, fechada, encaixe);
	}

	/** Mais um pedaço, caído de mau jeito num canto livre da mesa. */
	Mesa ganhar(int pedaco, RandomSource sorte) {
		final int livre = IntStream.range(0, MOLDURA).filter(l -> em(l) < 0).findFirst().orElseThrow();
		return por(pedaco, livre, 1 + sorte.nextInt(3));
	}

	public Mesa girar(int pedaco, int quartos) {
		return por(pedaco, lugar(pedaco), giro(pedaco) + quartos);
	}

	/** Leva o pedaço para este lugar; quem já estava lá vai para o lugar de onde ele saiu. */
	public Mesa levar(int pedaco, int lugar) {
		final int outro = em(lugar), daqui = lugar(pedaco);
		final Mesa m = outro < 0 || outro == pedaco ? this : por(outro, daqui, giro(outro));
		return m.por(pedaco, lugar, giro(pedaco));
	}

	public boolean pronta() {
		return IntStream.range(0, PEDACOS).allMatch(this::certo);
	}

	/** A arrumação que o cliente mandou, se ela é possível: os mesmos pedaços, cada um no seu lugar. Null = não é. */
	@org.jspecify.annotations.Nullable Mesa arrumada(int nova) {
		if (fechada)
			return null;
		final Mesa m = new Mesa(pedacos, nova & 0xFFFFF, false, encaixe);
		int lugares = 0;
		for (int p = 0; p < PEDACOS; p++)
			if (tem(p)) {
				if ((lugares >> m.lugar(p) & 1) != 0)
					return null;
				lugares |= 1 << m.lugar(p);
			}
		return m.pronta() ? m.fechar() : m;
	}

	Mesa fechar() {
		return new Mesa(pedacos, arrumacao, true, encaixe);
	}

	Mesa encaixada(BlockPos canto) {
		return new Mesa(pedacos, arrumacao, true, Optional.of(canto));
	}
}
