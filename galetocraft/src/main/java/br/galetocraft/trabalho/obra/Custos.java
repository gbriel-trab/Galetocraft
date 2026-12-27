package br.galetocraft.trabalho.obra;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;

/**
 * Os números da obra: {@code galetocraft_dados/obra.json}. Quanto vale cada coisa dos baús e quanto custa cada bloco de uma planta.
 * Toda conta é em décimos de material, para meio carpete não virar número quebrado.
 */
public final class Custos {
	/** Um material inteiro, em décimos. */
	public static final int UM = 10;
	static final int NADA = Integer.MAX_VALUE;

	public static final int CONSTRUTORES, LIMPAR, ALICERCE, DESFAZER, LONGE, FUNDO, BAUS_RAIO, BAUS_ALTURA;
	public static final double SEGUNDOS;

	/** O que uma coisa dos baús vale na obra. */
	public record Valor(Material material, int decimos) {}

	/** No que volta um pedaço de material que sobrou. */
	record Troco(Item oque, int decimos) {}

	/** Na ordem em que se gasta: o que vale cada coisa, e que coisa é (um item ou um grupo do Minecraft). */
	private static final List<Valor> VALORES = new ArrayList<>();
	private static final Map<Item, Integer> VALE = new HashMap<>();
	private static final Map<TagKey<Item>, Integer> GRUPO_VALE = new LinkedHashMap<>();
	private static final Map<Material, List<Troco>> TROCO = new EnumMap<>(Material.class);
	private static final Map<Identifier, int[]> CUSTA = new HashMap<>();
	private static final Map<Predicate<BlockState>, int[]> FAMILIAS = new LinkedHashMap<>();
	private static final Map<Identifier, Identifier> TROCA = new HashMap<>(), TROCA_NA_VILA = new HashMap<>();
	private static final int[] DE_GRACA = new int[Material.values().length];

	/** O que já foi perguntado. Um grupo do Minecraft pode mudar quando o mundo abre: aí tudo é perguntado de novo. */
	private static final Map<Block, int[]> SABIDOS = new ConcurrentHashMap<>();
	private static final Map<Item, Integer> VEZES = new ConcurrentHashMap<>();

	private static final Set<SoundType> DE_MADEIRA = Set.of(SoundType.WOOD, SoundType.BAMBOO_WOOD, SoundType.CHERRY_WOOD, SoundType.NETHER_WOOD, SoundType.HANGING_SIGN,
			SoundType.BAMBOO_WOOD_HANGING_SIGN, SoundType.CHERRY_WOOD_HANGING_SIGN, SoundType.NETHER_WOOD_HANGING_SIGN, SoundType.LADDER, SoundType.SCAFFOLDING, SoundType.STEM, SoundType.SHELF);
	private static final Set<SoundType> DE_METAL = Set.of(SoundType.METAL, SoundType.IRON, SoundType.COPPER, SoundType.COPPER_BULB, SoundType.COPPER_GRATE, SoundType.LANTERN, SoundType.CHAIN,
			SoundType.ANVIL, SoundType.NETHERITE_BLOCK);
	private static final Set<SoundType> DE_BARRO = Set.of(SoundType.MUD, SoundType.PACKED_MUD, SoundType.MUD_BRICKS, SoundType.DECORATED_POT);
	private static final Set<SoundType> DE_VIDRO = Set.of(SoundType.GLASS, SoundType.AMETHYST, SoundType.AMETHYST_CLUSTER);
	private static final Set<SoundType> DE_PLANTA = Set.of(SoundType.GRASS, SoundType.CROP, SoundType.HARD_CROP, SoundType.VINE, SoundType.WEEPING_VINES, SoundType.TWISTING_VINES,
			SoundType.CAVE_VINES, SoundType.LILY_PAD, SoundType.SWEET_BERRY_BUSH, SoundType.BAMBOO, SoundType.BAMBOO_SAPLING, SoundType.FLOWERING_AZALEA, SoundType.AZALEA,
			SoundType.BIG_DRIPLEAF, SoundType.SMALL_DRIPLEAF, SoundType.ROOTS, SoundType.HANGING_ROOTS, SoundType.MOSS, SoundType.MOSS_CARPET, SoundType.PINK_PETALS, SoundType.CHERRY_SAPLING,
			SoundType.CHERRY_LEAVES, SoundType.AZALEA_LEAVES, SoundType.SPORE_BLOSSOM, SoundType.LEAF_LITTER, SoundType.CACTUS_FLOWER, SoundType.SNOW, SoundType.GRAVEL, SoundType.WET_GRASS,
			SoundType.FUNGUS, SoundType.NYLIUM, SoundType.NETHER_SPROUTS, SoundType.WART_BLOCK, SoundType.SAND, SoundType.ROOTED_DIRT);
	private static final Set<SoundType> DE_PEDRA = Set.of(SoundType.STONE, SoundType.DEEPSLATE, SoundType.DEEPSLATE_BRICKS, SoundType.DEEPSLATE_TILES, SoundType.POLISHED_DEEPSLATE, SoundType.TUFF,
			SoundType.TUFF_BRICKS, SoundType.POLISHED_TUFF, SoundType.CALCITE, SoundType.BASALT, SoundType.NETHER_BRICKS, SoundType.NETHERRACK, SoundType.DRIPSTONE_BLOCK, SoundType.BONE_BLOCK,
			SoundType.RESIN_BRICKS);

	static {
		final JsonObject o = ler();
		CONSTRUTORES = o.get("construtores").getAsInt();
		SEGUNDOS = o.get("segundos_por_bloco").getAsDouble();
		LIMPAR = o.getAsJsonObject("por_servico").get("limpar").getAsInt();
		ALICERCE = o.getAsJsonObject("por_servico").get("alicerce").getAsInt();
		DESFAZER = o.getAsJsonObject("por_servico").get("desfazer").getAsInt();
		LONGE = o.get("longe").getAsInt();
		FUNDO = o.get("fundo").getAsInt();
		BAUS_RAIO = o.getAsJsonObject("baus").get("raio").getAsInt();
		BAUS_ALTURA = o.getAsJsonObject("baus").get("altura").getAsInt();
		o.getAsJsonObject("vale").entrySet().forEach(m -> m.getValue().getAsJsonObject().entrySet().forEach(e -> {
			if (e.getKey().startsWith("#"))
				GRUPO_VALE.put(TagKey.create(Registries.ITEM, Identifier.parse(e.getKey().substring(1))), VALORES.size());
			else
				VALE.put(item(e.getKey()), VALORES.size());
			VALORES.add(new Valor(material(m.getKey()), decimos(e.getValue().getAsString())));
		}));
		o.getAsJsonObject("troco").entrySet().forEach(m -> TROCO.put(material(m.getKey()), m.getValue().getAsJsonObject().entrySet().stream()
				.map(e -> new Troco(item(e.getKey()), decimos(e.getValue().getAsString()))).toList()));
		o.getAsJsonObject("custa").entrySet().forEach(e -> CUSTA.put(bloco(e.getKey()), custo(e.getValue().getAsString())));
		o.getAsJsonObject("familias").entrySet().forEach(e -> FAMILIAS.put(familia(e.getKey()), custo(e.getValue().getAsString())));
		trocas(o.getAsJsonObject("troca"), TROCA);
		trocas(o.getAsJsonObject("troca_na_vila"), TROCA_NA_VILA);
	}

	private Custos() {}

	static void registrar() {
		CommonLifecycleEvents.TAGS_LOADED.register((registros, cliente) -> {
			SABIDOS.clear();
			VEZES.clear();
		});
	}

	private static JsonObject ler() {
		try (InputStream in = Custos.class.getResourceAsStream("/galetocraft_dados/obra.json")) {
			if (in == null)
				throw new IllegalStateException("obra.json ausente");
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("Erro lendo obra.json", e);
		}
	}

	private static Material material(String id) {
		final Material m = Material.de(id);
		if (m == null)
			throw new IllegalStateException("obra.json: não existe o material " + id);
		return m;
	}

	private static int decimos(String numero) {
		final double d = Double.parseDouble(numero) * UM;
		if (d < 0 || d != Math.rint(d))
			throw new IllegalStateException("obra.json: " + numero + " tem mais de uma casa depois da vírgula, ou é negativo");
		return (int) d;
	}

	private static Item item(String nome) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.parse(nome)).orElseThrow(() -> new IllegalStateException("obra.json: não existe o item " + nome));
	}

	/** Um bloco do Minecraft tem de existir; os do mod só existem depois que ele abre, e ficam pelo nome. */
	private static Identifier bloco(String nome) {
		final Identifier id = Identifier.parse(nome);
		if (id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && !BuiltInRegistries.BLOCK.containsKey(id))
			throw new IllegalStateException("obra.json: não existe o bloco " + nome);
		return id;
	}

	/** "madeira 6, pano 3", em décimos, na ordem de {@link Material}. */
	private static int[] custo(String texto) {
		if (texto.isBlank())
			return DE_GRACA;
		final int[] c = new int[Material.values().length];
		for (String parte : texto.split(",")) {
			final String[] p = parte.trim().split(" ");
			c[material(p[0]).ordinal()] = decimos(p[1]);
		}
		return c;
	}

	private static void trocas(JsonObject o, Map<Identifier, Identifier> onde) {
		o.entrySet().forEach(e -> onde.put(bloco(e.getKey()), e.getValue().getAsString().isEmpty() ? BuiltInRegistries.BLOCK.getKey(Blocks.AIR) : bloco(e.getValue().getAsString())));
	}

	private static Predicate<BlockState> familia(String nome) {
		if (nome.startsWith("#")) {
			final TagKey<Block> grupo = TagKey.create(Registries.BLOCK, Identifier.parse(nome.substring(1)));
			return s -> s.is(grupo);
		}
		final var forma = java.util.regex.Pattern.compile(Arrays.stream(nome.split("\\*", -1)).map(java.util.regex.Pattern::quote).reduce((a, b) -> a + ".*" + b).orElseThrow());
		return s -> forma.matcher(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath()).matches();
	}

	// ---------------------------------------------------------------- quanto vale o que está nos baús

	/** O que esta pilha vale por unidade, ou null se não é material de obra. Coisa com nome ou encanto é de alguém: não conta. */
	public static @Nullable Valor valor(ItemStack pilha) {
		final int vez = vez(pilha);
		return vez == NADA ? null : VALORES.get(vez);
	}

	/** A vez desta pilha na fila do que se gasta: a de número menor vai antes. {@link #NADA} = não é material. */
	static int vez(ItemStack pilha) {
		if (pilha.isEmpty() || !pilha.getComponentsPatch().isEmpty())
			return NADA;
		return VEZES.computeIfAbsent(pilha.getItem(), i -> {
			final Integer dele = VALE.get(i);
			return dele != null ? dele : GRUPO_VALE.entrySet().stream().filter(g -> pilha.is(g.getKey())).findFirst().map(Map.Entry::getValue).orElse(NADA);
		});
	}

	/** As coisas em que volta uma sobra deste material, da que vale mais para a que vale menos. */
	static List<Troco> troco(Material m) {
		return TROCO.get(m);
	}

	// ---------------------------------------------------------------- quanto custa cada bloco

	/** Quanto custa pôr este bloco, em décimos de cada material. O que ninguém sabe o que é custa uma pedra. */
	public static int[] de(BlockState estado) {
		final int[] um = SABIDOS.computeIfAbsent(estado.getBlock(), b -> {
			final int[] sabido = sabido(b.defaultBlockState());
			return sabido != null ? sabido : so(Material.PEDRA);
		});
		final int vezes = vezes(estado);
		return vezes == 1 ? um : Arrays.stream(um).map(n -> n * vezes).toArray();
	}

	/** O preço escrito em obra.json; se não há, um só do material que ele parece ser quando alguém bate nele. Null = nem isso. */
	static int @Nullable [] sabido(BlockState estado) {
		final int[] escrito = escrito(estado);
		if (escrito != null || estado.isAir())
			return escrito != null ? escrito : DE_GRACA;
		final SoundType som = estado.getSoundType();
		return DE_PLANTA.contains(som) ? DE_GRACA : DE_MADEIRA.contains(som) ? so(Material.MADEIRA) : DE_METAL.contains(som) ? so(Material.METAL) : DE_BARRO.contains(som) ? so(Material.BARRO)
				: DE_VIDRO.contains(som) ? so(Material.VIDRO) : som == SoundType.WOOL ? so(Material.PANO) : DE_PEDRA.contains(som) ? so(Material.PEDRA) : null;
	}

	private static int[] so(Material m) {
		final int[] c = new int[Material.values().length];
		c[m.ordinal()] = UM;
		return c;
	}

	/** O que está escrito em obra.json para este bloco ou para a família dele, ou null. */
	static int @Nullable [] escrito(BlockState estado) {
		final int[] certo = CUSTA.get(BuiltInRegistries.BLOCK.getKey(estado.getBlock()));
		if (certo != null)
			return certo;
		for (var f : FAMILIAS.entrySet())
			if (f.getKey().test(estado))
				return f.getValue();
		return null;
	}

	/** Laje dupla são duas; vela e pepino-do-mar vão até quatro no mesmo lugar. */
	private static int vezes(BlockState s) {
		if (s.hasProperty(SlabBlock.TYPE) && s.getValue(SlabBlock.TYPE) == SlabType.DOUBLE)
			return 2;
		if (s.hasProperty(CandleBlock.CANDLES))
			return s.getValue(CandleBlock.CANDLES);
		return s.getBlock() instanceof SeaPickleBlock ? s.getValue(SeaPickleBlock.PICKLES) : 1;
	}

	// ---------------------------------------------------------------- o que não entra numa planta

	/** O bloco que entra na planta no lugar deste (null = o próprio). */
	static @Nullable BlockState troca(Block bloco, boolean daVila) {
		final Identifier id = BuiltInRegistries.BLOCK.getKey(bloco), outro = daVila && TROCA_NA_VILA.containsKey(id) ? TROCA_NA_VILA.get(id) : TROCA.get(id);
		return outro == null ? null : BuiltInRegistries.BLOCK.getValue(outro).defaultBlockState();
	}

	/** Para os testes: este nome de bloco, do mod ou do jogo, está escrito em obra.json (no preço ou no que se troca)? */
	static boolean testeConhece(Identifier bloco, boolean daVila) {
		return CUSTA.containsKey(bloco) || TROCA.containsKey(bloco) || daVila && TROCA_NA_VILA.containsKey(bloco);
	}

	/** Para os testes: tudo o que tem valor. */
	static List<Item> testeQueValem() {
		return BuiltInRegistries.ITEM.stream().filter(i -> valor(new ItemStack(i)) != null).toList();
	}
}
