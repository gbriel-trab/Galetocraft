package br.galetocraft.captura;

import java.util.List;

import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * O nome e a cor de uma família de galetos. Cada um leva a sua escrita na {@link Linhagem}, e quem nasce dele já nasce com ela.
 *
 * @param nome um dos {@link #PRONTOS}, com "#" na frente, ou o que a pessoa escreveu; "" = nenhuma
 * @param cor  o lugar dela em {@link #CORES}
 */
public record Familia(String nome, int cor) {
	public static final Familia NENHUMA = new Familia("", 0);

	/** Os nomes que o jogo oferece ({@code familia.nome.<id>} nos textos). */
	public static final List<String> PRONTOS = List.of("trovoada", "ventania", "brasa", "mare", "aurora", "geada", "montanha", "bambu", "crista", "espora", "penacho",
			"tambor", "estrela", "cometa", "ouro", "sereno");
	/** As cores da fita, todas legíveis sobre a madeira e sobre o papel. */
	public static final int[] CORES = { 0xFFD9A028, 0xFFC8402E, 0xFFD96A9A, 0xFF8E5CC8, 0xFF3F7FD0, 0xFF2FA39A, 0xFF4FA046, 0xFFB07A48 };

	public static final Codec<Familia> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("nome").forGetter(Familia::nome),
			Codec.INT.optionalFieldOf("cor", 0).forGetter(Familia::cor))
			.apply(i, Familia::new));

	public boolean tem() {
		return !nome.isEmpty();
	}

	public int tinta() {
		return CORES[Math.floorMod(cor, CORES.length)];
	}

	/** Só o nome: "Trovoada". */
	public String curto(Lingua l) {
		return nome.startsWith("#") ? Textos.em(l, "familia.nome." + nome.substring(1)) : nome;
	}

	/** Como se diz: "Família Trovoada". */
	public String completo(Lingua l) {
		return Textos.em(l, "familia.completo", curto(l));
	}
}
