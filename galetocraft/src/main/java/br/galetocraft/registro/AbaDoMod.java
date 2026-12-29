package br.galetocraft.registro;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.QuadrosDasAlas;
import br.galetocraft.ninho.OvoItem;
import br.galetocraft.registro.ModBlocos.ComDesenhos;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * A aba do mod no modo criativo, com tudo o que é dele, do que se usa primeiro ao que é só da vila. O que não está em
 * {@link #ORDEM} entra sozinho depois, na ordem em que foi registrado: item novo nunca fica de fora.
 */
public final class AbaDoMod {
	/** Capturar, plantar e explorar; treinar; comer; a casa e o trabalho; os desafios. O resto vem atrás. */
	private static final List<String> ORDEM = List.of("pena_captura", "pena_sereno", "pena_toca", "pena_molhada", "pena_chumbo", "pena_vento", "pena_pintada",
			"pena_figurinha", "pena_primeira", "pena_cafune", "pena_teimosa", "pena_mestra", "quirera", "cafe_coado", "apito_de_taquara", "vassoura", "ninho_do_mato",
			"milho", "milho_assado", "racao_de_treino", "angu_reforcado", "pimenta_malagueta", "rapadura", "guizo", "chapeu_de_palha", "lenco_no_pescoco", "botina",
			"matraca", "laco_do_ninho", "broa_de_fuba", "caldo_de_cana", "cha_de_boldo", "tapioca", "pao_de_queijo", "cuscuz", "coxinha_de_jaca", "abara", "cocada",
			"graos", "poleiro", "ninho_de_choco", "anilha_de_cobre", "anilha_de_ferro", "anilha_de_ouro", "ovo_de_galeto", "rede", "balanca", "galo_do_telhado", "estaca", "prancheta", "cocho", "bica", "fole", "dinamo", "pesqueiro",
			"escada_galinheiro", "espantalho", "porteira_de_corrida");
	/** Continuam funcionando em quem já os tem, mas ninguém mais faz um: a estaca de trabalho faz o mesmo, no mundo de verdade. */
	private static final Set<String> APOSENTADOS = Set.of("pedreira", "toco");
	private static CreativeModeTab aba;

	private AbaDoMod() {}

	static void registrar() {
		aba = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, GaletocraftMod.id("galetocraft"), FabricItemGroup.builder()
				.title(Textos.t("aba")).icon(() -> new ItemStack(ModItens.PENA_CAPTURA)).displayItems((com, saida) -> tudo(com.holders(), saida::accept)).build());
		// e onde o Minecraft guarda coisas parecidas, para quem procura lá
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
			e.accept(ModItens.PENA_CAPTURA);
			ModItens.PENAS_ESPECIAIS.values().forEach(e::accept);
		});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS)
				.register(e -> ModItens.todos().stream().filter(i -> i.components().has(DataComponents.FOOD)).forEach(e::accept));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(e -> ModItens.OVOS_GALOS.forEach(e::accept));
	}

	/** A aba, para o botão da tela do criativo. */
	public static CreativeModeTab aba() {
		return aba;
	}

	/** Tudo o que é do mod, na ordem da aba. */
	static void tudo(HolderLookup.Provider registros, Consumer<ItemStack> saida) {
		final Map<Item, List<ItemStack>> resto = new LinkedHashMap<>();
		ModItens.todos().forEach(i -> resto.put(i, List.of(new ItemStack(i))));
		resto.put(OvoItem.ITEM, OvoItem.exemplos()); // um de cada galeto que faz ninho
		for (Block b : ModBlocos.todos()) {
			final Item dele = BuiltInRegistries.ITEM.getValue(BuiltInRegistries.BLOCK.getKey(b));
			resto.put(dele, b instanceof ComDesenhos varios ? varios.desenhos() : List.of(new ItemStack(dele)));
		}
		APOSENTADOS.forEach(id -> resto.remove(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id))));
		final List<ItemStack> ordem = new ArrayList<>();
		for (String id : ORDEM) {
			final List<ItemStack> este = resto.remove(BuiltInRegistries.ITEM.getValue(GaletocraftMod.id(id)));
			if (este != null)
				ordem.addAll(este);
		}
		resto.values().forEach(ordem::addAll);
		QuadrosDasAlas.todos(registros).forEach(ordem::add);
		ModItens.OVOS_GALOS.forEach(o -> ordem.add(new ItemStack(o)));
		ordem.forEach(saida);
	}

	/** Os nomes de {@link #ORDEM} que não existem mais: tem de estar vazio. */
	static List<Identifier> quemSumiu() {
		return ORDEM.stream().map(GaletocraftMod::id).filter(i -> !BuiltInRegistries.ITEM.containsKey(i)).toList();
	}
}
