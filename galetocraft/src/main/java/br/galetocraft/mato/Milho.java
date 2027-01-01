package br.galetocraft.mato;

import java.util.Optional;
import java.util.function.Consumer;

import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.registro.ModBlocos;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.advancements.criterion.BlockPredicate;
import net.minecraft.advancements.criterion.ItemPredicate;
import net.minecraft.advancements.criterion.LocationPredicate;
import net.minecraft.advancements.criterion.StatePropertiesPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Milho: a roça do galista. O grão se planta em terra arada, o pé cresce até quase dois blocos e vira quirera, broa,
 * angu e milho assado. Vem do capim alto, dos ninhos do campo e da Casa de Ração. O desenho sai de ferramentas/gerar_roca.py.
 */
public final class Milho {
	/** De cada cem capins arrancados, quantos têm uma espiga. */
	private static final float NO_CAPIM = 0.05f;

	/** O pé de milho: como o trigo, com oito idades, mas alto. */
	public static final class Pe extends CropBlock {
		private static final int[] ALTURAS = { 4, 6, 9, 13, 18, 23, 27, 30 };

		private Pe(BlockBehaviour.Properties propriedades) {
			super(propriedades);
		}

		@Override
		protected ItemLike getBaseSeedId() {
			return ESPIGA;
		}

		@Override
		protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos pos, CollisionContext quem) {
			return Block.box(1, 0, 1, 15, ALTURAS[getAge(estado)], 15);
		}
	}

	/** A espiga: planta-se como semente e diz para que serve. */
	private static final class Espiga extends BlockItem {
		private Espiga(Item.Properties propriedades) {
			super(PE, propriedades.useItemDescriptionPrefix());
		}

		@Override
		public void appendHoverText(ItemStack pilha, TooltipContext contexto, TooltipDisplay exibicao, Consumer<Component> linhas, TooltipFlag flag) {
			ItemDoTerreiro.dizer(this, linhas);
		}
	}

	public static final Pe PE = ModBlocos.soBloco("pe_de_milho", Pe::new, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks()
			.instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY));
	public static final Item ESPIGA = ModItens.novo("milho", Espiga::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));
	public static final Item ASSADO = ModItens.novo("milho_assado", ItemDoTerreiro::new,
			new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).build()));

	private Milho() {}

	static void registrar() {
		CompostingChanceRegistry.INSTANCE.add(ESPIGA, 0.65f);
		LootTableEvents.MODIFY.register((qual, tabela, origem, registros) -> {
			if (!origem.isBuiltin())
				return;
			final LootPool.Builder espiga = LootPool.lootPool().add(LootItem.lootTableItem(ESPIGA))
					.when(LootItemRandomChanceCondition.randomChance(NO_CAPIM))
					.when(InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(registros.lookupOrThrow(Registries.ITEM), Items.SHEARS))));
			if (Blocks.SHORT_GRASS.getLootTable().equals(Optional.of(qual)))
				tabela.withPool(espiga);
			else if (Blocks.TALL_GRASS.getLootTable().equals(Optional.of(qual))) // as duas metades caem juntas: sorteia só a primeira, a que ainda tem a outra de pé
				tabela.withPool(espiga.when(AnyOfCondition.anyOf(inteiro(registros, DoubleBlockHalf.LOWER, 1), inteiro(registros, DoubleBlockHalf.UPPER, -1))));
		});
	}

	/** Esta metade do capim alto, com a outra ainda no lugar. */
	private static LootItemCondition.Builder inteiro(HolderLookup.Provider registros, DoubleBlockHalf metade, int outra) {
		return AllOfCondition.allOf(
				LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.TALL_GRASS)
						.setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(DoublePlantBlock.HALF, metade)),
				LocationCheck.checkLocation(LocationPredicate.Builder.location().setBlock(BlockPredicate.Builder.block().of(registros.lookupOrThrow(Registries.BLOCK), Blocks.TALL_GRASS)
						.setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(DoublePlantBlock.HALF, metade.getOtherHalf()))), new BlockPos(0, outra, 0)));
	}
}
