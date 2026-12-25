package br.galetocraft.trabalho.companheiro;

import java.util.List;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** O que o companheiro tira do mundo vai direto para a mochila; não coube, para o alforje dele; não coube, no pé da pessoa. */
final class Entrega {
	private Entrega() {}

	static void dar(ServerPlayer quem, List<ItemStack> oque) {
		if (quem.hasInfiniteMaterials())
			return;
		for (ItemStack s : oque) {
			guardar(quem, s);
			if (!s.isEmpty())
				quem.drop(s, false);
		}
	}

	/** Na mochila e no alforje; o que não coube fica na pilha. */
	static void guardar(ServerPlayer quem, ItemStack s) {
		final int antes = s.getCount();
		quem.getInventory().add(s);
		Alforje.guardar(quem, s);
		if (s.getCount() < antes)
			quem.level().playSound(null, quem.getX(), quem.getY(), quem.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2f, (quem.getRandom().nextFloat() - quem.getRandom().nextFloat()) * 1.4f + 2);
	}
}
