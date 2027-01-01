package br.galetocraft.spawn;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Nado;
import br.galetocraft.evento.encantado.EncantadosRegras;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;

/**
 * Onde cada espécie mora (resources/galetocraft_dados/habitats.json) e se ela pode estar num lugar agora: bioma, horário,
 * céu aberto, água por perto e distância de outro igual. Quem traz os galetos para o mundo é {@link Visitas}; as espécies com
 * o campo "encontro" ficam com {@link Encontros}. Ovos geradores e comandos ignoram o habitat.
 */
public final class HabitatGaletos {
	/** Raridade de quem pode andar de passagem fora do habitat (Caipira, no jogo). */
	private static final String CAIPIRA = "Comum";

	private HabitatGaletos() {}

	/**
	 * Habitat de uma espécie, lido do JSON.
	 *
	 * @param caverna visita quem está no fundo da caverna
	 * @param agua    pode chegar com os pés na água rasa
	 */
	record Habitat(String id, List<String> biomas, int peso, double chance, String horario, boolean ceuAberto, int pertoDeAgua,
			int distanciaMinima, boolean caverna, boolean agua) {
		/** O que ela vale no sorteio de uma visita (Caipira 10, Encantado 0,35). */
		double frequencia() {
			return peso * chance;
		}
	}

	/** Uma espécie que chega de visita. */
	record Morador(EntityType<GaloEntity> tipo, Habitat habitat, boolean caipira) {
		/** Pode aparecer de passagem longe de casa: Caipira que não depende de caverna nem de água. */
		boolean passeia() {
			return caipira && !habitat.caverna() && !habitat.agua();
		}

		/** O mesmo, no mar: o Caipira que nada passa por qualquer água funda. */
		boolean passeiaNoMar() {
			return caipira && habitat.agua() && Nado.sabe(habitat.id());
		}
	}

	private static final Map<String, Habitat> HABITATS = lerHabitats();
	private static final List<Morador> MORADORES = new ArrayList<>();
	/** Os Encantados: têm casa, mas só aparecem nela no evento deles ({@link br.galetocraft.evento.encantado.Encantados}) ou como chefe. */
	private static final List<Morador> ENCANTADOS = new ArrayList<>();
	/** Um andarilho e o quanto ele vale no sorteio do lugar. */
	record Andarilho(Morador quem, double frequencia) {}

	/** Quem anda por onde quase ninguém mora: a dimensão, ou {@value #FUNDO} para as cavernas do mundo de cima. */
	private static final Map<String, Map<String, Double>> ANDARILHOS = lerAndarilhos();
	static final String FUNDO = "fundo";
	private static final Set<String> NOTURNOS = HABITATS.values().stream().filter(h -> h.horario().equals("noite")).map(Habitat::id)
			.collect(Collectors.toUnmodifiableSet());

	/** Espécie da noite (só surge à noite): fica acordada à noite e dorme de dia. */
	public static boolean noturno(String especie) {
		return NOTURNOS.contains(especie);
	}

	/** O habitat de todas as espécies, pelo id. */
	static Map<String, Habitat> habitats() {
		return HABITATS;
	}

	/** As espécies que chegam de visita. */
	static List<Morador> moradores() {
		return MORADORES;
	}

	/** Este mundo não tem morador nem dia, mas tem andarilhos: o Nether e o Fim. */
	static boolean terraDeAndarilhos(Level mundo) {
		return ANDARILHOS.containsKey(mundo.dimension().identifier().toString());
	}

	/** Quem pode estar andando por aqui: no fundo da terra ou, fora do mundo de cima, na dimensão toda. */
	static List<Andarilho> andarilhos(Level mundo, boolean subsolo) {
		final Map<String, Double> daqui = ANDARILHOS.getOrDefault(subsolo ? FUNDO : mundo.dimension().identifier().toString(), Map.of());
		return MORADORES.stream().filter(m -> daqui.containsKey(m.habitat().id())).map(m -> new Andarilho(m, daqui.get(m.habitat().id()))).toList();
	}

	/** Os lugares de andarilho em que esta espécie aparece ("fundo", "minecraft:the_nether"...), para o Galetário. Vale nos dois lados. */
	public static List<String> andaPor(String especie) {
		return ANDARILHOS.entrySet().stream().filter(e -> e.getValue().containsKey(especie)).map(Map.Entry::getKey).toList();
	}

	/** As espécies que moram neste bioma e chegam de visita nele, de dia ou de noite (vazio: só quem está de passagem). */
	public static List<String> quemMora(Holder<Biome> bioma) {
		return MORADORES.stream().map(Morador::habitat).filter(h -> combina(bioma, h.biomas())).map(Habitat::id).toList();
	}

	/** Todas as espécies que chegam de visita em algum bioma. */
	public static List<String> todosQueMoram() {
		return MORADORES.stream().map(m -> m.habitat().id()).toList();
	}

	/** Quem pode ser um chefão neste bioma: os que moram nele, e também os Encantados. */
	public static List<String> quemReina(Holder<Biome> bioma) {
		return Stream.concat(MORADORES.stream(), ENCANTADOS.stream()).map(Morador::habitat).filter(h -> combina(bioma, h.biomas())).map(Habitat::id).toList();
	}

	/** A espécie vive neste bioma (também as de encontro raro). Vale nos dois lados: servidor e telas. */
	public static boolean vive(String especie, Holder<Biome> bioma) {
		final Habitat h = HABITATS.get(especie);
		return h != null && combina(bioma, h.biomas());
	}

	/**
	 * Os galetos deste lugar e o que cada um vale num sorteio: quem mora no bioma e, na caverna, no Nether e no Fim, também os
	 * andarilhos dali.
	 */
	public static Map<String, Double> doLugar(Level mundo, BlockPos pos, boolean subsolo) {
		final Map<String, Double> l = new LinkedHashMap<>(ANDARILHOS.getOrDefault(subsolo ? FUNDO : mundo.dimension().identifier().toString(), Map.of()));
		final Holder<Biome> bioma = mundo.getBiome(pos);
		HABITATS.values().stream().filter(h -> !EncantadosRegras.soNoEvento(h.id()) && combina(bioma, h.biomas())).forEach(h -> l.merge(h.id(), h.frequencia(), Math::max));
		return l;
	}

	/** Separa quem chega de visita de quem só aparece em encontro raro. */
	public static void registrar(List<EntityType<GaloEntity>> tipos) {
		final JsonObject especies = ler().getAsJsonObject("especies");
		for (EntityType<GaloEntity> tipo : tipos) {
			final String id = BuiltInRegistries.ENTITY_TYPE.getKey(tipo).getPath();
			final Habitat h = HABITATS.get(id);
			if (h == null) {
				GaletocraftMod.LOGGER.warn("Galetocraft: {} está no jogo sem habitat em habitats.json; não surge sozinho", id);
				continue;
			}
			if (EncantadosRegras.soNoEvento(id)) {
				ENCANTADOS.add(new Morador(tipo, h, false));
				continue;
			}
			final JsonObject o = especies.getAsJsonObject(id);
			if (o.has("encontro")) {
				Encontros.adicionar(tipo, h, o.getAsJsonObject("encontro"));
				continue;
			}
			final Especie e = DadosGaletocraft.get().especie(id);
			MORADORES.add(new Morador(tipo, h, e != null && CAIPIRA.equals(e.raridade())));
		}
		GaletocraftMod.LOGGER.info("Galetocraft: {} espécies chegam de visita, {} em encontros raros e {} só no evento delas", MORADORES.size(),
				Encontros.regras().size(), ENCANTADOS.size());
	}

	/** O lugar e a hora servem para esta espécie: bioma dela, horário, céu, água e nenhum igual por perto. */
	static boolean mora(Habitat h, EntityType<?> tipo, ServerLevel mundo, BlockPos pos) {
		return combina(mundo.getBiome(pos), h.biomas()) && horarioCerto(h.horario(), mundo) && (!h.ceuAberto() || mundo.canSeeSky(pos))
				&& semOutroIgual(h, tipo, mundo, pos) && (h.pertoDeAgua() <= 0 || Lugares.temAguaPerto(mundo, pos, h.pertoDeAgua()));
	}

	/** Não há outro da mesma espécie dentro da distância mínima dela. */
	static boolean semOutroIgual(Habitat h, EntityType<?> tipo, ServerLevel mundo, BlockPos pos) {
		return h.distanciaMinima() <= 0 || mundo.getEntitiesOfClass(GaloEntity.class,
				new AABB(pos).inflate(h.distanciaMinima(), 32, h.distanciaMinima()), g -> g.getType() == tipo && g.selvagem()).isEmpty();
	}

	/** @param horario "dia", "noite" ou "qualquer" */
	public static boolean horarioCerto(String horario, Level mundo) {
		return switch (horario) {
			case "dia" -> mundo.isBrightOutside();
			case "noite" -> mundo.isDarkOutside();
			default -> true;
		};
	}

	/** O bioma é um dos da lista ("#grupo" ou "bioma"). */
	public static boolean combina(Holder<Biome> bioma, List<String> biomas) {
		for (String b : biomas)
			if (b.startsWith("#") ? bioma.is(TagKey.create(Registries.BIOME, Identifier.parse(b.substring(1))))
					: bioma.is(ResourceKey.create(Registries.BIOME, Identifier.parse(b))))
				return true;
		return false;
	}

	private static Map<String, Habitat> lerHabitats() {
		final Map<String, Habitat> l = new LinkedHashMap<>();
		ler().getAsJsonObject("especies").entrySet().forEach(e -> l.put(e.getKey(), habitat(e.getKey(), e.getValue().getAsJsonObject())));
		return java.util.Collections.unmodifiableMap(l);
	}

	private static Map<String, Map<String, Double>> lerAndarilhos() {
		final Map<String, Map<String, Double>> l = new LinkedHashMap<>();
		ler().getAsJsonObject("andarilhos").entrySet().forEach(lugar -> {
			final Map<String, Double> dali = new LinkedHashMap<>();
			lugar.getValue().getAsJsonObject().entrySet().forEach(e -> dali.put(e.getKey(), e.getValue().getAsDouble()));
			l.put(lugar.getKey(), dali);
		});
		return l;
	}

	private static Habitat habitat(String id, JsonObject o) {
		final List<String> biomas = new ArrayList<>();
		o.getAsJsonArray("biomas").forEach(b -> biomas.add(b.getAsString()));
		return new Habitat(id, List.copyOf(biomas), o.get("peso").getAsInt(), o.get("chance").getAsDouble(), o.get("horario").getAsString(),
				o.get("ceu_aberto").getAsBoolean(), o.get("perto_de_agua").getAsInt(), o.get("distancia_minima_mesma_especie").getAsInt(),
				o.has("caverna") && o.get("caverna").getAsBoolean(), o.has("agua") && o.get("agua").getAsBoolean());
	}

	private static JsonObject ler() {
		try (InputStream in = HabitatGaletos.class.getResourceAsStream("/galetocraft_dados/habitats.json")) {
			if (in == null)
				throw new IllegalStateException("habitats.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo habitats.json", e);
		}
	}
}
