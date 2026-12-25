package br.galetocraft.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** O fogo de uma fornalha por dentro: é assim que o fole da base a mantém acesa sem gastar carvão. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface FornalhaAcesso {
	@Accessor("litTimeRemaining")
	int galetocraft$fogo();

	@Accessor("litTimeRemaining")
	void galetocraft$fogo(int ticks);

	@Accessor("litTotalTime")
	void galetocraft$fogoInteiro(int ticks);

	@Accessor("cookingTimer")
	int galetocraft$assando();

	@Accessor("cookingTimer")
	void galetocraft$assando(int ticks);

	@Accessor("cookingTotalTime")
	int galetocraft$paraAssar();

	@Accessor("items")
	NonNullList<ItemStack> galetocraft$dentro();

	@Accessor("quickCheck")
	RecipeManager.CachedCheck<SingleRecipeInput, ? extends AbstractCookingRecipe> galetocraft$receitas();

	@Invoker("canBurn")
	static boolean galetocraft$assa(RegistryAccess registros, @Nullable RecipeHolder<? extends AbstractCookingRecipe> receita, SingleRecipeInput entra,
			NonNullList<ItemStack> dentro, int cabe) {
		throw new AssertionError();
	}
}
