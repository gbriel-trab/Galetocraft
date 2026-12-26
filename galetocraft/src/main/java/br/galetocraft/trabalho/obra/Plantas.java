package br.galetocraft.trabalho.obra;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Todas as plantas do jogo, lidas do que já está no .jar, iguais no servidor e no cliente: cada casa, casa grande e marco de cada estilo
 * de vila, e as de {@code structure/planta} (as do começo, as que um povo desenhou para a base de quem joga e as estátuas dos galetos). Estilo
 * novo entra sozinho.
 */
public final class Plantas {
	/** O "povo" das plantas do começo, que todo mundo conhece. */
	public static final String BASE = "base";
	/** O das estátuas: uma por espécie, que se ganham e não se acham pelas vilas. */
	public static final String ESTATUA = "estatua";
	/** Camadas de alicerce embaixo do chão numa peça de vila (CHAO em ferramentas/vilas/kit.py). */
	private static final int ALICERCE = 3;

	private static final Pattern CASA = Pattern.compile("vila/([a-z_]+)/(?:casa/\\d+/)?(.+?)(?:_(\\d+[de]?))?"), DA_BASE = Pattern.compile("planta/(?:([a-z_]+)/)?(.+)");

	/**
	 * Uma planta do livro.
	 *
	 * @param id        o povo e o nome dela: "praia/rede", "base/abrigo"
	 * @param variantes as cores (e o lado) em que ela existe; "" quando só há uma
	 */
	public record Folha(String id, List<String> variantes) {
		public String povo() {
			return id.substring(0, id.indexOf('/'));
		}

		/** Todo mundo já nasce sabendo esta. */
		public boolean doComeco() {
			return povo().equals(BASE);
		}

		/** De que espécie é esta estátua, ou null se é uma casa. */
		public @Nullable String deQuem() {
			return povo().equals(ESTATUA) ? id.substring(ESTATUA.length() + 1) : null;
		}

		public Component nome() {
			return Plantas.nome(id);
		}
	}

	/** De que planta e de que cor é uma peça de vila. */
	public record Qual(String id, String variante) {}

	private static final Map<String, Folha> TODAS = new LinkedHashMap<>();
	private static final Map<Qual, Path> ARQUIVOS = new TreeMap<>(Comparator.comparing(Qual::id).thenComparing(Qual::variante));
	private static final Cache<Qual, Planta> LIDAS = CacheBuilder.newBuilder().maximumSize(24).build();

	static {
		final Path raiz = raiz();
		for (String pasta : List.of("vila", "planta"))
			if (Files.isDirectory(raiz.resolve(pasta)))
				try (Stream<Path> l = Files.walk(raiz.resolve(pasta))) {
					l.filter(f -> f.toString().endsWith(".nbt")).forEach(f -> {
						final String nome = raiz.relativize(f).toString().replace('\\', '/');
						final Qual q = daPeca(nome.substring(0, nome.length() - ".nbt".length()));
						if (q != null)
							ARQUIVOS.put(q, f);
					});
				} catch (IOException e) {
					throw new IllegalStateException("Erro procurando as plantas", e);
				}
		final Map<String, List<String>> variantes = new LinkedHashMap<>();
		ARQUIVOS.keySet().stream().sorted(Comparator.comparingInt(Plantas::vez)).forEach(q -> variantes.computeIfAbsent(q.id, i -> new ArrayList<>()).add(q.variante));
		variantes.forEach((id, v) -> TODAS.put(id, new Folha(id, List.copyOf(v))));
	}

	private Plantas() {}

	/** As do começo abrem o livro, e as estátuas o fecham, na ordem do Galetário; entre elas, os povos. */
	private static int vez(Qual q) {
		return q.id.startsWith(BASE + "/") ? -1 : q.id.startsWith(ESTATUA + "/") ? DadosGaletocraft.get().especie(q.id.substring(ESTATUA.length() + 1)).numero() : 0;
	}

	/** A planta da estátua desta espécie. */
	public static String estatua(String especie) {
		return ESTATUA + "/" + especie;
	}

	/** A pasta das estruturas, dentro do .jar ou onde o jogo de quem programa as deixa. */
	private static Path raiz() {
		final String pasta = "data/" + GaletocraftMod.MOD_ID + "/structure";
		return FabricLoader.getInstance().getModContainer(GaletocraftMod.MOD_ID).flatMap(m -> m.findPath(pasta)).orElseGet(() -> {
			try {
				return Path.of(Plantas.class.getResource("/" + pasta + "/vila").toURI()).getParent();
			} catch (URISyntaxException e) {
				throw new IllegalStateException("Onde estão as plantas?", e);
			}
		});
	}

	/** De que planta é a peça com este caminho ("vila/praia/casa/2/rede_0d"), ou null se não é casa que se aprende. */
	public static @Nullable Qual daPeca(String caminho) {
		final Matcher base = DA_BASE.matcher(caminho);
		if (base.matches())
			return new Qual((base.group(1) == null ? BASE : base.group(1)) + "/" + base.group(2), "");
		final Matcher m = CASA.matcher(caminho);
		if (!m.matches() || !caminho.contains("/casa/") && !m.group(2).equals("marco"))
			return null;
		return new Qual(m.group(1) + "/" + m.group(2), m.group(3) == null ? "" : m.group(3));
	}

	/** Todas, as do começo primeiro e o resto por povo. */
	public static Collection<Folha> todas() {
		return Collections.unmodifiableCollection(TODAS.values());
	}

	/** Os povos que têm planta, na ordem do livro. */
	public static List<String> povos() {
		return TODAS.values().stream().map(Folha::povo).distinct().toList();
	}

	public static @Nullable Folha folha(String id) {
		return TODAS.get(id);
	}

	/** A planta pronta para levantar, ou null se ela não existe (mais). */
	public static @Nullable Planta ler(String id, String variante) {
		final Qual q = new Qual(id, variante);
		final Planta lida = LIDAS.getIfPresent(q);
		if (lida != null)
			return lida;
		final Path f = ARQUIVOS.get(q);
		if (f == null)
			return null;
		try (InputStream in = Files.newInputStream(f)) {
			final Planta p = new Planta(id, variante, NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()), f.toString().replace('\\', '/').contains("/structure/vila/") ? ALICERCE : 0);
			LIDAS.put(q, p);
			return p;
		} catch (IOException e) {
			GaletocraftMod.LOGGER.warn("Planta que não deu para ler: {} {}", id, variante, e);
			return null;
		}
	}

	public static Component nome(String id) {
		final Folha f = TODAS.get(id);
		return f != null && f.deQuem() != null ? Textos.t("planta.estatua", DadosGaletocraft.get().especie(f.deQuem()).nome()) : Textos.t("planta." + id.replace('/', '.'));
	}

	/** De que povo é: "da Praia", "da Estepe"; as do começo são "Para a base", e as que ninguém acha por aí, "Estátuas". */
	public static Component povo(String povo) {
		return Textos.t("povo." + povo);
	}

	/** Para os testes e para quem troca de mundo: esquece o que leu. */
	static void esquecer() {
		LIDAS.invalidateAll();
	}
}
