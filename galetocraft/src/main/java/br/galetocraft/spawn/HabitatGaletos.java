package br.galetocraft.spawn;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.entidade.GaloEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Surgimento natural dos galetos no mundo, pelo habitat de cada espécie (resources/galetocraft_dados/habitats.json).
 * Os galetos entram na lista de animais dos biomas do habitat (como galinhas e porcos) e cada tentativa
 * passa pelas condições da espécie: horário, céu aberto, água por perto, raridade e distância de outro igual.
 * Ovos geradores e comandos ignoram essas condições. Espécies com o campo "encontro" ficam com {@link Encontros}.
 */
public final class HabitatGaletos {
	private HabitatGaletos() {}

	/** Habitat de uma espécie, lido do JSON. */
	record Habitat(String id, List<String> biomas, int peso, int grupoMin, int grupoMax, double chance,
			String horario, boolean ceuAberto, int pertoDeAgua, int distanciaMinima) {}

	/** Espécie da noite (só surge à noite): fica acordada à noite e dorme de dia. */
	public static boolean noturno(String especie) {
		return NOTURNOS.contains(especie);
	}

	private static final java.util.Set<String> NOTURNOS = noturnos();

	private static java.util.Set<String> noturnos() {
		final java.util.Set<String> ids = new java.util.HashSet<>();
		ler().getAsJsonObject("especies").entrySet().forEach(e -> {
			if ("noite".equals(e.getValue().getAsJsonObject().get("horario").getAsString()))
				ids.add(e.getKey());
		});
		return java.util.Set.copyOf(ids);
	}

	/** Registra o surgimento natural de cada tipo que tiver habitat definido. */
	public static void registrar(List<EntityType<GaloEntity>> tipos) {
		final JsonObject especies = ler().getAsJsonObject("especies");
		int registrados = 0;
		for (EntityType<GaloEntity> tipo : tipos) {
			final String id = BuiltInRegistries.ENTITY_TYPE.getKey(tipo).getPath();
			final JsonElement el = especies.get(id);
			if (el == null) {
				GaletocraftMod.LOGGER.warn("Galetocraft: {} está no jogo sem habitat em habitats.json; não surge sozinho", id);
				continue;
			}
			final Habitat h = habitat(id, el.getAsJsonObject());
			if (el.getAsJsonObject().has("encontro")) {
				Encontros.adicionar(tipo, h, el.getAsJsonObject().getAsJsonObject("encontro"));
				continue;
			}
			BiomeModifications.addSpawn(seletor(h.biomas()), MobCategory.CREATURE, tipo, h.peso(), h.grupoMin(), h.grupoMax());
			registrarCondicoes(tipo, h);
			registrados++;
		}
		Encontros.registrar();
		GaletocraftMod.LOGGER.info("Galetocraft: {} espécies com surgimento natural e {} em encontros raros", registrados,
				Encontros.regras().size());
	}

	private static <T extends GaloEntity> void registrarCondicoes(EntityType<T> tipo, Habitat h) {
		SpawnPlacements.register(tipo, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(t, mundo, motivo, pos, rnd) -> podeSurgir(t, mundo, motivo, pos, rnd, h));
	}

	static boolean podeSurgir(EntityType<?> tipo, ServerLevelAccessor mundo, EntitySpawnReason motivo, BlockPos pos,
			RandomSource rnd, Habitat h) {
		final boolean natural = motivo == EntitySpawnReason.NATURAL || motivo == EntitySpawnReason.CHUNK_GENERATION;
		if (!natural)
			return true; // ovo gerador, comando, gerador de monstros...

		// chão firme (não folhas) e claridade de superfície, como os animais comuns
		final BlockState chao = mundo.getBlockState(pos.below());
		if (!chao.isFaceSturdy(mundo, pos.below(), net.minecraft.core.Direction.UP) || chao.is(BlockTags.LEAVES))
			return false;
		if (mundo.getRawBrightness(pos, 0) <= 8)
			return false;

		if (rnd.nextDouble() >= h.chance())
			return false;
		if (h.ceuAberto() && !mundo.canSeeSky(pos))
			return false;

		// o horário só vale durante o jogo; na criação do mundo o relógio não representa o momento da visita
		if (motivo == EntitySpawnReason.NATURAL && !horarioCerto(h.horario(), mundo.getLevel()))
			return false;

		if (h.pertoDeAgua() > 0 && !temAguaPerto(mundo, pos, h.pertoDeAgua()))
			return false;

		if (h.distanciaMinima() > 0) {
			final AABB area = new AABB(pos).inflate(h.distanciaMinima(), 32, h.distanciaMinima());
			if (!mundo.getEntitiesOfClass(GaloEntity.class, area, g -> g.getType() == tipo).isEmpty())
				return false;
		}
		return true;
	}

	static boolean horarioCerto(String horario, Level mundo) {
		return switch (horario) {
			case "dia" -> mundo.isBrightOutside();
			case "noite" -> mundo.isDarkOutside();
			default -> true;
		};
	}

	/** O bioma é um dos da lista ("#grupo" ou "bioma"). */
	static boolean combina(Holder<Biome> bioma, List<String> biomas) {
		for (String b : biomas)
			if (b.startsWith("#") ? bioma.is(TagKey.create(Registries.BIOME, Identifier.parse(b.substring(1))))
					: bioma.is(ResourceKey.create(Registries.BIOME, Identifier.parse(b))))
				return true;
		return false;
	}

	private static boolean temAguaPerto(ServerLevelAccessor mundo, BlockPos centro, int raio) {
		for (BlockPos p : BlockPos.betweenClosed(centro.offset(-raio, -2, -raio), centro.offset(raio, 1, raio)))
			if (mundo.getFluidState(p).is(FluidTags.WATER))
				return true;
		return false;
	}

	/** "#minecraft:is_beach" vira grupo de biomas; "minecraft:desert", bioma (vale em qualquer tipo de mundo que tenha esse bioma). */
	private static Predicate<BiomeSelectionContext> seletor(List<String> biomas) {
		Predicate<BiomeSelectionContext> todos = c -> false;
		for (String b : biomas) {
			final Predicate<BiomeSelectionContext> um;
			if (b.startsWith("#")) {
				final TagKey<Biome> tag = TagKey.create(Registries.BIOME, Identifier.parse(b.substring(1)));
				um = BiomeSelectors.tag(tag);
			} else {
				um = BiomeSelectors.includeByKey(ResourceKey.create(Registries.BIOME, Identifier.parse(b)));
			}
			todos = todos.or(um);
		}
		return todos;
	}

	private static Habitat habitat(String id, JsonObject o) {
		final List<String> biomas = new ArrayList<>();
		o.getAsJsonArray("biomas").forEach(b -> biomas.add(b.getAsString()));
		final var grupo = o.getAsJsonArray("grupo");
		return new Habitat(id, List.copyOf(biomas), o.get("peso").getAsInt(), grupo.get(0).getAsInt(),
				grupo.get(1).getAsInt(), o.get("chance").getAsDouble(), o.get("horario").getAsString(),
				o.get("ceu_aberto").getAsBoolean(), o.get("perto_de_agua").getAsInt(),
				o.get("distancia_minima_mesma_especie").getAsInt());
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
