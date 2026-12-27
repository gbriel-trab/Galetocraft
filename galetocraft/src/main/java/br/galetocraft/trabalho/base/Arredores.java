package br.galetocraft.trabalho.base;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;

/**
 * O que interessa a um posto em volta dele: a roça, a terra arada, os caldeirões. Ele olha um pedacinho de cada vez e recomeça quando
 * termina a volta, para nunca pesar no jogo.
 */
final class Arredores {
	/** Quantos blocos olha de cada vez. A volta inteira de uma roça de 13 x 13 leva uns nove segundos. */
	private static final int PEDACO = 48;
	/** Quantos blocos acima e abaixo do posto: uma roça em degraus. */
	private static final int ALTURA = 2;

	private final int raio;
	private final Predicate<BlockPos> quais;
	private List<BlockPos> achados = List.of();
	private final List<BlockPos> juntando = new ArrayList<>();
	private int i;
	private boolean olhou;

	Arredores(int raio, Predicate<BlockPos> quais) {
		this.raio = raio;
		this.quais = quais;
	}

	/** O que a última volta inteira achou, camada por camada, de baixo para cima. */
	List<BlockPos> achados() {
		return achados;
	}

	/** Olha o próximo pedaço em volta do posto. Na primeira vez, olha tudo. */
	void olhar(BlockPos centro) {
		olhar(centro, olhou ? PEDACO : Integer.MAX_VALUE);
	}

	/** Olha tudo de uma vez. */
	void olharTudo(BlockPos centro) {
		i = 0;
		juntando.clear();
		olhar(centro, Integer.MAX_VALUE);
	}

	private void olhar(BlockPos centro, int quantos) {
		final int lado = 2 * raio + 1, tudo = lado * lado * (2 * ALTURA + 1);
		for (int n = 0; n < quantos && i < tudo; n++, i++) {
			final BlockPos p = centro.offset(i % lado - raio, i / (lado * lado) - ALTURA, i / lado % lado - raio);
			if (quais.test(p))
				juntando.add(p);
		}
		if (i < tudo)
			return;
		achados = List.copyOf(juntando);
		juntando.clear();
		i = 0;
		olhou = true;
	}
}
