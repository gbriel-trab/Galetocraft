package br.galetocraft.casa;

import net.minecraft.server.level.ServerLevel;

/** O arrasta-pé: com um disco tocando perto do poleiro, os moradores dançam em par. */
final class Danca implements Folia {
	private final PoleiroMemoria casa;

	Danca(PoleiroMemoria casa) {
		this.casa = casa;
	}

	@Override
	public void tick(ServerLevel mundo, PoleiroVida terreiro, long agora) {}

	@Override
	public void interromper() {}
}
