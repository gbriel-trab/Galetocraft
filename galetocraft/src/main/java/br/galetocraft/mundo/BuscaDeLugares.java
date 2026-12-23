package br.galetocraft.mundo;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;

/**
 * Procura o lugar mais perto de cada Mestre, andando em anéis do perto para o longe. Uma volta só serve para todos, e ela para e
 * continua quando quiser: cada {@link #andar} olha um ponto. Não carrega o mundo, só pergunta que bioma nasceria ali.
 *
 * @param <B> o bioma
 */
final class BuscaDeLugares<B> {
	/** Que bioma há neste ponto da superfície. */
	interface Mapa<B> {
		B em(int x, int z);
	}

	private final int x, z, raio;
	private final Map<String, Set<B>> faltam;
	private final Mapa<B> mapa;
	private final Map<String, BlockPos> achados = new LinkedHashMap<>();
	/** O anel de agora: distância, quantos pontos ele tem e o próximo a olhar. */
	private int anel, pontos = 1, ponto;

	/** @param lugares os biomas de cada um; quem vem com a lista vazia não existe neste mundo e nem é procurado */
	BuscaDeLugares(int x, int z, int raio, Map<String, Set<B>> lugares, Mapa<B> mapa) {
		this.x = x;
		this.z = z;
		this.raio = raio;
		this.mapa = mapa;
		faltam = new HashMap<>(lugares);
		faltam.values().removeIf(Set::isEmpty);
	}

	/** A distância até o anel seguinte. Longe, meia dúzia de passos a mais não muda o rumo: os anéis se afastam. */
	static int passo(int anel) {
		return anel < 512 ? 16 : anel < 2048 ? 32 : 64;
	}

	boolean acabou() {
		return faltam.isEmpty() || anel > raio;
	}

	/** Os lugares achados até aqui, do mais perto para o mais longe. */
	Map<String, BlockPos> achados() {
		return Collections.unmodifiableMap(achados);
	}

	/** Olha mais um ponto. Devolve se achou o lugar de alguém. */
	boolean andar() {
		if (acabou())
			return false;
		final double volta = Math.PI * 2 * ponto / pontos;
		final int px = x + (int) Math.round(Math.sin(volta) * anel), pz = z - (int) Math.round(Math.cos(volta) * anel);
		if (++ponto >= pontos) {
			final int passo = passo(anel);
			anel += passo;
			pontos = (int) Math.ceil(Math.PI * 2 * anel / passo);
			ponto = 0;
		}
		final B bioma = mapa.em(px, pz);
		return faltam.entrySet().removeIf(e -> {
			final boolean achou = e.getValue().contains(bioma);
			if (achou)
				achados.put(e.getKey(), new BlockPos(px, 0, pz));
			return achou;
		});
	}
}
