package br.galetocraft.comercio;

import java.util.stream.IntStream;

import br.galetocraft.comercio.DadosComercio.Lote;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A mochila na hora do negócio: o que dela serve de mercadoria, o que sai e se cabe o que entra. */
public final class Mochila {
	/** De onde sai o que se vende: a mochila, a barra e a mão esquerda; o que está vestido não conta. */
	private static final int[] LUGARES = IntStream.concat(IntStream.range(0, Inventory.INVENTORY_SIZE), IntStream.of(Inventory.SLOT_OFFHAND)).toArray();

	private Mochila() {}

	/** Isto serve de mercadoria? Só do jeito que veio do mundo: coisa com nome, encanto ou estampa ninguém vende sem querer. */
	private static boolean serve(Lote lote, ItemStack pilha) {
		return lote.serve(pilha) && pilha.getComponentsPatch().isEmpty();
	}

	/** Quantas dessas coisas ele tem na mochila e nas mãos. */
	public static int quantos(Player p, Lote lote) {
		int n = 0;
		for (int i : LUGARES)
			if (serve(lote, p.getInventory().getItem(i)))
				n += p.getInventory().getItem(i).getCount();
		return n;
	}

	static void tirar(ServerPlayer p, Lote lote) {
		int falta = lote.quantos();
		for (int i : LUGARES) {
			final ItemStack pilha = p.getInventory().getItem(i);
			if (falta > 0 && serve(lote, pilha)) {
				final int leva = Math.min(falta, pilha.getCount());
				pilha.shrink(leva);
				falta -= leva;
			}
		}
	}

	/**
	 * Cabe inteira na mochila? Numa troca, o que ele entrega sai antes: a pilha que vai embora inteira deixa a vaga dela.
	 *
	 * @param sai o que o jogador entrega ({@link Lote#NADA} = é uma compra)
	 */
	static boolean cabe(Inventory mochila, ItemStack pilha, Lote sai) {
		int cabem = 0, falta = sai.quantos();
		for (ItemStack aqui : mochila.getNonEquipmentItems()) {
			final int leva = serve(sai, aqui) ? Math.min(falta, aqui.getCount()) : 0;
			falta -= leva;
			cabem += aqui.getCount() == leva ? pilha.getMaxStackSize() : ItemStack.isSameItemSameComponents(aqui, pilha) ? aqui.getMaxStackSize() - aqui.getCount() : 0;
		}
		return cabem >= pilha.getCount();
	}
}
