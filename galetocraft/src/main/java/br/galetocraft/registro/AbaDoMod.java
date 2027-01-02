package br.galetocraft.registro;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.itens.PlumaViva;
import br.galetocraft.ninho.OvoItem;
import br.galetocraft.registro.ModBlocos.ComDesenhos;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * As abas do mod no modo criativo, uma para cada assunto: capturar, lutar, a casa, a comida, as vilas e os galetos. Dentro de cada uma, do que
 * se usa primeiro ao que se usa menos. O que não está em nenhuma lista entra sozinho no fim da aba que combina com ele: item novo nunca fica de
 * fora. O assunto de cada item também dá a cor da dica dele ({@link br.galetocraft.itens.FichaDoItem}).
 */
public enum AbaDoMod {
	/** Penas, o que chama galetos e o que ajuda a achar as coisas. */
	CAPTURA("pena_captura", "pena_sereno", "pena_toca", "pena_molhada", "pena_chumbo", "pena_vento", "pena_pintada", "pena_figurinha", "pena_primeira", "pena_cafune",
			"pena_teimosa", "pena_mestra", "quirera", "cafe_coado", "apito_de_taquara", "bussola", "corneta", "pluma_viva", "rede_de_descanso", "paraquedas", "ima", "sela",
			"bau_de_bronze", "bau_de_prata", "bau_de_ouro", "vassoura", "galo_do_telhado", "maquina_emprestada", "pedaco_de_mapa", "bau_do_galeto", "ninho_do_mato", "graos"),
	/** O que o galeto leva, o que ele come antes e durante a luta, e o treino. */
	RINHA("guizo", "chapeu_de_palha", "lenco_no_pescoco", "botina", "matraca", "laco_do_ninho", "caneleira", "cofrinho",
			// um de cada vila, os dos baús de bronze, de prata e de ouro
			"cantil", "taiko", "espelho_de_obsidiana", "chifre_de_banquete", "antolhos", "poncho", "ampulheta", "sombrinha", "luneta", "oculos_de_aviador",
			"catavento", "ancora", "cuia", "trevo", "bumerangue", "bombinhas", "gongo", "pedra_de_amolar", "moeda_de_duas_caras", "pipa", "domino", "mascara_de_baile", "caixinha_de_musica",
			"angu_reforcado", "pimenta_malagueta", "rapadura", "broa_de_fuba", "caldo_de_cana", "cha_de_boldo",
			"sopa_de_pedra", "sais_de_cheiro", "disco_riscado", "limao_em_conserva", "quebra_queixo", "tinta_de_lula", "gengibre", "milho_dourado", "espiga_grande", "espiga_media", "espiga_pequena", "racao_de_treino", "banho_de_folhas", "escada_galinheiro", "espantalho", "porteira_de_corrida", "balanca"),
	/** Os móveis da base e os postos de trabalho. */
	CASA("caixa", "curador", "poleiro", "marco", "ninho_de_choco", "bolsa_quente", "anilha_de_cobre", "anilha_de_ferro", "anilha_de_ouro", "rede", "estaca", "prancheta", "cocho", "bica", "fole", "dinamo", "pesqueiro"),
	/** Tudo o que gente come. */
	COMIDA("milho", "milho_assado", "tapioca", "pao_de_queijo", "cuscuz", "coxinha_de_jaca", "abara", "cocada"),
	/** Enfeites, troféus e o que se acha nas vilas. */
	VILA("purpurina", "obra_prima_obra", "obra_prima_lenha", "obra_prima_mina", "obra_prima_plantio", "obra_prima_rega", "obra_prima_fogo", "obra_prima_energia", "obra_prima_carga",
			"obra_prima_pesca", "obra_prima_cuidado", "cata_vento", "biruta", "relogio_de_sol", "matriosca", "marionete", "vaso_dos_galos", "canoa_dupla", "barco_de_papiro", "flauta_dos_andes", "jardim_no_vidro", "vitral_de_cogumelos",
			"sino_de_bordo", "taca_da_copa", "copa_dos_espantalhos", "manto_pendurado", "cadeira_braseiro", "cadeira_mare", "cadeira_verdejar", "cadeira_cascalho", "cadeira_ventania", "cadeira_faisca", "cadeira_granizo", "cadeira_penumbra",
			"cadeira_terreiro",
			"boneco_braseiro", "boneco_mare", "boneco_verdejar", "boneco_cascalho",
			"boneco_ventania", "boneco_faisca", "boneco_granizo", "boneco_penumbra", "boneco_terreiro", "maquina_de_retrato", "pano_pintado", "palco", "banca", "quadro_de_pedidos", "placa_da_vila", "coisa_da_vila", "capacho",
			"ladrilho", "roda_riscada", "barro_pintado"),
	/** Os ovos: o que choca e o que faz aparecer cada galeto. */
	GALETOS("ovo_de_galeto");

	/** Continuam funcionando em quem já os tem, mas ninguém mais faz um: a estaca de trabalho faz o mesmo, no mundo de verdade. */
	private static final Set<String> APOSENTADOS = Set.of("pedreira", "toco");
	private static final Map<AbaDoMod, CreativeModeTab> ABAS = new EnumMap<>(AbaDoMod.class);

	private final List<String> ordem;
	/** Como o assunto se chama nos textos e nos desenhos: "captura", "rinha"... */
	public final String id = name().toLowerCase(Locale.ROOT);

	AbaDoMod(String... ordem) {
		this.ordem = List.of(ordem);
	}

	/** Este bloco ainda funciona, mas ninguém mais o faz? */
	public static boolean aposentado(Block b) {
		return APOSENTADOS.contains(BuiltInRegistries.BLOCK.getKey(b).getPath());
	}

	static void registrar() {
		for (AbaDoMod a : values()) // o número no nome é a ordem: o criativo põe as abas dos mods em ordem alfabética
			ABAS.put(a, Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, GaletocraftMod.id("aba_" + a.ordinal() + "_" + a.id), FabricItemGroup.builder()
					.title(Textos.t("aba." + a.id).withColor(0xFFE8B8)).backgroundTexture(GaletocraftMod.id("textures/gui/aba_do_criativo.png"))
					.icon(() -> new ItemStack(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(a == GALETOS ? "pirococo_spawn_egg" : a == VILA ? "cata_vento" : a.ordem.getFirst()))))
					.displayItems((com, saida) -> por(com.holders()).get(a).forEach(saida::accept)).build()));
		// a moldura da dica tem a cor do assunto
		DefaultItemComponentEvents.MODIFY.register(c -> c.modify(i -> de(i) != null, (b, i) -> b.set(DataComponents.TOOLTIP_STYLE, GaletocraftMod.id(de(i).id))));
		// e onde o Minecraft guarda coisas parecidas, para quem procura lá
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
			e.accept(ModItens.PENA_CAPTURA);
			ModItens.PENAS_ESPECIAIS.values().forEach(e::accept);
		});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS)
				.register(e -> ModItens.todos().stream().filter(i -> i.components().has(DataComponents.FOOD)).forEach(e::accept));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(e -> ModItens.OVOS_GALOS.forEach(e::accept));
	}

	/** A primeira aba, para o botão da tela do criativo. */
	public static CreativeModeTab aba() {
		return ABAS.get(CAPTURA);
	}

	public CreativeModeTab dela() {
		return ABAS.get(this);
	}

	public static boolean ehDoMod(CreativeModeTab aba) {
		return ABAS.containsValue(aba);
	}

	/** O assunto deste item; null = não é do mod. */
	public static @Nullable AbaDoMod de(Item item) {
		final Identifier quem = BuiltInRegistries.ITEM.getKey(item);
		if (!quem.getNamespace().equals(GaletocraftMod.MOD_ID))
			return null;
		for (AbaDoMod a : values())
			if (a.ordem.contains(quem.getPath()))
				return a;
		return item instanceof SpawnEggItem ? GALETOS : item instanceof BlockItem ? VILA : item.components().has(DataComponents.FOOD) ? COMIDA : CAPTURA;
	}

	/** Tudo o que é do mod, aba por aba, na ordem de cada uma. */
	static Map<AbaDoMod, List<ItemStack>> por(HolderLookup.Provider registros) {
		final Map<Item, List<ItemStack>> resto = new LinkedHashMap<>();
		ModItens.todos().forEach(i -> resto.put(i, List.of(new ItemStack(i))));
		resto.put(OvoItem.ITEM, OvoItem.exemplos()); // um de cada galeto que faz ninho
		resto.put(ModItens.PLUMA_VIVA, PlumaViva.exemplos());
		for (Block b : ModBlocos.todos()) {
			final Item dele = BuiltInRegistries.ITEM.getValue(BuiltInRegistries.BLOCK.getKey(b));
			resto.put(dele, b instanceof ComDesenhos varios ? varios.desenhos() : List.of(new ItemStack(dele)));
		}
		APOSENTADOS.forEach(id -> resto.remove(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id))));
		final Map<AbaDoMod, List<ItemStack>> abas = new EnumMap<>(AbaDoMod.class);
		for (AbaDoMod a : values()) {
			final List<ItemStack> desta = new ArrayList<>();
			for (String id : a.ordem) {
				final List<ItemStack> este = resto.remove(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)));
				if (este != null)
					desta.addAll(este);
			}
			abas.put(a, desta);
		}
		ModItens.OVOS_GALOS.forEach(o -> resto.putIfAbsent(o, List.of(new ItemStack(o))));
		resto.forEach((item, pilhas) -> abas.get(de(item)).addAll(pilhas));
		QuadrosDasAlas.todos(registros).forEach(abas.get(VILA)::add);
		return abas;
	}

	static void tudo(HolderLookup.Provider registros, Consumer<ItemStack> saida) {
		por(registros).values().forEach(l -> l.forEach(saida));
	}

	/** Os nomes das listas que não existem mais: tem de estar vazio. */
	static List<Identifier> quemSumiu() {
		return Stream.of(values()).flatMap(a -> a.ordem.stream()).map(GaletocraftMod::id).filter(i -> !BuiltInRegistries.ITEM.containsKey(i)).toList();
	}
}
