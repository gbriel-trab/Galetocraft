package br.galetocraft.mundo;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;

/**
 * Procura o lugar mais perto de cada um (Mestre, Dono do Pedaço), andando em anéis do perto para o longe. Uma volta só serve para todos, e
 * ela para e continua quando quiser: cada {@link #andar} olha um ponto. Não carrega o mundo, só pergunta que bioma nasceria ali.
 *
 * @param <B> o bioma
 */
public final class BuscaDeLugares<B> {
	/** Que bioma há neste ponto da superfície. */
	public interface Mapa<B> {
		B em(int x, int z);
	}

	/** Dos oito pontos em volta de um lugar com folga, quantos podem ser de outro bioma. */
	private static final int NA_BEIRA = 1;

	private final int x, z, raio, separados, folga;
	private final Map<String, Set<B>> faltam;
	private final Mapa<B> mapa;
	private final Map<String, BlockPos> achados = new LinkedHashMap<>();
	/** O anel de agora: distância, quantos pontos ele tem e o próximo a olhar. */
	private int anel, pontos = 1, ponto;

	/** @param lugares os biomas de cada um; quem vem com a lista vazia não existe neste mundo e nem é procurado */
	BuscaDeLugares(int x, int z, int raio, Map<String, Set<B>> lugares, Mapa<B> mapa) {
		this(x, z, 0, raio, 0, 0, lugares, mapa);
	}

	/**
	 * @param desde     a que distância dali fica o primeiro anel
	 * @param separados o menor espaço entre os lugares de dois deles
	 * @param folga     até onde o bioma tem de continuar em volta do lugar: quem mora ali precisa de chão, e não de uma nesga à beira do mar
	 */
	BuscaDeLugares(int x, int z, int desde, int raio, int separados, int folga, Map<String, Set<B>> lugares, Mapa<B> mapa) {
		this.x = x;
		this.z = z;
		this.raio = raio;
		this.separados = separados;
		this.folga = folga;
		this.mapa = mapa;
		if (desde > 0) {
			anel = desde;
			pontos = pontos(desde);
		}
		faltam = new HashMap<>(lugares);
		faltam.values().removeIf(Set::isEmpty);
	}

	/** A distância até o anel seguinte. Longe, meia dúzia de passos a mais não muda o rumo: os anéis se afastam. */
	static int passo(int anel) {
		return anel < 512 ? 16 : anel < 2048 ? 32 : 64;
	}

	private static int pontos(int anel) {
		return (int) Math.ceil(Math.PI * 2 * anel / passo(anel));
	}

	public boolean acabou() {
		return faltam.isEmpty() || anel > raio;
	}

	/** Os lugares achados até aqui, do mais perto para o mais longe. */
	public Map<String, BlockPos> achados() {
		return Collections.unmodifiableMap(achados);
	}

	/** Olha mais um ponto. Devolve se achou o lugar de alguém. */
	public boolean andar() {
		if (acabou())
			return false;
		final double volta = Math.PI * 2 * ponto / pontos;
		final int px = x + (int) Math.round(Math.sin(volta) * anel), pz = z - (int) Math.round(Math.cos(volta) * anel);
		if (++ponto >= pontos) {
			anel += passo(anel);
			pontos = pontos(anel);
			ponto = 0;
		}
		final B bioma = mapa.em(px, pz);
		return faltam.entrySet().removeIf(e -> {
			final boolean achou = e.getValue().contains(bioma) && achados.values().stream().noneMatch(p -> Math.hypot(p.getX() - px, p.getZ() - pz) < separados)
					&& cabe(e.getValue(), px, pz);
			if (achou)
				achados.put(e.getKey(), new BlockPos(px, 0, pz));
			return achou;
		});
	}

	/** Em volta deste ponto continua sendo um dos biomas dele? */
	private boolean cabe(Set<B> quais, int px, int pz) {
		int fora = 0;
		for (int i = 0; folga > 0 && i < 8 && fora <= NA_BEIRA; i++)
			if (!quais.contains(mapa.em(px + (int) Math.round(Math.cos(i * Math.PI / 4) * folga), pz + (int) Math.round(Math.sin(i * Math.PI / 4) * folga))))
				fora++;
		return fora <= NA_BEIRA;
	}
}
