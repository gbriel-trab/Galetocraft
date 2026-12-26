package br.galetocraft.corrida;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.UUID;

import br.galetocraft.texto.Textos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.MutableComponent;

/**
 * A melhor volta de alguém com uma espécie.
 *
 * @param quem      a pessoa (ou um número inventado, para gente de vila)
 * @param nome      o nome dela
 * @param galeto    o nome do galeto
 * @param tempo     em centésimos de segundo
 * @param passagens o tempo em cada porteira, na ordem: a 2, a 3, … e a largada de novo
 * @param desenho   de que desenho da pista ela é ({@link Pista#desenho()}): mudou uma porteira, a marca fica velha
 */
public record Volta(UUID quem, String nome, String galeto, int tempo, List<Integer> passagens, int desenho, byte[] rastro) {
	/** Um passo do galeto é um tique do Minecraft: cinco centésimos. */
	public static final int DO_PASSO = 5;

	static final Codec<Volta> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("quem").forGetter(Volta::quem), Codec.STRING.fieldOf("nome").forGetter(Volta::nome),
			Codec.STRING.fieldOf("galeto").forGetter(Volta::galeto), Codec.INT.fieldOf("tempo").forGetter(Volta::tempo), Codec.INT.listOf().fieldOf("passagens").forGetter(Volta::passagens),
			Codec.INT.fieldOf("desenho").forGetter(Volta::desenho), Codec.BYTE_BUFFER.xmap(Volta::bytes, ByteBuffer::wrap).fieldOf("rastro").forGetter(Volta::rastro)).apply(i, Volta::new));

	private static byte[] bytes(ByteBuffer b) {
		final byte[] v = new byte[b.remaining()];
		b.duplicate().get(v);
		return v;
	}

	/** "0:31,42", no jeito de cada língua. */
	public static MutableComponent texto(int centesimos) {
		return Textos.t("corrida.tempo", centesimos / 6000, dois(centesimos / 100 % 60), dois(centesimos % 100));
	}

	/** "+0,42" ou "−0,42": quanto falta ou sobra. */
	public static MutableComponent diferenca(int centesimos) {
		final int v = Math.abs(centesimos);
		return Textos.t(centesimos > 0 ? "corrida.mais" : "corrida.menos", v / 100, dois(v % 100));
	}

	private static String dois(int n) {
		return n < 10 ? "0" + n : String.valueOf(n);
	}
}
