package br.galetocraft.vila;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Quem é uma pessoa das vilas ou da estrada. A roupa, o nome e o cumprimento dela são do mesmo povo, more ela onde morar.
 *
 * @param corpo qual dos corpos do ofício é o dela. Quem é de um povo do mundo tem aqui o que se parece mais com ela
 * @param cara  "estepe/estepe_3": o povo e o desenho dela ({@link PovoDoMundo.Corpo}); vazia = a gente de sempre
 */
public record Pessoa(Oficio oficio, int corpo, String cara, Component nome) {
	static final Codec<Pessoa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Oficio::de, Oficio::id).fieldOf("oficio").forGetter(Pessoa::oficio),
			Codec.INT.fieldOf("corpo").forGetter(Pessoa::corpo), Codec.STRING.optionalFieldOf("cara", "").forGetter(Pessoa::cara),
			ComponentSerialization.CODEC.fieldOf("nome").forGetter(Pessoa::nome)).apply(i, Pessoa::new));
	static final StreamCodec<RegistryFriendlyByteBuf, Pessoa> NA_REDE = StreamCodec.composite(ByteBufCodecs.STRING_UTF8.map(Oficio::de, Oficio::id), Pessoa::oficio,
			ByteBufCodecs.VAR_INT, Pessoa::corpo, ByteBufCodecs.STRING_UTF8, Pessoa::cara, ComponentSerialization.STREAM_CODEC, Pessoa::nome, Pessoa::new);

	/** De que povo do mundo ela é; vazio = a gente de sempre. */
	public String povo() {
		return povo(cara);
	}

	public static String povo(String cara) {
		return cara.substring(0, Math.max(0, cara.indexOf('/')));
	}
}
