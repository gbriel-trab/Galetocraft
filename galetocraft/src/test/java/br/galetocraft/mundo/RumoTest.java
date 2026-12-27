package br.galetocraft.mundo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Para que lado fica: o norte do Minecraft é o z que diminui, e o leste é o x que aumenta. */
class RumoTest {
	@Test
	void osOitoRumos() {
		final int[][] pontos = { { 0, -10 }, { 10, -10 }, { 10, 0 }, { 10, 10 }, { 0, 10 }, { -10, 10 }, { -10, 0 }, { -10, -10 } };
		for (int i = 0; i < pontos.length; i++)
			assertEquals(i, Rumo.de(pontos[i][0], pontos[i][1]));
		assertEquals(0, Rumo.de(3, -10), "quase ao norte ainda é norte");
		assertEquals(1, Rumo.de(6, -10));
	}

	/** Conta redonda, de dez em dez, sem a altura do morro e nunca "a 0 blocos". */
	@Test
	void aDistancia() {
		final Vec3 daqui = new Vec3(0.5, 64, 0.5);
		assertEquals(300, Rumo.longe(daqui, new BlockPos(300, 190, 0)));
		assertEquals(500, Rumo.longe(daqui, new BlockPos(-300, 0, 400)));
		assertEquals(10, Rumo.longe(daqui, new BlockPos(1, 64, 0)));
		assertEquals(10, Rumo.longe(daqui, new BlockPos(0, 190, 0)), "bem embaixo dele");
	}
}
