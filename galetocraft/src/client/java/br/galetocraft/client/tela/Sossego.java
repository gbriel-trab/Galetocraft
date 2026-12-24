package br.galetocraft.client.tela;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.phys.Vec3;

/**
 * A hora das telas que se abrem sozinhas: nenhuma outra aberta e o jogador parado há meio segundo. Assim nenhuma delas tira o
 * mouse de quem está correndo, pulando, caindo ou cavando.
 */
public final class Sossego {
	private static final int TIQUES = 10;
	private static int parado;

	private Sossego() {}

	public static void tique(Minecraft mc) {
		parado = mc.player != null && mc.screen == null && mc.player.isAlive() && !mexendo(mc.options) && !andando(mc.player.getDeltaMovement()) ? parado + 1 : 0;
	}

	/** Uma tela pode se abrir agora. */
	static boolean agora() {
		return parado >= TIQUES && Minecraft.getInstance().screen == null;
	}

	private static boolean mexendo(Options o) {
		return o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown()
				|| o.keyAttack.isDown() || o.keyUse.isDown();
	}

	/** Caindo, subindo ou escorregando. De pé no chão, o peso puxa 0,08 por tique. */
	private static boolean andando(Vec3 v) {
		return Math.abs(v.y) > 0.1 || v.horizontalDistanceSqr() > 0.0025;
	}
}
