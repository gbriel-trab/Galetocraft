package br.galetocraft.galista;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.StreamSupport;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.Descobertas.Conhecimento;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.evento.encantado.EncantadosRegras;
import br.galetocraft.texto.Textos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * O que o galista conta quando perde: onde e quando mora um galeto que falta no Galetário do jogador. Tudo sai de
 * habitats.json, o mesmo arquivo que decide onde cada galeto aparece, então a pista nunca mente.
 */
public final class Pistas {
	/**
	 * Onde e quando uma espécie aparece.
	 *
	 * @param horario         "dia", "noite" ou "qualquer"
	 * @param clima           "limpo", "chuva", "tempestade", "fim_da_tempestade" ou "qualquer"
	 * @param unico           só existe um no mundo (as Lendas)
	 * @param exigeElementos  quantos elementos o jogador precisa ter entre os galetos dele (0 = não importa)
	 * @param exigeNivel      o nível que o galeto mais forte dele precisa ter (0 = não importa)
	 */
	record Morada(List<String> biomas, String horario, String clima, boolean unico, int exigeElementos, int exigeNivel) {}

	/** A hora e o tempo de agora, para saber quem já dá para procurar. */
	record Agora(boolean dia, boolean chuva, boolean tempestade) {
		static Agora em(Level mundo) {
			return new Agora(mundo.isBrightOutside(), mundo.isRaining(), mundo.isThundering());
		}

		boolean serve(Morada m) {
			return ("qualquer".equals(m.horario()) || dia == "dia".equals(m.horario())) && switch (m.clima()) {
				case "limpo", "fim_da_tempestade" -> !chuva;
				case "chuva" -> chuva;
				case "tempestade" -> tempestade;
				default -> true;
			};
		}
	}

	private static final Map<String, Morada> MORADAS = ler();
	/** Da mais fácil de achar para a mais difícil: Caipira, Raçudo, Campeão, Encantado, Lenda. */
	private static final List<String> RARIDADES = List.of("Comum", "Raro", "Épico", "Mítico", "Lendário", "Lendário Original");
	/** A mesma ordem e, na mesma raridade, a do Galetário. */
	public static final Comparator<Especie> DO_MAIS_FACIL = Comparator.comparingInt(Pistas::dificuldade).thenComparingInt(Especie::lugar);
	private static final Set<String> NETHER = Set.of("nether_wastes", "soul_sand_valley", "basalt_deltas", "crimson_forest", "warped_forest");

	private Pistas() {}

	/** O lugar na fila de quem é fácil de achar. A primeira forma é Rara, mas no mato é tão difícil quanto a adulta dela. */
	private static int dificuldade(Especie e) {
		return RARIDADES.indexOf(br.galetocraft.dados.DadosGaletocraft.get().raridadeDaFamilia(e));
	}

	static Morada morada(String especie) {
		return MORADAS.get(especie);
	}

	/**
	 * De quem ele conta: primeiro um galeto que o jogador nunca encontrou, depois um que ele não capturou. Entre esses, quem
	 * ainda não tem pista guardada, o mais fácil (Caipira antes de Encantado) e, empatando, quem dá para achar na hora e no
	 * tempo de agora. A raridade vem antes da hora porque o galista só chega de dia: ao contrário, um Caipira da noite
	 * ficaria para sempre no fim da fila, atrás de todo Encantado. A Lenda, só quando não falta mais ninguém.
	 *
	 * @return null se não falta nenhum
	 */
	static Especie escolher(Collection<Especie> todas, Descobertas d, Agora agora, RandomSource rnd) {
		final List<Especie> faltam = new ArrayList<>(todas.stream()
				.filter(e -> MORADAS.containsKey(e.id()) && d.conhecimento(e.id()) != Conhecimento.CAPTURADA).toList());
		for (int i = faltam.size() - 1; i > 0; i--)
			Collections.swap(faltam, i, rnd.nextInt(i + 1));
		return faltam.stream().min(Comparator
				.comparing((Especie e) -> MORADAS.get(e.id()).unico())
				.thenComparing(e -> d.conhecimento(e.id()) != Conhecimento.DESCONHECIDA)
				.thenComparing(e -> d.pistas().containsKey(e.id()))
				.thenComparingInt(Pistas::dificuldade)
				.thenComparing(e -> !agora.serve(MORADAS.get(e.id())))).orElse(null);
	}

	/**
	 * Alguém conta a este jogador onde mora um galeto que falta no Galetário. A pista fica guardada lá, com o nome de quem contou.
	 *
	 * @param soNovidade não vale repetir uma pista que ele já tem guardada
	 * @return null se não falta nenhum
	 */
	public static @Nullable Component contar(ServerPlayer p, String quem, boolean soNovidade) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final List<Especie> todas = StreamSupport.stream(d.especies().spliterator(), false).toList();
		final Especie e = escolher(todas, Descobertas.de(p), Agora.em(p.level()), p.getRandom());
		if (e == null || soNovidade && Descobertas.de(p).pistas().containsKey(e.id()))
			return null;
		Descobertas.guardarPista(p, e.id(), quem);
		return texto(e);
	}

	/** O mesmo, só entre estes, e sem repetir: null se ele já ouviu falar de todos, ou já os viu. */
	public static @Nullable Component contarDaRegiao(ServerPlayer p, String quem, Collection<String> quais) {
		final Descobertas ja = Descobertas.de(p);
		final List<Especie> novos = quais.stream().filter(id -> ja.conhecimento(id) == Conhecimento.DESCONHECIDA && !ja.pistas().containsKey(id))
				.map(DadosGaletocraft.get()::especie).filter(java.util.Objects::nonNull).toList();
		final Especie e = escolher(novos, ja, Agora.em(p.level()), p.getRandom());
		if (e == null)
			return null;
		Descobertas.guardarPista(p, e.id(), quem);
		return texto(e);
	}

	/** "O Axococó mora no brejo, no manguezal e na beira do rio. Qualquer hora serve." Cada um lê na língua dele. */
	public static MutableComponent texto(Especie e) {
		final Morada m = MORADAS.get(e.id());
		// a espécie que só tem fêmea é "a": a Esporocó, a Sirenocó
		final MutableComponent t = Textos.t(e.probabilidadeMacho() > 0 ? "pista.mora.o" : "pista.mora.a", e.nome(), lugares(m.biomas()))
				.append(" ").append(Textos.t(EncantadosRegras.soNoEvento(e.id()) ? "pista.encantado" : "pista.quando." + m.horario() + "." + m.clima()));
		if (m.exigeElementos() > 0)
			t.append(" ").append(Textos.t("pista.elementos", m.exigeElementos()));
		return m.exigeNivel() > 0 ? t.append(" ").append(Textos.t("pista.nivel", m.exigeNivel())) : t;
	}

	/** Os biomas da espécie, como estão em habitats.json; vazio se ela não tem casa. */
	public static List<String> biomas(String especie) {
		return MORADAS.containsKey(especie) ? MORADAS.get(especie).biomas() : List.of();
	}

	/** Onde a espécie mora, com a preposição: "na savana e nas terras áridas". */
	public static Component onde(String especie) {
		return MORADAS.containsKey(especie) ? lugares(MORADAS.get(especie).biomas()) : Component.empty();
	}

	/** Os lugares em fila: "no brejo, no manguezal e na beira do rio". Se todos são do Nether, avisa. */
	private static Component lugares(List<String> biomas) {
		MutableComponent fila = lugar(biomas.get(0));
		for (int i = 1; i < biomas.size(); i++)
			fila = Textos.t(i == biomas.size() - 1 ? "pista.e" : "pista.virgula", fila, lugar(biomas.get(i)));
		return NETHER.containsAll(biomas.stream().map(Pistas::nome).toList()) ? Textos.t("pista.no_nether", fila) : fila;
	}

	/** O nome do bioma com a preposição dele. Bioma sem texto nosso sai com o nome que o Minecraft dá. */
	private static MutableComponent lugar(String bioma) {
		final String chave = "pista.lugar." + nome(bioma);
		return Textos.Lingua.PT.textos().containsKey("galetocraft." + chave) ? Textos.t(chave)
				: Textos.t("pista.lugar", Component.translatable("biome." + bioma.replace("#", "").replace(':', '.')));
	}

	/** "minecraft:swamp" e "#minecraft:is_ocean" viram "swamp" e "is_ocean". */
	static String nome(String bioma) {
		return bioma.substring(bioma.indexOf(':') + 1);
	}

	private static Map<String, Morada> ler() {
		try (InputStream in = Pistas.class.getResourceAsStream("/galetocraft_dados/habitats.json")) {
			if (in == null)
				throw new IllegalStateException("habitats.json ausente");
			final Map<String, Morada> m = new HashMap<>();
			JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("especies").entrySet().forEach(par -> {
				final JsonObject o = par.getValue().getAsJsonObject(), e = o.has("encontro") ? o.getAsJsonObject("encontro") : new JsonObject();
				final List<String> biomas = new ArrayList<>();
				o.getAsJsonArray("biomas").forEach(b -> biomas.add(b.getAsString()));
				m.put(par.getKey(), new Morada(List.copyOf(biomas), o.get("horario").getAsString(), e.has("clima") ? e.get("clima").getAsString() : "qualquer",
						e.has("unico") && e.get("unico").getAsBoolean(), e.has("exige_elementos") ? e.get("exige_elementos").getAsInt() : 0,
						e.has("exige_nivel") ? e.get("exige_nivel").getAsInt() : 0));
			});
			return Map.copyOf(m);
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo habitats.json", e);
		}
	}
}
