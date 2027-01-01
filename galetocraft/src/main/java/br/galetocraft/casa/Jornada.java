package br.galetocraft.casa;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;

/**
 * Uma viagem que saiu deste poleiro, ou a última que voltou (a tela a deixa pronta para repetir).
 *
 * @param regiao para onde
 * @param quem   os galetos da Caixa que foram
 * @param saiu   o dia em que partiram ({@link br.galetocraft.mundo.Dia}): voltam quando ele vira
 * @param voltou já estão de volta
 */
public record Jornada(String regiao, List<UUID> quem, long saiu, boolean voltou) {
	public static final Codec<Jornada> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("regiao").forGetter(Jornada::regiao),
			UUIDUtil.CODEC.listOf().fieldOf("quem").forGetter(Jornada::quem),
			Codec.LONG.fieldOf("saiu").forGetter(Jornada::saiu),
			Codec.BOOL.optionalFieldOf("voltou", false).forGetter(Jornada::voltou)).apply(i, Jornada::new));

	Jornada deVolta() {
		return new Jornada(regiao, quem, saiu, true);
	}
}
