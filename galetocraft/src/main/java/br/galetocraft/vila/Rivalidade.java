package br.galetocraft.vila;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * O que uma pessoa já viveu com o aprendiz de uma vila.
 *
 * @param vila      o meio do largo dela
 * @param encontros quantas Rinhas os dois já fizeram, vencendo ou perdendo
 * @param vitorias  quantas delas a pessoa venceu
 * @param dia       o dia da última ({@link br.galetocraft.mundo.Dia})
 * @param roupa     como ele se veste para ela: 0 = o chapéu emprestado, 1 = o lenço, 2 = a roupa de festa. Só muda quando ele sai de casa, e
 *                  não na frente dela, no fim da Rinha
 * @param quem      o nome dele; com a cara ({@link Pessoa#cara}), basta para ele aparecer na estrada, longe da vila
 * @param deu       já entregou o que o povo dele guarda ({@link PovoDoMundo#guarda})
 */
public record Rivalidade(GlobalPos vila, int encontros, int vitorias, long dia, int roupa, Component quem, String cara, boolean deu) {
	/** Quantas roupas ele tem. */
	public static final int ROUPAS = 3;

	static final Codec<Rivalidade> CODEC = RecordCodecBuilder.create(i -> i.group(
			GlobalPos.CODEC.fieldOf("vila").forGetter(Rivalidade::vila),
			Codec.INT.optionalFieldOf("encontros", 0).forGetter(Rivalidade::encontros),
			Codec.INT.optionalFieldOf("vitorias", 0).forGetter(Rivalidade::vitorias),
			Codec.LONG.optionalFieldOf("dia", 0L).forGetter(Rivalidade::dia),
			Codec.INT.optionalFieldOf("roupa", 0).forGetter(Rivalidade::roupa),
			ComponentSerialization.CODEC.optionalFieldOf("quem", Component.empty()).forGetter(Rivalidade::quem),
			Codec.STRING.optionalFieldOf("cara", "").forGetter(Rivalidade::cara),
			Codec.BOOL.optionalFieldOf("deu", false).forGetter(Rivalidade::deu)).apply(i, Rivalidade::new));

	/** O computador de quem joga só precisa da roupa: o resto vai com a conversa. */
	static final StreamCodec<RegistryFriendlyByteBuf, Rivalidade> NA_REDE = StreamCodec.composite(GlobalPos.STREAM_CODEC, Rivalidade::vila, ByteBufCodecs.VAR_INT, Rivalidade::roupa,
			(vila, roupa) -> new Rivalidade(vila, 0, 0, 0, roupa, Component.empty(), "", false));

	static Rivalidade nova(GlobalPos vila, Component quem, String cara) {
		return new Rivalidade(vila, 0, 0, 0, 0, quem, cara, false);
	}

	/** Mais uma Rinha entre os dois, hoje. */
	Rivalidade mais(boolean venceu, long hoje) {
		return new Rivalidade(vila, encontros + 1, vitorias + (venceu ? 1 : 0), hoje, roupa, quem, cara, deu || venceu);
	}

	/** Com a roupa de quem já treinou este tanto. */
	Rivalidade vestida() {
		return new Rivalidade(vila, encontros, vitorias, dia, Math.min(encontros / 2, ROUPAS - 1), quem, cara, deu);
	}

	/** Já virou Galista? */
	boolean ehGalista() {
		return encontros >= Aprendizes.ENCONTROS;
	}

	/** Quantos dias ainda faltam para a próxima. */
	int faltam(long hoje) {
		return encontros == 0 ? 0 : (int) Math.max(0, dia + (ehGalista() ? 1 : Aprendizes.DIAS) - hoje);
	}
}
