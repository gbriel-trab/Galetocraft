package br.galetocraft.trabalho.companheiro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

/** O veio que ele segue e o corredor que ele cava: até onde vão e o que os faz parar. */
class MinaTest {
	private static final BlockPos AQUI = new BlockPos(0, 10, 0);

	/** Pedra por todos os lados, com um quarto de 1 de largura na frente da parede (o ar onde a pessoa está). */
	private static MundoDeMentira montanha() {
		return new MundoDeMentira(Blocks.STONE).encher(-6, 1, -6, 6, 24, 30, Blocks.STONE).encher(-1, 10, -3, 1, 12, -1, Blocks.AIR);
	}

	private static List<BlockPos> veio(MundoDeMentira m, int limite) {
		return Veio.achar(m, AQUI, m.getBlockState(AQUI), limite);
	}

	@Test
	void segueOVeioTambemEmDiagonalENaArdosia() {
		final MundoDeMentira m = montanha().por(0, 10, 0, Blocks.IRON_ORE).por(1, 11, 1, Blocks.IRON_ORE).por(1, 9, 1, Blocks.DEEPSLATE_IRON_ORE).por(2, 9, 2, Blocks.COAL_ORE).por(4, 10, 0, Blocks.IRON_ORE);
		assertEquals(List.of(AQUI, new BlockPos(1, 9, 1), new BlockPos(1, 11, 1)), veio(m, 64).stream().sorted().toList().stream().sorted((a, b) -> a.equals(AQUI) ? -1 : b.equals(AQUI) ? 1 : a.compareTo(b)).toList());
	}

	@Test
	void paraNoLimiteDoNivel() {
		final MundoDeMentira m = montanha().encher(0, 10, 0, 3, 13, 3, Blocks.COAL_ORE);
		assertEquals(8, veio(m, Medidas.de("veio", 1)).size());
		assertEquals(64, veio(m, Medidas.de("veio", 4)).size());
		assertEquals(AQUI, veio(m, 8).getFirst());
	}

	@Test
	void minerioEncostadoEmLavaFica() {
		final MundoDeMentira m = montanha().encher(0, 10, 0, 3, 10, 0, Blocks.DIAMOND_ORE).por(2, 11, 0, Blocks.LAVA);
		assertEquals(List.of(AQUI, AQUI.east(), AQUI.east(3)), veio(m, 64));
		assertEquals(List.of(AQUI.east()), veio(m.por(0, 11, 0, Blocks.LAVA).por(3, 11, 0, Blocks.LAVA), 64), "nem o que a pessoa aponta");
	}

	@Test
	void pedraNaoEVeio() {
		assertTrue(veio(montanha(), 64).isEmpty());
	}

	private static Corredor corredor(MundoDeMentira m, BlockPos pedra) {
		return Corredor.daqui(m, pedra, Direction.NORTH, 10);
	}

	/** Quantos passos ele dá, cavando mesmo. */
	private static int cavar(MundoDeMentira m, Corredor c) {
		int n = 0;
		for (List<BlockPos> tirar; n < 100 && (tirar = c.passo(m, n)) != null; n++)
			tirar.forEach(m::tirar);
		return n;
	}

	@Test
	void corredorSaiNoChaoDaPessoaParaOndeElaOlha() {
		final MundoDeMentira m = montanha();
		assertEquals(new Corredor(AQUI, Direction.SOUTH), corredor(m, AQUI));
		assertEquals(new Corredor(AQUI, Direction.SOUTH), corredor(m, AQUI.above()));
		assertEquals(new Corredor(AQUI.above(2), Direction.SOUTH), corredor(m, AQUI.above(2)));
		assertEquals(List.of(AQUI.above(), AQUI), corredor(m, AQUI).passo(m, 0));
	}

	@Test
	void corredorParaNaLavaNaAguaENaCaverna() {
		assertEquals(31, cavar(montanha(), corredor(montanha(), AQUI)), "até sair do outro lado da montanha");
		for (Block b : new Block[] { Blocks.LAVA, Blocks.WATER }) {
			assertEquals(9, cavarCom(b, 0, 10, 10), "de frente para " + b);
			assertEquals(10, cavarCom(b, 0, 12, 10), "em cima, " + b);
			assertEquals(10, cavarCom(b, 1, 10, 10), "do lado, " + b);
			assertEquals(10, cavarCom(b, 0, 9, 10), "embaixo, " + b);
		}
		final MundoDeMentira caverna = montanha().encher(-3, 10, 8, 3, 13, 14, Blocks.AIR);
		assertEquals(8, cavar(caverna, corredor(caverna, AQUI)));
		final MundoDeMentira buraco = montanha().encher(-1, 4, 8, 1, 9, 9, Blocks.AIR);
		assertEquals(8, cavar(buraco, corredor(buraco, AQUI)), "não cava em cima de um buraco");
	}

	private static int cavarCom(Block b, int x, int y, int z) {
		final MundoDeMentira m = montanha().por(x, y, z, b);
		return cavar(m, corredor(m, AQUI));
	}

	@Test
	void corredorParaNoQueEDeGente() {
		for (Block b : new Block[] { Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.OAK_PLANKS, Blocks.CHEST, Blocks.BEDROCK, Blocks.POLISHED_ANDESITE })
			assertEquals(5, cavarCom(b, 0, 11, 5), b.toString());
		assertEquals(31, cavarCom(Blocks.GRAVEL, 0, 11, 5));
		assertEquals(31, cavarCom(Blocks.DEEPSLATE, 0, 11, 5));
	}

	@Test
	void naoComecaNoChaoNemEmParedeDeGente() {
		final MundoDeMentira m = montanha();
		assertNull(Corredor.daqui(m, AQUI, Direction.UP, 10));
		assertNull(corredor(m.por(0, 10, 0, Blocks.COBBLESTONE), AQUI));
		assertNotNull(corredor(montanha(), AQUI));
	}

	@Test
	void tiraOsMineriosDasParedes() {
		final MundoDeMentira m = montanha().por(1, 11, 3, Blocks.COAL_ORE).por(0, 12, 3, Blocks.IRON_ORE).por(-1, 10, 3, Blocks.GOLD_ORE).por(-2, 10, 3, Blocks.LAVA).por(0, 10, 4, Blocks.COAL_ORE);
		final Corredor c = corredor(m, AQUI);
		assertEquals(List.of(new BlockPos(0, 12, 3), new BlockPos(1, 11, 3)), c.nasParedes(m, 3).stream().sorted((a, b) -> b.getY() - a.getY()).toList(), "o da lava fica, o da frente é do próximo passo");
		assertTrue(c.nasParedes(m, 0).isEmpty());
		assertFalse(Veio.encostaEmLava(m, new BlockPos(1, 11, 3)));
	}
}
