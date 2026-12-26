package br.galetocraft.galo;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.network.chat.MutableComponent;

/**
 * Quanto pesa cada galeto: o peso da espécie, até um quarto para mais ou para menos. Sai do Sangue com que ele nasceu: nunca muda, e vale
 * até para quem já estava no Plantel antes de existir balança. Não dá força, não muda preço e não aparece na captura: é conversa de
 * largo ({@code balanca.Balanca}), a ficha dele e os pedidos do quadro. Contado em cem gramas: 81 = 8,1 kg.
 */
public final class Peso {
	/** Até onde ele varia, para cima e para baixo. */
	private static final double VARIA = 0.25;

	private Peso() {}

	public static int de(Especie e, Individuo ind) {
		return (int) Math.round(e.pesoKg() * 10 * (1 - VARIA + 2 * VARIA * lugar(ind)));
	}

	public static int de(String especie, Individuo ind) {
		return de(DadosGaletocraft.get().especie(especie), ind);
	}

	/** O mais leve e o mais pesado que um desta espécie pode ser. */
	public static int menor(Especie e) {
		return (int) Math.round(e.pesoKg() * 10 * (1 - VARIA));
	}

	public static int maior(Especie e) {
		return (int) Math.round(e.pesoKg() * 10 * (1 + VARIA));
	}

	/** De cada um, quantos desta espécie pesam de tantos a tantos quilos (0 = nenhum, 1 = todos). */
	public static double quantos(Especie e, double de, double ate) {
		return abaixo(ate / e.pesoKg()) - abaixo(de / e.pesoKg());
	}

	/** Este pesa de tantos a tantos quilos? */
	public static boolean cabe(Guardado g, double de, double ate) {
		final int peso = de(g.especie(), g.individuo());
		return peso >= Math.round(de * 10) && peso <= Math.round(ate * 10);
	}

	/** Quantos pesam menos que tantas vezes o peso da espécie: a mesma conta de {@link #lugar}, somada. */
	private static double abaixo(double vezes) {
		final double t = Math.clamp((vezes - 1 + VARIA) / (2 * VARIA), 0, 1);
		return t < 0.5 ? 2 * t * t : 1 - 2 * (1 - t) * (1 - t);
	}

	/** Onde ele cai entre o mais leve (0) e o mais pesado (1): a média de dois dados, então quase todos ficam perto do meio e as pontas são raras. */
	static double lugar(Individuo ind) {
		long semente = 1;
		for (Atributo a : Atributo.values())
			semente = semente * 41 + ind.sangue(a);
		return (dado(semente) + dado(~semente)) / 2;
	}

	/** Um número de 0 a 1 que só depende da semente (a mistura do MurmurHash3): escrito aqui para nunca mudar com a versão do Java. */
	private static double dado(long x) {
		x = (x ^ x >>> 33) * 0xFF51AFD7ED558CCDL;
		x = (x ^ x >>> 33) * 0xC4CEB9FE1A85EC53L;
		return ((x ^ x >>> 33) >>> 11) * 0x1.0p-53;
	}

	/** "8,1 kg" (em inglês, "8.1 kg"), na língua de quem lê. */
	public static MutableComponent texto(int peso) {
		return Textos.t("peso.kg", peso / 10, peso % 10);
	}

	public static String escrito(Lingua l, int peso) {
		return Textos.em(l, "peso.kg", peso / 10, peso % 10);
	}
}
