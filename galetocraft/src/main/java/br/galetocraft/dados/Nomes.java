package br.galetocraft.dados;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Nomenclatura própria do Galetocraft (decisão do dono em 21/11). O banco de design continua com os nomes
 * técnicos (Comum, Queimadura, HP, energia...); aqui eles viram os nomes que o jogador vê.
 * <ul>
 * <li>Treinador → <b>Galista</b>; Equipe → <b>Bando</b>; Reservas → <b>Plantel</b>; selvagem → <b>indomado</b></li>
 * <li>HP → <b>Vigor</b>; Velocidade → <b>Agilidade</b>; Energia → <b>Fôlego</b></li>
 * <li>Queimadura → <b>Chamusca</b>; Paralisia → <b>Choque</b> (paralisado → em choque)</li>
 * <li>Comum/Raro/Épico/Mítico/Lendário → <b>Caipira/Raçudo/Campeão/Encantado/Lenda</b></li>
 * </ul>
 * Use só para EXIBIR. Comparações de regra continuam com os valores do banco.
 */
public final class Nomes {
	public static final String GALISTA = "Galista", BANDO = "Bando", PLANTEL = "Plantel", INDOMADO = "indomado";
	public static final String VIGOR = "Vigor", AGILIDADE = "Agilidade", FOLEGO = "Fôlego";
	/** Sigla do custo de fôlego dos golpes ("25 Fôl"). */
	public static final String SIGLA_FOLEGO = "Fôl";

	private Nomes() {}

	/** Raridade do banco → nome do jogo. "Lendário Original" vira "Lenda Original". */
	public static String raridade(String r) {
		if (r == null)
			return "";
		if (r.startsWith("Lendário"))
			return "Lenda" + r.substring("Lendário".length());
		return switch (r) {
			case "Comum" -> "Caipira";
			case "Raro" -> "Raçudo";
			case "Épico" -> "Campeão";
			case "Mítico" -> "Encantado";
			default -> r;
		};
	}

	/** Raridade do banco → nome do jogo, na língua de quem lê. */
	public static String raridade(Lingua l, String r) {
		if (r == null)
			return "";
		final String chave = switch (r) {
			case "Épico" -> "epico";
			case "Mítico" -> "mitico";
			case "Lendário" -> "lendario";
			case "Lendário Original" -> "lendario_original";
			default -> r.toLowerCase(Locale.ROOT);
		};
		return Textos.dado(l, "raridade." + chave, raridade(r));
	}

	/** Categoria do golpe no banco ("fisico", "magico", "suporte"; nenhuma = suporte) → nome do jogo, na língua de quem lê. */
	public static String categoria(Lingua l, String c) {
		return Textos.em(l, "categoria." + (c == null ? "suporte" : c));
	}

	/** Ala da Galeria no banco ("Couraçados") → nome na língua de quem lê. */
	public static String ala(Lingua l, String ala) {
		return Textos.dado(l, "ala." + ala.toLowerCase(Locale.ROOT).replace('ç', 'c').replace('í', 'i'), ala);
	}

	/** Estado negativo do banco → nome do jogo, na língua de quem lê. */
	public static String estado(Lingua l, String e) {
		return e == null ? "" : Textos.dado(l, "estado." + e.toLowerCase(Locale.ROOT), estado(e));
	}

	/** O que o estado negativo faz, na língua de quem lê. */
	public static String estadoTexto(Lingua l, String e) {
		return e == null ? "" : Textos.dado(l, "estado." + e.toLowerCase(Locale.ROOT) + ".texto", DadosGaletocraft.get().descricaoEstado(e));
	}

	/** Estado negativo do banco → nome do jogo. */
	public static String estado(String e) {
		if (e == null)
			return "";
		return switch (e) {
			case "Queimadura" -> "Chamusca";
			case "Paralisia" -> "Choque";
			default -> e;
		};
	}

	/** "da Chamusca", "do Choque"... */
	public static String doEstado(String e) {
		return ("Queimadura".equals(e) || "Tontura".equals(e) ? "da " : "do ") + estado(e);
	}

	private record Troca(Pattern padrao, String novo) {}

	private static Troca t(String regex, String novo) {
		return new Troca(Pattern.compile(regex, Pattern.UNICODE_CHARACTER_CLASS), novo);
	}

	/**
	 * Trocas em texto livre (descrições de golpes, passivas e estados). A ordem importa: primeiro as frases
	 * em que o gênero muda (a energia → o fôlego), depois a palavra solta.
	 */
	private static final List<Troca> TROCAS = List.of(
			t("\\btoda a energia\\b", "todo o fôlego"),
			t("\\bsua energia\\b", "seu fôlego"), t("\\bSua energia\\b", "Seu fôlego"),
			t("\\bda energia\\b", "do fôlego"), t("\\bna energia\\b", "no fôlego"), t("\\bpela energia\\b", "pelo fôlego"),
			t("\\ba energia\\b", "o fôlego"), t("\\bA energia\\b", "O fôlego"),
			t("\\benergia própria\\b", "fôlego próprio"), t("\\benergia adversária\\b", "fôlego adversário"),
			t("\\benergia(?! vegetal)\\b", "fôlego"), t("\\bEnergia\\b", "Fôlego"),
			t("\\bQueimadura\\b", "Chamusca"), t("\\bqueimadura\\b", "chamusca"),
			t("\\bQueimado\\b", "Chamuscado"), t("\\bqueimado\\b", "chamuscado"),
			t("\\ba Paralisia\\b", "o Choque"), t("\\bda Paralisia\\b", "do Choque"), t("\\bna Paralisia\\b", "no Choque"),
			t("\\bParalisia\\b", "Choque"), t("\\bparalisia\\b", "choque"),
			t("\\b[Pp]aralisad[oa]s?\\b", "em choque"),
			t("\\bHP\\b", "Vigor"),
			t("\\bVelocidade\\b", "Agilidade"), t("\\bvelocidade\\b", "agilidade"),
			t("\\bselvagens\\b", "indomados"), t("\\bselvagem\\b", "indomado"),
			t("\\bda equipe\\b", "do bando"), t("\\bna equipe\\b", "no bando"), t("\\bsua equipe\\b", "seu bando"),
			t("\\ba equipe\\b", "o bando"), t("\\bequipe\\b", "bando"));

	/** Aplica a nomenclatura do jogo num texto vindo do banco. */
	public static String texto(String s) {
		if (s == null || s.isEmpty())
			return s;
		for (Troca tr : TROCAS)
			s = tr.padrao.matcher(s).replaceAll(Matcher.quoteReplacement(tr.novo));
		return s;
	}
}
