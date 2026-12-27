package br.galetocraft.trabalho.base;

import java.util.stream.IntStream;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** Um bloco com nove espaços dentro. O funil de baixo tira o que sobra; o de cima e os dos lados põem o que serve ali. */
public interface Caixa extends WorldlyContainer {
	int ESPACOS = 9;

	SimpleContainer caixa();

	/** Serve aqui dentro, posto pela mão ou pelo funil? */
	boolean entra(ItemStack oque);

	/** Quantos destes podem ir embora pelo funil ou com quem carrega (os outros são do trabalho). */
	int sobram(ItemStack oque);

	@Override
	default int getContainerSize() {
		return caixa().getContainerSize();
	}

	@Override
	default boolean isEmpty() {
		return caixa().isEmpty();
	}

	@Override
	default ItemStack getItem(int i) {
		return caixa().getItem(i);
	}

	@Override
	default ItemStack removeItem(int i, int quantos) {
		final ItemStack tirei = caixa().removeItem(i, quantos);
		if (!tirei.isEmpty())
			setChanged();
		return tirei;
	}

	@Override
	default ItemStack removeItemNoUpdate(int i) {
		return caixa().removeItemNoUpdate(i);
	}

	@Override
	default void setItem(int i, ItemStack oque) {
		caixa().setItem(i, oque);
		setChanged();
	}

	@Override
	default void clearContent() {
		caixa().clearContent();
		setChanged();
	}

	@Override
	default boolean stillValid(Player jogador) {
		return Container.stillValidBlockEntity((BlockEntity) this, jogador);
	}

	@Override
	default boolean canPlaceItem(int i, ItemStack oque) {
		return entra(oque);
	}

	@Override
	default int[] getSlotsForFace(Direction lado) {
		return IntStream.range(0, getContainerSize()).toArray();
	}

	@Override
	default boolean canPlaceItemThroughFace(int i, ItemStack oque, @Nullable Direction lado) {
		return lado != Direction.DOWN && entra(oque);
	}

	@Override
	default boolean canTakeItemThroughFace(int i, ItemStack oque, Direction lado) {
		return lado == Direction.DOWN && sobram(oque) > 0;
	}
}
