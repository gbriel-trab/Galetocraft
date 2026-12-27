package br.galetocraft.desafio;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Até onde a fita de um jogador subiu na escada do galinheiro. Vale em qualquer escada do mundo.
 *
 * @param degrau  onde a fita está (0 = no chão)
 * @param recorde o mais alto a que ela já chegou
 * @param proximo o trio que guarda o próximo degrau: fica o mesmo até o jogador lutar, para ele se preparar
 */
public record Altura(int degrau, int recorde, List<Guardado> proximo) {
	public static final Altura CHAO = new Altura(0, 0, List.of());

	public static final Codec<Altura> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("degrau", 0).forGetter(Altura::degrau),
			Codec.INT.optionalFieldOf("recorde", 0).forGetter(Altura::recorde),
			Guardado.CODEC.listOf().optionalFieldOf("proximo", List.of()).forGetter(Altura::proximo))
			.apply(i, Altura::new));

	/** Para o cliente: os números, sem o trio. */
	static final StreamCodec<ByteBuf, Altura> REDE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Altura::degrau, ByteBufCodecs.VAR_INT, Altura::recorde,
			(degrau, recorde) -> new Altura(degrau, recorde, List.of()));

	/** Venceu, sobe um; perdeu, desce um, nunca abaixo do chão. O trio de antes já foi: outro vem guardar o próximo degrau. */
	public Altura depois(boolean venceu) {
		final int agora = venceu ? degrau + 1 : Math.max(0, degrau - 1);
		return new Altura(agora, Math.max(recorde, agora), List.of());
	}

	public Altura com(List<Guardado> trio) {
		return new Altura(degrau, recorde, List.copyOf(trio));
	}
}
