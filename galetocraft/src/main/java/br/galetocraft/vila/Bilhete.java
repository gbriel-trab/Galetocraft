package br.galetocraft.vila;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Um papel pregado no quadro: o que falta fazer, quem pediu e, se é uma encomenda, para onde ela vai.
 *
 * @param nivel de que nível do trabalho se precisa (1 nos outros tipos)
 * @param casa  o bloco da casa de quem pediu, e a vaga dela
 */
public record Bilhete(Coisa coisa, int nivel, Pessoa quem, BlockPos casa, int vaga, Optional<Destino> destino) {
	/** A vila que espera a caixa: o meio do largo dela e o nome. */
	public record Destino(BlockPos praca, Component nome) {
		static final Codec<Destino> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("praca").forGetter(Destino::praca),
				ComponentSerialization.CODEC.fieldOf("nome").forGetter(Destino::nome)).apply(i, Destino::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Destino> NA_REDE = StreamCodec.composite(BlockPos.STREAM_CODEC, Destino::praca, ComponentSerialization.STREAM_CODEC, Destino::nome,
				Destino::new);
	}

	static final Codec<Bilhete> CODEC = RecordCodecBuilder.create(i -> i.group(Coisa.CODEC.fieldOf("coisa").forGetter(Bilhete::coisa), Codec.INT.optionalFieldOf("nivel", 1).forGetter(Bilhete::nivel),
			Pessoa.CODEC.fieldOf("quem").forGetter(Bilhete::quem), BlockPos.CODEC.fieldOf("casa").forGetter(Bilhete::casa), Codec.INT.fieldOf("vaga").forGetter(Bilhete::vaga),
			Destino.CODEC.optionalFieldOf("destino").forGetter(Bilhete::destino)).apply(i, Bilhete::new));
	static final StreamCodec<RegistryFriendlyByteBuf, Bilhete> NA_REDE = StreamCodec.composite(Coisa.NA_REDE, Bilhete::coisa, ByteBufCodecs.VAR_INT, Bilhete::nivel, Pessoa.NA_REDE, Bilhete::quem,
			BlockPos.STREAM_CODEC, Bilhete::casa, ByteBufCodecs.VAR_INT, Bilhete::vaga, ByteBufCodecs.optional(Destino.NA_REDE), Bilhete::destino, Bilhete::new);

	public Pedido pedido() {
		return Pedido.de(coisa);
	}

	public int paga() {
		return pedido().paga(nivel);
	}
}
