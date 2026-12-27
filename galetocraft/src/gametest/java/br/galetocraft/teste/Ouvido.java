package br.galetocraft.teste;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.world.phys.Vec3;

/** Tudo o que o servidor mandou o jogador do teste ouvir: a máquina de teste não tem placa de som. */
public final class Ouvido {
	/** Um som que chegou: o nome, de onde vem, o tick do jogo e como ele toca. */
	public record Som(String nome, Vec3 onde, long quando, float volume, float tom) {}

	public static final List<Som> SONS = new CopyOnWriteArrayList<>();

	private Ouvido() {}
}
