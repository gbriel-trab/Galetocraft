package br.galetocraft.texto;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IllegalFormatException;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/**
 * Os textos do jogo em português e em inglês. Eles moram em ferramentas/idiomas/*.json (as duas línguas lado a lado) e
 * viram lang/pt_br.json e lang/en_us.json com ferramentas/idiomas.py.
 * <ul>
 * <li>{@link #t}: mensagem do chat, nome em cima da cabeça, aviso: cada jogador lê na língua dele;</li>
 * <li>{@link #s}: texto desenhado numa tela (só no lado do cliente);</li>
 * <li>{@link #em}: texto que o servidor já manda pronto para um jogador (as narrações da Rinha).</li>
 * </ul>
 * As chaves são as dos fragmentos, sem o "galetocraft." da frente.
 */
public final class Textos {
	private static final String PREFIXO = "galetocraft.";
	private static final Map<String, Integer> QUANTOS = new ConcurrentHashMap<>();
	private static final java.util.regex.Pattern ARTIGO = java.util.regex.Pattern.compile("(?:O|A|Os|As|The) ");

	private Textos() {}

	/** Quem joga em português lê em português; o resto do mundo, em inglês (como o próprio Minecraft faz). */
	public enum Lingua {
		PT("pt_br"), EN("en_us");

		private final String arquivo;
		private volatile Map<String, String> textos;

		Lingua(String arquivo) {
			this.arquivo = arquivo;
		}

		public static Lingua de(String codigo) {
			return codigo != null && codigo.toLowerCase(Locale.ROOT).startsWith("pt") ? PT : EN;
		}

		/** A língua do jogador (português se não há jogador, como nos ensaios de Rinha). */
		public static Lingua de(ServerPlayer p) {
			return p == null ? PT : de(p.clientInformation().language());
		}

		/** A língua da tela (só no cliente: no servidor ela seria sempre o inglês). */
		public static Lingua daTela() {
			return "pt".equals(Language.getInstance().getOrDefault(PREFIXO + "lingua", "")) ? PT : EN;
		}

		/** Todos os textos desta língua, com a chave completa. */
		public Map<String, String> textos() {
			Map<String, String> t = textos;
			if (t == null)
				textos = t = ler(arquivo);
			return t;
		}

		private static Map<String, String> ler(String arquivo) {
			try (InputStream in = Textos.class.getResourceAsStream("/assets/galetocraft/lang/" + arquivo + ".json")) {
				if (in == null)
					throw new IllegalStateException("idioma ausente: " + arquivo);
				final Map<String, String> m = new HashMap<>();
				JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()
						.forEach(e -> m.put(e.getKey(), e.getValue().getAsString()));
				return Map.copyOf(m);
			} catch (IOException e) {
				throw new IllegalStateException("Erro lendo o idioma " + arquivo, e);
			}
		}
	}

	/** Texto que cada jogador lê na língua dele. */
	public static MutableComponent t(String chave, Object... args) {
		return Component.translatable(PREFIXO + chave, args);
	}

	/** Uma conta de coisas ("a 12 blocos"). Com uma só, o texto é o da chave com ".um" no fim ("a 1 bloco"). */
	public static MutableComponent conta(String chave, int quantos) {
		return quantos == 1 ? t(chave + ".um") : t(chave, quantos);
	}

	public static boolean tem(String chave) {
		return Lingua.PT.textos().containsKey(PREFIXO + chave);
	}

	/**
	 * Quantos textos há de um tipo, numerados a partir de {@code de}: escrever mais um basta para ele entrar no sorteio.
	 *
	 * @param molde a chave com %d no lugar do número ("vila.oi.dia.%d")
	 */
	public static int quantos(String molde, int de) {
		return QUANTOS.computeIfAbsent(molde, m -> (int) IntStream.iterate(de, i -> i + 1).takeWhile(i -> tem(m.formatted(i))).count());
	}

	/** Texto pronto na língua do cliente. Só nas telas: no servidor ele sairia sempre em inglês. */
	public static String s(String chave, Object... args) {
		return t(chave, args).getString();
	}

	/** Texto pronto na língua pedida (servidor ou ensaio). Chave que falta aparece como ela mesma, para dar na vista. */
	public static String em(Lingua lingua, String chave, Object... args) {
		final String texto = lingua.textos().get(PREFIXO + chave);
		if (texto == null) {
			GaletocraftMod.LOGGER.warn("Texto ausente em {}: {}", lingua, chave);
			return PREFIXO + chave;
		}
		try {
			return String.format(Locale.ROOT, texto, args);
		} catch (IllegalFormatException e) {
			GaletocraftMod.LOGGER.warn("Texto com lacuna errada em {}: {}", lingua, chave);
			return texto;
		}
	}

	/**
	 * Nome ou texto que mora nos dados do jogo (golpe, passiva, estado, Mestre...): o desta língua ou, se ele ainda não foi
	 * traduzido, o dos dados. Prefira os atalhos: golpe.nome(lingua), especie.passiva(lingua), Nomes.estado(lingua, estado)...
	 */
	public static String dado(Lingua lingua, String chave, String padrao) {
		final String texto = lingua.textos().get(PREFIXO + chave);
		return texto == null ? padrao : texto.replace("%%", "%");
	}

	/** Começo de frase: em inglês, "the wild Taturico" vira "The wild Taturico". */
	public static String maiuscula(String frase) {
		return frase.isEmpty() ? frase : Character.toUpperCase(frase.charAt(0)) + frase.substring(1);
	}

	/** O nome de alguém no meio da frase: o artigo dele fica minúsculo ("o velho", "the old man"). */
	public static String noMeio(String nome) {
		return ARTIGO.matcher(nome).lookingAt() ? Character.toLowerCase(nome.charAt(0)) + nome.substring(1) : nome;
	}

	/** O nome de alguém com o "de" na frente: "de Zeca", "do velho". Em inglês é a frase que diz de quem é ("Zeca's"), e volta só o nome. */
	public static String de(Lingua lingua, String nome) {
		final String meio = noMeio(nome);
		return lingua != Lingua.PT ? meio : meio.equals(nome) ? "de " + nome : "d" + meio;
	}

	/** Texto pronto na língua do jogador (servidor). */
	public static String em(ServerPlayer jogador, String chave, Object... args) {
		return em(Lingua.de(jogador), chave, args);
	}
}
