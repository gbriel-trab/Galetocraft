package br.galetocraft.captura;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;

/**
 * Nome de guerra: como o apelido aparece. Os prontos são guardados como "#teimoso" e saem de
 * {@code apelido.teimoso.m} / {@code apelido.teimoso.f}; o escrito pelo jogador sai como ele escreveu. O nome inteiro é
 * "Taturico, o Teimoso" (fêmea: "Espinhocó, a Teimosa").
 */
public final class Apelidos {
	/** Tamanho máximo do apelido escrito à mão. */
	public static final int TAMANHO = 20;

	private Apelidos() {}

	private static String sexo(Individuo i) {
		return i.sexo() == Individuo.Sexo.FEMEA ? "f" : "m";
	}

	private static String especie(EquipeTreinador.Guardado g) {
		final Especie e = DadosGaletocraft.get().especie(g.especie());
		return e == null ? g.especie() : e.nome();
	}

	/** Só o apelido ("Teimoso"), ou "" se ele não tem. */
	public static String apelido(Textos.Lingua l, EquipeTreinador.Guardado g) {
		final String a = g.memoria().apelido();
		return a.startsWith("#") ? Textos.em(l, "apelido." + a.substring(1) + "." + sexo(g.individuo())) : a;
	}

	/** Nome completo na língua pedida (servidor): "Taturico, o Teimoso", ou só "Taturico". */
	public static String nome(Textos.Lingua l, EquipeTreinador.Guardado g) {
		return g.memoria().apelido().isEmpty() ? especie(g)
				: Textos.em(l, "apelido.completo." + sexo(g.individuo()), especie(g), apelido(l, g));
	}

	/** Nome completo que cada um lê na língua dele (chat, nome sobre a cabeça, telas). */
	public static Component nome(EquipeTreinador.Guardado g) {
		final String a = g.memoria().apelido();
		if (a.isEmpty())
			return Component.literal(especie(g));
		final String s = sexo(g.individuo());
		return Textos.t("apelido.completo." + s, especie(g),
				a.startsWith("#") ? Textos.t("apelido." + a.substring(1) + "." + s) : Component.literal(a));
	}

	/** Limpa o que o jogador escreveu: sem códigos de cor, sem o "#" dos prontos e até {@link #TAMANHO} letras. */
	public static String limpar(String texto) {
		if (texto == null)
			return "";
		final StringBuilder sb = new StringBuilder();
		texto.codePoints().filter(c -> c != '\u00a7' && c != '#' && !Character.isISOControl(c)).forEach(sb::appendCodePoint);
		final String limpo = sb.toString().strip().replaceAll("\\s+", " ");
		return limpo.codePointCount(0, limpo.length()) <= TAMANHO ? limpo
				: limpo.substring(0, limpo.offsetByCodePoints(0, TAMANHO)).strip();
	}
}
