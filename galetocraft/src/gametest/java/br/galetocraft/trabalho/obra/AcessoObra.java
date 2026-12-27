package br.galetocraft.trabalho.obra;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Abre às cenas de teste o que a obra guarda para si. */
public final class AcessoObra {
	private AcessoObra() {}

	/** Quanto há de cada material na prancheta e nos baús dela, em décimos. */
	public static int[] estoque(ServerLevel mundo, Prancheta p) {
		return p.estoque(mundo);
	}

	/** Quantos lugares da planta não estão como ela pede. */
	public static String errados(ServerLevel mundo, Encaixe casa) {
		int n = 0;
		final StringBuilder quais = new StringBuilder();
		for (int i = 0; i < casa.planta().lugares(); i++) {
			final var pede = casa.estado(i);
			if (pede == null || pede.isAir() || Planta.igual(mundo.getBlockState(casa.onde(i)), pede))
				continue;
			if (i < casa.planta().largura() * casa.planta().fundo() && casa.planta().chao(i) != Planta.Chao.BLOCO && Canteiro.firme(mundo, casa.onde(i)))
				continue; // a pedra escondida só vai onde não há chão
			if (n++ < 6)
				quais.append(' ').append(casa.onde(i).toShortString()).append(": ").append(mundo.getBlockState(casa.onde(i))).append(" em vez de ").append(pede);
		}
		return n == 0 ? "" : n + quais.toString();
	}

	/** Pilhas que pagam este tanto de cada material, com folga. */
	public static ItemStack[] pagam(Planta p, double folga, Item... quais) {
		return Arrays.stream(Material.values()).filter(m -> p.custo(m) > 0).flatMap(m -> {
			final ItemStack um = Arrays.stream(quais).map(ItemStack::new).filter(s -> Custos.valor(s) != null && Custos.valor(s).material() == m).findFirst().orElseThrow();
			int faltam = (int) Math.ceil(p.custo(m) * folga / Custos.valor(um).decimos());
			final java.util.List<ItemStack> l = new java.util.ArrayList<>();
			for (; faltam > 0; faltam -= um.getMaxStackSize())
				l.add(um.copyWithCount(Math.min(faltam, um.getMaxStackSize())));
			return l.stream();
		}).toArray(ItemStack[]::new);
	}

	/** Quantos milésimos de segundo a vistoria deste lugar leva. */
	public static double custoDaVistoria(ServerLevel mundo, BlockPos prancheta, Encaixe casa) {
		final long t = System.nanoTime();
		for (int i = 0; i < 20; i++)
			Vistoria.de(mundo, prancheta, casa);
		return (System.nanoTime() - t) / 20e6;
	}
}
