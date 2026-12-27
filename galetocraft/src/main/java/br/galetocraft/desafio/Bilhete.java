package br.galetocraft.desafio;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.texto.Textos;
import net.minecraft.core.UUIDUtil;

/**
 * Um papelzinho no chapéu do espantalho: tudo o que uma pessoa fez num dia, junto. Guarda números, e não a frase, porque o dono
 * lê na língua dele.
 *
 * @param dia    dia do mundo
 * @param perdeu quantas perdeu antes da primeira vitória do dia
 * @param venceu quantas venceu
 * @param teima  em que dia de tentativa veio a primeira vitória de todas (0 = não foi hoje)
 */
public record Bilhete(UUID quem, String nome, long dia, int perdeu, int venceu, int teima) {
	public static final int CABEM = 20;

	public static final Codec<Bilhete> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("quem").forGetter(Bilhete::quem),
			Codec.STRING.fieldOf("nome").forGetter(Bilhete::nome),
			Codec.LONG.fieldOf("dia").forGetter(Bilhete::dia),
			Codec.INT.optionalFieldOf("perdeu", 0).forGetter(Bilhete::perdeu),
			Codec.INT.optionalFieldOf("venceu", 0).forGetter(Bilhete::venceu),
			Codec.INT.optionalFieldOf("teima", 0).forGetter(Bilhete::teima))
			.apply(i, Bilhete::new));

	/** Quantos jeitos de dizer cada coisa há em {@code ferramentas/idiomas/desafios.json}. */
	private static final int JEITOS = 3;

	/** Anota mais uma Rinha: soma ao papel que essa pessoa já deixou hoje ou espeta um novo no fim, e o mais velho cai. */
	static List<Bilhete> anotar(List<Bilhete> antes, UUID quem, String nome, long dia, boolean venceu, int teima) {
		final List<Bilhete> l = new ArrayList<>(antes);
		Bilhete dele = new Bilhete(quem, nome, dia, 0, 0, 0);
		for (int i = l.size() - 1; i >= 0; i--)
			if (l.get(i).quem().equals(quem) && l.get(i).dia() == dia) {
				dele = l.remove(i);
				break;
			}
		l.add(new Bilhete(quem, nome, dia, dele.perdeu() + (venceu || dele.venceu() > 0 ? 0 : 1), dele.venceu() + (venceu ? 1 : 0), Math.max(dele.teima(), teima)));
		return List.copyOf(l.size() > CABEM ? l.subList(l.size() - CABEM, l.size()) : l);
	}

	/** O que está escrito no papel. Cada pessoa e dia tem um jeito de contar, sempre o mesmo. */
	public String texto(Textos.Lingua lingua) {
		final String jeito = "." + (1 + Math.floorMod(quem.hashCode() * 31 + Long.hashCode(dia), JEITOS));
		if (teima > 1)
			return Textos.em(lingua, "espantalho.bilhete.teimou" + jeito, nome, teima);
		if (venceu > 1)
			return Textos.em(lingua, "espantalho.bilhete.venceu_varias" + jeito, nome, vezes(lingua, venceu));
		if (venceu == 1)
			return perdeu == 0 ? Textos.em(lingua, "espantalho.bilhete.venceu" + jeito, nome)
					: perdeu == 1 ? Textos.em(lingua, "espantalho.bilhete.perdeu_e_venceu" + jeito, nome)
					: Textos.em(lingua, "espantalho.bilhete.perdeu_varias_e_venceu" + jeito, nome, vezes(lingua, perdeu));
		return perdeu == 1 ? Textos.em(lingua, "espantalho.bilhete.perdeu" + jeito, nome)
				: Textos.em(lingua, "espantalho.bilhete.perdeu_varias" + jeito, nome, vezes(lingua, perdeu));
	}

	/** "Hoje", "Ontem", "Há 3 dias". */
	public String quando(Textos.Lingua lingua, long hoje) {
		final long ha = hoje - dia;
		return ha <= 0 ? Textos.em(lingua, "espantalho.quando.hoje") : ha == 1 ? Textos.em(lingua, "espantalho.quando.ontem")
				: Textos.em(lingua, "espantalho.quando.dias", ha);
	}

	/** "duas vezes", "três vezes"... por extenso até dez; depois, com número. */
	private static String vezes(Textos.Lingua lingua, int n) {
		return n <= 10 ? Textos.em(lingua, "espantalho.vezes." + n) : Textos.em(lingua, "espantalho.vezes", n);
	}
}
