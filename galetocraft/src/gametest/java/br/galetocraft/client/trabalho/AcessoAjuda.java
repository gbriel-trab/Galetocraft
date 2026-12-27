package br.galetocraft.client.trabalho;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;

/** O que as cenas de teste olham da ajuda na tela e não é da conta de mais ninguém. */
public final class AcessoAjuda {
	private AcessoAjuda() {}

	/** Onde o contorno diz que o construtor vai pôr blocos. */
	public static List<BlockPos> contorno() {
		return ContornoDaObra.lugares();
	}

	/** Onde há luz de companheiro no escuro. */
	public static Set<BlockPos> luzes() {
		return Set.copyOf(LuzDoGaleto.acesas());
	}
}
