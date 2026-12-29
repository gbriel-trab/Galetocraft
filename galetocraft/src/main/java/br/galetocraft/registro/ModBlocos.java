package br.galetocraft.registro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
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

	/** Um bloco de muitos desenhos: na aba do modo criativo aparece um item de cada. */
	public interface ComDesenhos {
		List<ItemStack> desenhos();
	}

	/** Registra um bloco e o item dele com o mesmo nome. */
	public static <T extends Block> T registrar(String nome, Function<BlockBehaviour.Properties, T> fabrica, BlockBehaviour.Properties propriedades) {
		return registrar(nome, fabrica, propriedades, new Item.Properties());
	}

	/** Registra um bloco e o item dele, com as propriedades do item. */
	public static <T extends Block> T registrar(String nome, Function<BlockBehaviour.Properties, T> fabrica, BlockBehaviour.Properties propriedades,
			Item.Properties doItem) {
		return registrar(nome, fabrica, propriedades, doItem, BlockItem::new);
	}

	/** Só o bloco, sem item com o nome dele nem lugar na aba: o pé da planta, que se põe com o grão. */
	public static <T extends Block> T soBloco(String nome, Function<BlockBehaviour.Properties, T> fabrica, BlockBehaviour.Properties propriedades) {
		return Registry.register(BuiltInRegistries.BLOCK, GaletocraftMod.id(nome),
				fabrica.apply(propriedades.setId(ResourceKey.create(Registries.BLOCK, GaletocraftMod.id(nome)))));
	}

	/** O mesmo, com um item próprio: o que escolhe sozinho em que lugar o bloco vai. */
	public static <T extends Block> T registrar(String nome, Function<BlockBehaviour.Properties, T> fabrica, BlockBehaviour.Properties propriedades,
			Item.Properties doItem, BiFunction<Block, Item.Properties, BlockItem> item) {
		final T bloco = Registry.register(BuiltInRegistries.BLOCK, GaletocraftMod.id(nome),
				fabrica.apply(propriedades.setId(ResourceKey.create(Registries.BLOCK, GaletocraftMod.id(nome)))));
		Registry.register(BuiltInRegistries.ITEM, GaletocraftMod.id(nome), item.apply(bloco,
				doItem.useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, GaletocraftMod.id(nome)))));
		TODOS.add(bloco);
		return bloco;
	}

	/**
	 * O item que diz para que o bloco serve, como os outros itens do mod: {@code block.galetocraft.<nome>.dica} (o que faz) e
	 * {@code block.galetocraft.<nome>.como} (como se usa).
	 */
	public static Item.Properties comDica(String nome) {
		final String chave = "block." + GaletocraftMod.MOD_ID + "." + nome;
		return new Item.Properties().component(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable(chave + ".dica").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
				Component.translatable(chave + ".como").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))));
	}

	/** Registra a memória de um bloco (BlockEntity). */
	public static <T extends BlockEntity> BlockEntityType<T> memoria(String nome, FabricBlockEntityTypeBuilder.Factory<T> fabrica, Block... blocos) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, GaletocraftMod.id(nome), FabricBlockEntityTypeBuilder.create(fabrica, blocos).build());
	}

	public static List<Block> todos() {
		return Collections.unmodifiableList(TODOS);
	}

	/** Chamado depois que todos os blocos foram registrados: cria a aba do modo criativo. */
	/** As construções que nascem sozinhas no mapa e as terras de cada espécie ({@code terra}). */
	public static final net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType PECA_SOLTA = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, GaletocraftMod.id("solta"),
			(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.StructureTemplateType) br.galetocraft.terra.PecasSoltas::ler);
	public static final net.minecraft.world.level.levelgen.structure.StructureType<br.galetocraft.terra.Solta> SOLTA = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			GaletocraftMod.id("solta"), () -> br.galetocraft.terra.Solta.CODEC);
	public static final net.minecraft.world.level.levelgen.structure.StructureType<br.galetocraft.terra.TerraEstrutura> TERRA = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			GaletocraftMod.id("terra"), () -> br.galetocraft.terra.TerraEstrutura.CODEC);

	public static void registrar() {
		AbaDoMod.registrar();
	}
}
