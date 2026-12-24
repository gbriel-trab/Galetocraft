package br.galetocraft.registro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Blocos do terreiro. Cada parte do mod registra os seus na própria classe com {@link #registrar(String, Function,
 * BlockBehaviour.Properties)}, e eles entram sozinhos na aba "Galetocraft" do modo criativo.
 */
public final class ModBlocos {
	private static final List<Block> TODOS = new ArrayList<>();

	private ModBlocos() {}

	/** Registra um bloco e o item dele com o mesmo nome. */
	public static <T extends Block> T registrar(String nome, Function<BlockBehaviour.Properties, T> fabrica, BlockBehaviour.Properties propriedades) {
		return registrar(nome, fabrica, propriedades, new Item.Properties());
	}

	/** Registra um bloco e o item dele, com as propriedades do item. */
	public static <T extends Block> T registrar(String nome, Function<BlockBehaviour.Properties, T> fabrica, BlockBehaviour.Properties propriedades,
			Item.Properties doItem) {
		final T bloco = Registry.register(BuiltInRegistries.BLOCK, GaletocraftMod.id(nome),
				fabrica.apply(propriedades.setId(ResourceKey.create(Registries.BLOCK, GaletocraftMod.id(nome)))));
		Registry.register(BuiltInRegistries.ITEM, GaletocraftMod.id(nome), new BlockItem(bloco,
				doItem.useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, GaletocraftMod.id(nome)))));
		TODOS.add(bloco);
		return bloco;
	}

	/** Registra a memória de um bloco (BlockEntity). */
	public static <T extends BlockEntity> BlockEntityType<T> memoria(String nome, FabricBlockEntityTypeBuilder.Factory<T> fabrica, Block... blocos) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, GaletocraftMod.id(nome), FabricBlockEntityTypeBuilder.create(fabrica, blocos).build());
	}

	public static List<Block> todos() {
		return Collections.unmodifiableList(TODOS);
	}

	/** Chamado depois que todos os blocos foram registrados: cria a aba do modo criativo. */
	public static void registrar() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, GaletocraftMod.id("galetocraft"), FabricItemGroup.builder()
				.title(Textos.t("aba")).icon(() -> new ItemStack(ModItens.PENA_CAPTURA)).displayItems((parametros, saida) -> {
					ModItens.todos().forEach(saida::accept);
					TODOS.forEach(saida::accept);
					ModItens.OVOS_GALOS.forEach(saida::accept);
				}).build());
	}
}
