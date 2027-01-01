package br.galetocraft.registro;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.ApitoItem;
import br.galetocraft.captura.CafeCoado;
import br.galetocraft.captura.PenaCapturaItem;
import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.captura.PenaEspecialItem;
import br.galetocraft.captura.QuireraItem;
import br.galetocraft.chefe.BauDoChefe;
import br.galetocraft.itens.AgradoItem;
import br.galetocraft.itens.CornetaItem;
import br.galetocraft.itens.PlumaViva;
import br.galetocraft.itens.RedeDeDescanso;
import br.galetocraft.comercio.GraosItem;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.itens.ItemDoTerreiro;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Rarity;
import br.galetocraft.entidade.GaloEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;

/** Registro dos itens do Galetocraft. */
public final class ModItens {
	/** XP acumulada da Pena de Captura (o nível 1..5 sai dela). */
	public static final DataComponentType<Long> PENA_XP = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GaletocraftMod.id("pena_xp"),
			DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

	/** A única Pena de Captura do treinador: pena com rubi central, não é arremessada nem consumida. */
	public static final Item PENA_CAPTURA = registrar("pena_captura", PenaCapturaItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.RARE).component(PENA_XP, 0L));

	/** Todos os itens do mod, menos blocos e ovos, na ordem da aba do criativo. */
	private static final List<Item> TODOS = new ArrayList<>(List.of(PENA_CAPTURA));

	/** As onze penas especiais ({@link PenaEspecial}), que se gastam quando capturam. */
	public static final Map<PenaEspecial, Item> PENAS_ESPECIAIS = new EnumMap<>(PenaEspecial.class);

	static {
		for (PenaEspecial p : PenaEspecial.values())
			PENAS_ESPECIAIS.put(p, novo(p.id, i -> new PenaEspecialItem(p, i), new Item.Properties().stacksTo(16)
					.rarity(p == PenaEspecial.MESTRA ? Rarity.EPIC : Rarity.UNCOMMON)));
	}

	// na Rinha, uma por vez (também se come fora dela)
	public static final Item BROA_DE_FUBA = novo("broa_de_fuba", ItemDoTerreiro::new, comida(5, 0.6f).stacksTo(16));
	public static final Item CALDO_DE_CANA = novo("caldo_de_cana", ItemDoTerreiro::new, bebida(Consumables.DEFAULT_DRINK).stacksTo(16));
	/** Fora da Rinha limpa os efeitos do corpo, como o leite: num mundo sem vaca, é quem faz esse serviço. */
	public static final Item CHA_DE_BOLDO = novo("cha_de_boldo", ItemDoTerreiro::new, bebida(Consumables.MILK_BUCKET).stacksTo(16));

	// marmitas: o galeto leva uma e come na próxima Rinha
	public static final Item ANGU_REFORCADO = novo("angu_reforcado", AgradoItem::new, new Item.Properties().stacksTo(16));
	public static final Item PIMENTA_MALAGUETA = novo("pimenta_malagueta", AgradoItem::new, new Item.Properties().stacksTo(16));
	public static final Item RAPADURA = novo("rapadura", AgradoItem::new, new Item.Properties().stacksTo(16));

	// adereços: o galeto usa em toda Rinha, e o item volta quando é tirado
	public static final Item GUIZO = novo("guizo", AgradoItem::new, new Item.Properties().stacksTo(1));
	public static final Item CHAPEU_DE_PALHA = novo("chapeu_de_palha", AgradoItem::new, new Item.Properties().stacksTo(1));
	public static final Item LENCO_NO_PESCOCO = novo("lenco_no_pescoco", AgradoItem::new, new Item.Properties().stacksTo(1));
	public static final Item BOTINA = novo("botina", AgradoItem::new, new Item.Properties().stacksTo(1));
	public static final Item MATRACA = novo("matraca", AgradoItem::new, new Item.Properties().stacksTo(1));
	public static final Item LACO_DO_NINHO = novo("laco_do_ninho", AgradoItem::new, new Item.Properties().stacksTo(1));
	public static final Item CANELEIRA = novo("caneleira", AgradoItem::new, new Item.Properties().stacksTo(1));
	public static final Item COFRINHO = novo("cofrinho", AgradoItem::new, new Item.Properties().stacksTo(1));

	static {
		// os que só se conseguem num lugar do mundo: 23 de carregar e 7 de usar na Rinha ({@link br.galetocraft.itens.ItemDeRinha#exclusivo})
		for (String id : List.of("cantil", "taiko", "espelho_de_obsidiana", "chifre_de_banquete", "antolhos", "poncho", "ampulheta", "sombrinha", "luneta", "oculos_de_aviador",
				"domino", "bumerangue", "mascara_de_baile", "caixinha_de_musica", "bombinhas", "gongo", "catavento", "ancora", "cuia", "trevo", "pedra_de_amolar",
				"moeda_de_duas_caras", "pipa"))
			novo(id, AgradoItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
		for (String id : List.of("sais_de_cheiro", "sopa_de_pedra", "disco_riscado", "limao_em_conserva", "quebra_queixo", "tinta_de_lula", "gengibre"))
			novo(id, ItemDoTerreiro::new, new Item.Properties().stacksTo(16));
	}

	// o que se dá ao galeto e age na hora ({@link br.galetocraft.itens.Trato})
	public static final Item MILHO_DOURADO = novo("milho_dourado", AgradoItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
	public static final Item ESPIGA_GRANDE = novo("espiga_grande", AgradoItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
	public static final Item ESPIGA_MEDIA = novo("espiga_media", AgradoItem::new, new Item.Properties().stacksTo(16));
	public static final Item ESPIGA_PEQUENA = novo("espiga_pequena", AgradoItem::new, new Item.Properties().stacksTo(16));
	public static final Item BANHO_DE_FOLHAS = novo("banho_de_folhas", AgradoItem::new, new Item.Properties().stacksTo(16));
	public static final Item PURPURINA = novo("purpurina", AgradoItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

	// treino e mato
	public static final Item RACAO_DE_TREINO = novo("racao_de_treino", AgradoItem::new, new Item.Properties().stacksTo(16));
	public static final Item QUIRERA = novo("quirera", QuireraItem::new, new Item.Properties().stacksTo(16));
	public static final Item CAFE_COADO = novo("cafe_coado", CafeCoado::new, new Item.Properties().stacksTo(16));
	public static final Item APITO_DE_TAQUARA = novo("apito_de_taquara", ApitoItem::new, new Item.Properties().stacksTo(1));

	// o que ajuda a pessoa ({@link br.galetocraft.itens.Uteis})
	public static final Item BUSSOLA = novo("bussola", ItemDoTerreiro::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	public static final Item CORNETA = novo("corneta", CornetaItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
	/** A de cada Encantado: a espécie vai na pilha. */
	public static final Item PLUMA_VIVA = novo("pluma_viva", PlumaViva::new, new Item.Properties().rarity(Rarity.UNCOMMON));
	public static final Item REDE_DE_DESCANSO = novo("rede_de_descanso", RedeDeDescanso::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	public static final Item PARAQUEDAS = novo("paraquedas", ItemDoTerreiro::new, new Item.Properties().stacksTo(1));
	public static final Item IMA = novo("ima", ItemDoTerreiro::new, new Item.Properties().stacksTo(1));
	public static final Item SELA = novo("sela", ItemDoTerreiro::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	public static final Item BOLSA_QUENTE = novo("bolsa_quente", ItemDoTerreiro::new, new Item.Properties().stacksTo(16));
	/** Os baús dos chefões. */
	public static final Item BAU_DE_BRONZE = novo("bau_de_bronze", p -> new BauDoChefe(0, p), new Item.Properties().stacksTo(1).fireResistant());
	public static final Item BAU_DE_PRATA = novo("bau_de_prata", p -> new BauDoChefe(1, p), new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());
	public static final Item BAU_DE_OURO = novo("bau_de_ouro", p -> new BauDoChefe(2, p), new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());

	/** Um quarto de um mapa rasgado, para juntar na mesa. */
	public static final Item PEDACO_DE_MAPA = novo("pedaco_de_mapa", br.galetocraft.rasgado.PedacoDeMapa::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

	/** A máquina que o fotógrafo da praça empresta. */
	public static final Item MAQUINA_EMPRESTADA = novo("maquina_emprestada", br.galetocraft.foto.MaquinaEmprestada::new, new Item.Properties().stacksTo(1));

	// comida de gente
	public static final Item TAPIOCA = novo("tapioca", ItemDoTerreiro::new, comida(5, 0.6f));
	public static final Item PAO_DE_QUEIJO = novo("pao_de_queijo", ItemDoTerreiro::new, comida(4, 0.8f));
	public static final Item CUSCUZ = novo("cuscuz", ItemDoTerreiro::new, comida(6, 0.7f));
	public static final Item COXINHA_DE_JACA = novo("coxinha_de_jaca", ItemDoTerreiro::new, comida(7, 0.7f));
	public static final Item ABARA = novo("abara", ItemDoTerreiro::new, comida(7, 0.8f));
	public static final Item COCADA = novo("cocada", ItemDoTerreiro::new, comida(3, 0.4f));

	/** Um punhado: dez Grãos, para dar a um amigo ou largar no baú. Clicando, vão para o Papo. */
	public static final Item GRAOS = novo("graos", GraosItem::new, new Item.Properties());

	/** Ovos geradores das espécies ("&lt;id&gt;_spawn_egg"), na ordem do Galetário. */
	public static final List<Item> OVOS_GALOS;

	static {
		final List<Item> ovos = new ArrayList<>();
		final List<EntityType<GaloEntity>> galos = new ArrayList<>(ModEntidades.GALOS);
		galos.sort(Comparator.comparingInt(t -> DadosGaletocraft.get().lugar(ModEntidades.id(t))));

		for (EntityType<GaloEntity> tipo : galos) {
			ovos.add(registrar(ModEntidades.id(tipo) + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(tipo)));
		}

		OVOS_GALOS = Collections.unmodifiableList(ovos);
	}

	private static Item.Properties comida(int fome, float sustento) {
		return new Item.Properties().food(new FoodProperties.Builder().nutrition(fome).saturationModifier(sustento).build());
	}

	private static Item.Properties bebida(Consumable jeito) {
		return new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).alwaysEdible().build(), jeito);
	}

	/** Item que aparece na aba do mod, nesta ordem. */
	public static <T extends Item> T novo(String nome, Function<Item.Properties, T> fabrica, Item.Properties propriedades) {
		final T item = registrar(nome, fabrica, propriedades);
		TODOS.add(item);
		return item;
	}

	/** Todos os itens do mod, menos blocos e ovos, na ordem da aba. */
	public static List<Item> todos() {
		return Collections.unmodifiableList(TODOS);
	}

	private static <T extends Item> T registrar(String nome, Function<Item.Properties, T> fabrica, Item.Properties propriedades) {
		ResourceKey<Item> chave = ResourceKey.create(Registries.ITEM, GaletocraftMod.id(nome));
		T item = fabrica.apply(propriedades.setId(chave));
		Registry.register(BuiltInRegistries.ITEM, chave, item);
		return item;
	}

	public static void registrar() {}

	private ModItens() {}
}
