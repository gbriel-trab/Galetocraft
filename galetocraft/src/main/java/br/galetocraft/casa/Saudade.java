package br.galetocraft.casa;

import net.minecraft.server.level.ServerLevel;

/** A saudade do dono: quanto mais tempo ele passou longe do poleiro, maior a festa na volta. */
final class Saudade implements Folia {
	private final PoleiroMemoria casa;

	Saudade(PoleiroMemoria casa) {
		this.casa = casa;
	}

	@Override
	public void tick(ServerLevel mundo, PoleiroVida terreiro, long agora) {}

	@Override
	public void interromper() {}
}
