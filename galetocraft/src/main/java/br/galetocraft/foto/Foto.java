package br.galetocraft.foto;

import java.util.Locale;
import java.util.Optional;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * Uma foto do álbum. Não há imagem guardada: só quem saiu nela, como, onde e quando, em poucas dezenas de bytes. O jogo desenha a foto de
 * novo cada vez que alguém a abre ({@code client.foto.Revelar}).
 *
 * @param fundo   a terra que aparece atrás: o povo da vila ("edo") ou um tipo de mato ("savana", {@link Fundos})
 * @param nome    como ele se chama (vazio = era do mato)
 * @param lugar   o nome do lugar, em chaves de texto: "biome.minecraft.plains", ou a da vila e a do nome dela separadas por "|"
 * @param cena    uma das doze cenas, se era uma
 * @param outro   quem mais saiu: a espécie do par, ou o corpo da pessoa (vazio = ninguém)
 */
public record Foto(String especie, Pose pose, String fundo, Hora hora, Clima clima, boolean dourada, String nome, String lugar, int dia, Optional<Cena> cena, String outro) {
	/** A luz do momento. */
	public enum Hora implements StringRepresentable {
		AMANHECER, DIA, TARDE, NOITE;

		static final Codec<Hora> CODEC = StringRepresentable.fromEnum(Hora::values);
		static final StreamCodec<ByteBuf, Hora> REDE = ByteBufCodecs.idMapper(ByIdMap.continuous(Hora::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Hora::ordinal);

		/** A luz deste ponto do dia (0 a 23999): o sol nasce no 23000 e se põe perto do 12500. */
		public static Hora de(long relogio) {
			final long t = Math.floorMod(relogio, 24000L);
			return t >= 22800 || t < 1000 ? AMANHECER : t < 11400 ? DIA : t < 13200 ? TARDE : NOITE;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public enum Clima implements StringRepresentable {
		LIMPO, CHUVA, NEVE;

		static final Codec<Clima> CODEC = StringRepresentable.fromEnum(Clima::values);
		static final StreamCodec<ByteBuf, Clima> REDE = ByteBufCodecs.idMapper(ByIdMap.continuous(Clima::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Clima::ordinal);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	static final Codec<Foto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("especie").forGetter(Foto::especie), Pose.CODEC.fieldOf("pose").forGetter(Foto::pose),
			Codec.STRING.fieldOf("fundo").forGetter(Foto::fundo), Hora.CODEC.optionalFieldOf("hora", Hora.DIA).forGetter(Foto::hora), Clima.CODEC.optionalFieldOf("clima", Clima.LIMPO).forGetter(Foto::clima),
			Codec.BOOL.optionalFieldOf("dourada", false).forGetter(Foto::dourada), Codec.STRING.optionalFieldOf("nome", "").forGetter(Foto::nome), Codec.STRING.optionalFieldOf("lugar", "").forGetter(Foto::lugar),
			Codec.INT.optionalFieldOf("dia", 0).forGetter(Foto::dia), Cena.CODEC.optionalFieldOf("cena").forGetter(Foto::cena), Codec.STRING.optionalFieldOf("outro", "").forGetter(Foto::outro)).apply(i, Foto::new));
	public static final StreamCodec<ByteBuf, Foto> REDE = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Foto::especie, Pose.REDE, Foto::pose, ByteBufCodecs.STRING_UTF8, Foto::fundo, Hora.REDE, Foto::hora,
			Clima.REDE, Foto::clima, ByteBufCodecs.BOOL, Foto::dourada, ByteBufCodecs.STRING_UTF8, Foto::nome, ByteBufCodecs.STRING_UTF8, Foto::lugar, ByteBufCodecs.VAR_INT, Foto::dia,
			ByteBufCodecs.optional(Cena.REDE), Foto::cena, ByteBufCodecs.STRING_UTF8, Foto::outro, Foto::new);

	/** Ainda dá para revelar? Um mundo mexido por fora pode trazer uma espécie que não existe. */
	public boolean inteira() {
		return DadosGaletocraft.get().especie(especie) != null;
	}

	/** A mesma foto, fora de uma cena: quando ela só vale como retrato. */
	public Foto semCena() {
		return cena.isEmpty() ? this : new Foto(especie, pose, fundo, hora, clima, dourada, nome, lugar, dia, Optional.empty(), "");
	}

	/** Como se chama quem saiu nela. */
	public String quem() {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return !nome.isEmpty() ? nome : e != null ? e.nome() : especie;
	}

	/** O lugar escrito para quem lê. */
	public Component onde() {
		final int meio = lugar.indexOf('|');
		return lugar.isEmpty() ? Component.empty() : meio < 0 ? Component.translatable(lugar)
				: Component.translatable(lugar.substring(0, meio), Component.translatable(lugar.substring(meio + 1)));
	}

	/** O nome de uma vila (a chave da frase e, dentro dela, a do lugar) em poucas letras. */
	static String lugar(Component nome) {
		if (!(nome.getContents() instanceof TranslatableContents t))
			return "";
		return t.getArgs().length > 0 && t.getArgs()[0] instanceof Component c && c.getContents() instanceof TranslatableContents dentro ? t.getKey() + "|" + dentro.getKey() : t.getKey();
	}
}
