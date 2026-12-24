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
 * <p>
 * Quem não está no Plantel (o rival, o galeto de um adversário) usa as versões com espécie, indivíduo e apelido soltos.
 */
public final class Apelidos {
	/** Tamanho máximo do apelido escrito à mão. */
	public static final int TAMANHO = 20;

	private Apelidos() {}

	/** O fim das chaves de texto que mudam com o sexo do galeto: "m" ou "f". */
	public static String sexo(Individuo i) {
		return i.sexo() == Individuo.Sexo.FEMEA ? "f" : "m";
	}

	private static String especie(String id) {
		final Especie e = DadosGaletocraft.get().especie(id);
		return e == null ? id : e.nome();
	}

	private static boolean pronto(String apelido) {
		return apelido.startsWith("#");
	}

	/** Só o apelido ("Teimoso"), ou "" se ele não tem. */
	public static String apelido(Textos.Lingua l, EquipeTreinador.Guardado g) {
		return apelido(l, g.individuo(), g.memoria().apelido());
	}

	/** O apelido guardado como ele é lido nesta língua: "#teimoso" vira "Teimoso", "Teimosa" ou "Stubborn". */
	public static String apelido(Textos.Lingua l, Individuo i, String apelido) {
		return pronto(apelido) ? Textos.em(l, "apelido." + apelido.substring(1) + "." + sexo(i)) : apelido;
	}

	/** O apelido que cada um lê na língua dele. */
	public static Component apelido(Individuo i, String apelido) {
		return pronto(apelido) ? Textos.t("apelido." + apelido.substring(1) + "." + sexo(i)) : Component.literal(apelido);
	}

	/** O apelido com o artigo ("o Teimoso", "a Teimosa", "the Stubborn"), para a linha de baixo do nome; "" sem apelido. */
	public static String comArtigo(Textos.Lingua l, Individuo i, String apelido) {
		return apelido.isEmpty() ? "" : Textos.em(l, "apelido.artigo." + sexo(i), apelido(l, i, apelido));
	}

	/** Nome completo na língua pedida (servidor): "Taturico, o Teimoso", ou só "Taturico". */
	public static String nome(Textos.Lingua l, EquipeTreinador.Guardado g) {
		return nome(l, g.especie(), g.individuo(), g.memoria().apelido());
	}

	public static String nome(Textos.Lingua l, String especie, Individuo i, String apelido) {
		return apelido.isEmpty() ? especie(especie)
				: Textos.em(l, "apelido.completo." + sexo(i), especie(especie), apelido(l, i, apelido));
	}

	/** Nome completo que cada um lê na língua dele (chat, nome sobre a cabeça, telas). */
	public static Component nome(EquipeTreinador.Guardado g) {
		return nome(g.especie(), g.individuo(), g.memoria().apelido());
	}

	public static Component nome(String especie, Individuo i, String apelido) {
		return apelido.isEmpty() ? Component.literal(especie(especie))
				: Textos.t("apelido.completo." + sexo(i), especie(especie), apelido(i, apelido));
	}

	/** "o Brabo", "a Fera", "the Boss": o artigo já faz parte do nome completo, então sai do que o jogador escreveu. */
	private static final java.util.regex.Pattern ARTIGO = java.util.regex.Pattern.compile("(?i)^(o|a|the)\\s+(?=\\S)");

	/** O apelido escrito à mão, limpo e pronto para guardar: "o Rei do Milho" vira "Rei do Milho". */
	public static String escrito(String texto) {
		return ARTIGO.matcher(limpar(texto)).replaceFirst("");
	}

	/**
	 * Limpa o que o jogador escreveu: sem códigos de cor, sem o "#" dos prontos, sem letra invisível e até {@link #TAMANHO}
	 * letras. Devolve "" se não sobrou nada.
	 */
	public static String limpar(String texto) {
		return limpar(texto, TAMANHO);
	}

	/** Igual, até este tanto de letras. */
	public static String limpar(String texto, int tamanho) {
		if (texto == null)
			return "";
		final StringBuilder sb = new StringBuilder();
		// quebra de linha e tabulação separam palavras, como o espaço
		texto.codePoints().filter(c -> c != '\u00a7' && c != '#').map(c -> Character.isWhitespace(c) ? ' ' : c).forEach(c -> {
			switch (Character.getType(c)) {
				case Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR -> sb.append(' ');
				case Character.CONTROL, Character.FORMAT, Character.PRIVATE_USE, Character.SURROGATE, Character.UNASSIGNED -> {
				}
				default -> sb.appendCodePoint(c);
			}
		});
		final String limpo = sb.toString().strip().replaceAll("\\s+", " ");
		return limpo.codePointCount(0, limpo.length()) <= tamanho ? limpo
				: limpo.substring(0, limpo.offsetByCodePoints(0, tamanho)).strip();
	}
}
