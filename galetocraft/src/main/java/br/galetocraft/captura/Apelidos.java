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
 * O <b>nome próprio</b> ({@link Renomear}) mora no mesmo texto, na frente e entre sinais de igual: "=Bolinha=#teimoso". Ele toma o
 * lugar do nome da espécie: "Bolinha, o Teimoso", ou só "Bolinha". Assim ele vai junto a todo lugar aonde o apelido já ia (a Rinha
 * contra um amigo, o espantalho, a taça).
 * <p>
 * Quem não está no Plantel (o rival, o galeto de um adversário) usa as versões com espécie, indivíduo e apelido soltos.
 */
public final class Apelidos {
	/** Tamanho máximo do apelido escrito à mão. */
	public static final int TAMANHO = 20;

	/** Os apelidos com a cara de cada espécie ({@code galetocraft_dados/apelidos.json}), em cada língua. */
	private static final java.util.Map<String, java.util.Map<Textos.Lingua, java.util.List<String>>> DA_ESPECIE = lerDaEspecie();

	private Apelidos() {}

	private static java.util.Map<String, java.util.Map<Textos.Lingua, java.util.List<String>>> lerDaEspecie() {
		try (java.io.InputStream in = Apelidos.class.getResourceAsStream("/galetocraft_dados/apelidos.json")) {
			final com.google.gson.JsonObject o = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
			final java.util.Map<String, java.util.Map<Textos.Lingua, java.util.List<String>>> todos = new java.util.HashMap<>();
			o.entrySet().forEach(e -> todos.put(e.getKey(), java.util.Map.of(Textos.Lingua.PT, nomes(e.getValue().getAsJsonObject(), "pt"), Textos.Lingua.EN, nomes(e.getValue().getAsJsonObject(), "en"))));
			return java.util.Map.copyOf(todos);
		} catch (Exception e) {
			throw new IllegalStateException("Erro lendo apelidos.json", e);
		}
	}

	private static java.util.List<String> nomes(com.google.gson.JsonObject o, String lingua) {
		return o.getAsJsonArray(lingua).asList().stream().map(com.google.gson.JsonElement::getAsString).toList();
	}

	/** Os apelidos com a cara desta espécie, na língua pedida; vazio se ela não tem nenhum. */
	public static java.util.List<String> daEspecie(Textos.Lingua l, String especie) {
		final java.util.Map<Textos.Lingua, java.util.List<String>> dela = DA_ESPECIE.get(especie);
		return dela == null ? java.util.List.of() : dela.get(l);
	}

	/** Um deles, sempre o mesmo para o mesmo número; o nome da espécie se ela não tem nenhum. */
	public static String daEspecie(Textos.Lingua l, String especie, int qual) {
		final java.util.List<String> todos = daEspecie(l, especie);
		return todos.isEmpty() ? especie(especie) : todos.get(Math.floorMod(qual, todos.size()));
	}

	/** É mesmo um dos apelidos da espécie, em alguma língua? */
	static boolean ehDaEspecie(String especie, String nome) {
		return DA_ESPECIE.getOrDefault(especie, java.util.Map.of()).values().stream().anyMatch(l -> l.contains(nome));
	}

	/** O fim das chaves de texto que mudam com o sexo do galeto: "m" ou "f". */
	public static String sexo(Individuo i) {
		return i.sexo() == Individuo.Sexo.FEMEA ? "f" : "m";
	}

	private static String especie(String id) {
		final Especie e = DadosGaletocraft.get().especie(id);
		return e == null ? id : e.nome();
	}

	/** O nome próprio guardado neste apelido, ou "" se ele se chama como a espécie. */
	public static String proprio(String apelido) {
		final int fim = apelido.startsWith("=") ? apelido.indexOf('=', 1) : -1;
		return fim < 0 ? "" : apelido.substring(1, fim);
	}

	/** Só o nome de guerra ("#teimoso" ou o escrito à mão), sem o nome próprio. */
	public static String guerra(String apelido) {
		final int fim = apelido.startsWith("=") ? apelido.indexOf('=', 1) : -1;
		return fim < 0 ? apelido : apelido.substring(fim + 1);
	}

	static String juntar(String proprio, String guerra) {
		return proprio.isEmpty() ? guerra : "=" + proprio + "=" + guerra;
	}

	/** Como ele é chamado: o nome próprio, ou o da espécie. */
	public static String chamado(EquipeTreinador.Guardado g) {
		return chamado(g.especie(), g.memoria().apelido());
	}

	public static String chamado(String especie, String apelido) {
		final String proprio = proprio(apelido);
		return proprio.isEmpty() ? especie(especie) : proprio;
	}

	private static boolean pronto(String apelido) {
		return apelido.startsWith("#");
	}

	/** Só o apelido ("Teimoso"), ou "" se ele não tem. */
	public static String apelido(Textos.Lingua l, EquipeTreinador.Guardado g) {
		return apelido(l, g.individuo(), g.memoria().apelido());
	}

	/** O apelido guardado como ele é lido nesta língua: "#teimoso" vira "Teimoso", "Teimosa" ou "Stubborn". */
	public static String apelido(Textos.Lingua l, Individuo i, String inteiro) {
		final String apelido = guerra(inteiro);
		return pronto(apelido) ? Textos.em(l, "apelido." + apelido.substring(1) + "." + sexo(i)) : apelido;
	}

	/** O apelido que cada um lê na língua dele. */
	public static Component apelido(Individuo i, String inteiro) {
		final String apelido = guerra(inteiro);
		return pronto(apelido) ? Textos.t("apelido." + apelido.substring(1) + "." + sexo(i)) : Component.literal(apelido);
	}

	/** O apelido com o artigo ("o Teimoso", "a Teimosa", "the Stubborn"), para a linha de baixo do nome; "" sem apelido. */
	public static String comArtigo(Textos.Lingua l, Individuo i, String apelido) {
		return guerra(apelido).isEmpty() ? "" : Textos.em(l, "apelido.artigo." + sexo(i), apelido(l, i, apelido));
	}

	/** Nome completo na língua pedida (servidor): "Taturico, o Teimoso", ou só "Taturico". */
	public static String nome(Textos.Lingua l, EquipeTreinador.Guardado g) {
		return nome(l, g.especie(), g.individuo(), g.memoria().apelido());
	}

	public static String nome(Textos.Lingua l, String especie, Individuo i, String apelido) {
		return guerra(apelido).isEmpty() ? chamado(especie, apelido)
				: Textos.em(l, "apelido.completo." + sexo(i), chamado(especie, apelido), apelido(l, i, apelido));
	}

	/** Nome completo que cada um lê na língua dele (chat, nome sobre a cabeça, telas). */
	public static Component nome(EquipeTreinador.Guardado g) {
		return nome(g.especie(), g.individuo(), g.memoria().apelido());
	}

	public static Component nome(String especie, Individuo i, String apelido) {
		return guerra(apelido).isEmpty() ? Component.literal(chamado(especie, apelido))
				: Textos.t("apelido.completo." + sexo(i), chamado(especie, apelido), apelido(i, apelido));
	}

	/** "o Brabo", "a Fera", "the Boss": o artigo já faz parte do nome completo, então sai do que o jogador escreveu. */
	private static final java.util.regex.Pattern ARTIGO = java.util.regex.Pattern.compile("(?i)^(o|a|the)\\s+(?=\\S)");

	/** O apelido escrito à mão, limpo e pronto para guardar: "o Rei do Milho" vira "Rei do Milho". */
	public static String escrito(String texto) {
		return ARTIGO.matcher(limpar(texto)).replaceFirst("");
	}

	/**
	 * Limpa o que o jogador escreveu: sem códigos de cor, sem o "#" e o "=" de quem guarda, sem letra invisível e até {@link #TAMANHO}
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
		texto.codePoints().filter(c -> c != '\u00a7' && c != '#' && c != '=').map(c -> Character.isWhitespace(c) ? ' ' : c).forEach(c -> {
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
