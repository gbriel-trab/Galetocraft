package br.galetocraft.desafio;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** O que a tela mostra de um galeto do outro lado: a espécie, o nível e o nome de guerra. Os golpes ficam em segredo. */
public record Ficha(UUID id, String especie, int nivel, boolean femea, String apelido) {
	public static final StreamCodec<RegistryFriendlyByteBuf, Ficha> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Ficha::id,
			ByteBufCodecs.stringUtf8(64), Ficha::especie, ByteBufCodecs.VAR_INT, Ficha::nivel, ByteBufCodecs.BOOL, Ficha::femea,
			ByteBufCodecs.stringUtf8(64), Ficha::apelido, Ficha::new);

	public static Ficha de(Guardado g) {
		return new Ficha(g.id(), g.especie(), g.individuo().nivel(), g.individuo().sexo() == Individuo.Sexo.FEMEA, g.memoria().apelido());
	}

	/** Só quem ainda existe no jogo: espécie que saiu do mod não aparece nem luta. */
	static List<Guardado> queExistem(List<Guardado> galetos) {
		return galetos.stream().filter(g -> DadosGaletocraft.get().especie(g.especie()) != null).toList();
	}
}
