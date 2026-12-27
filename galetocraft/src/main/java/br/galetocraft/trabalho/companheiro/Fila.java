package br.galetocraft.trabalho.companheiro;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Um serviço que é uma fila de lugares, feitos um a um no ritmo do galeto: nunca mais de um por tick, para dar para ver. */
abstract class Fila implements Tarefa {
	private final Deque<BlockPos> falta;
	private final int ticks;
	private double conta;
	private int feitos;
	private Vec3 foco;

	/** @param ticks quanto leva cada um, para um galeto de ritmo 1 */
	Fila(Collection<BlockPos> lugares, int ticks) {
		this.falta = new ArrayDeque<>(lugares);
		this.ticks = ticks;
		this.foco = lugares.isEmpty() ? Vec3.ZERO : Vec3.atCenterOf(falta.peek());
	}

	/** Faz o que há para fazer aqui. False = já não precisa ou não pode: passa ao próximo, sem contar. */
	abstract boolean fazer(ServerPlayer quem, ServerLevel mundo, BlockPos p);

	/** A fila acabou: há mais alguma coisa? (Pode pôr mais lugares nela com {@link #mais}.) */
	boolean depois(ServerPlayer quem, ServerLevel mundo) {
		return false;
	}

	/** Quanto leva este lugar, se não é o mesmo dos outros. */
	int ticks(ServerLevel mundo, BlockPos p) {
		return ticks;
	}

	final void mais(Collection<BlockPos> lugares) {
		falta.addAll(lugares);
	}

	final void olhar(Vec3 onde) {
		foco = onde;
	}

	@Override
	public boolean andar(ServerPlayer quem, double ritmo) {
		final ServerLevel mundo = quem.level();
		conta += ritmo;
		while (!falta.isEmpty()) {
			final BlockPos p = falta.peek();
			foco = Vec3.atCenterOf(p);
			final int leva = ticks(mundo, p);
			if (conta < leva)
				return true;
			falta.poll();
			if (fazer(quem, mundo, p)) {
				feitos++;
				conta = Math.min(conta - leva, leva);
				return true;
			}
		}
		conta = 0;
		return depois(quem, mundo);
	}

	@Override
	public Vec3 foco() {
		return foco;
	}

	@Override
	public int feitos() {
		return feitos;
	}

	@Override
	public int total() {
		return feitos + falta.size();
	}

	@Override
	public DeNovo deNovo(BlockPos alvo) {
		return falta.contains(alvo) ? DeNovo.MESMO : DeNovo.OUTRO;
	}
}
