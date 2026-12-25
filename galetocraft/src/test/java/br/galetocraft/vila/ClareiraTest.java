package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

/** O que o Minecraft não pode plantar nem cavar no terreno de uma vila. */
class ClareiraTest {
	/** Uma casa de 13 por 19, com o chão em 70. */
	private static final List<BoundingBox> CASA = List.of(new BoundingBox(0, 67, 0, 12, 86, 18));

	private static boolean bate(Feature<?> oQue, int x, int y, int z) {
		return Clareira.bate(CASA, Clareira.area(oQue, new BlockPos(x, y, z), Clareira.folga(oQue)));
	}

	@Test
	void aPocaDeLavaNaoEncostaNaVila() {
		assertTrue(bate(Feature.LAKE, 5, 71, 5));
		assertTrue(bate(Feature.LAKE, -18, 71, 5), "o lago cresce para o lado da casa");
		assertFalse(bate(Feature.LAKE, -19, 71, 5));
		assertTrue(bate(Feature.LAKE, 15, 71, 5));
		assertFalse(bate(Feature.LAKE, 16, 71, 5));
		assertFalse(bate(Feature.LAKE, 5, 40, 5), "lá no fundo ele não incomoda ninguém");
	}

	@Test
	void aArvoreFicaForaDaCerca() {
		assertTrue(bate(Feature.TREE, 6, 70, 9));
		assertTrue(bate(Feature.TREE, 16, 70, 9), "a copa passaria por cima da cerca");
		assertFalse(bate(Feature.TREE, 17, 70, 9));
		assertTrue(bate(Feature.BAMBOO, 13, 70, 9));
		assertFalse(bate(Feature.BAMBOO, 14, 70, 9));
		assertTrue(bate(Feature.BLOCK_COLUMN, 13, 70, 9), "cacto encostado na casa");
		assertFalse(bate(Feature.BLOCK_COLUMN, 14, 70, 9));
	}

	/** O veio troca pedra e andesito pelo que ele traz, e nasce depois da vila: sem isto há carvão no calçamento da praça e na parede das casas. */
	@Test
	void oMinerioNaoEntraNaPedraDasCasas() {
		assertTrue(bate(Feature.ORE, 6, 70, 9));
		assertTrue(bate(Feature.ORE, 24, 70, 9), "o veio de granito vai longe");
		assertFalse(bate(Feature.ORE, 25, 70, 9));
		assertTrue(bate(Feature.ORE, 6, 60, 9), "nem logo embaixo do chão");
		assertFalse(bate(Feature.ORE, 6, 50, 9), "lá no fundo há minério como em qualquer lugar");
	}

	/** No pé de uma montanha oca o bioma ainda é o da caverna: sem isto o Minecraft enche a rua e o quintal de estalagmites. */
	@Test
	void aEstalagmiteNaoFechaAPorta() {
		assertTrue(bate(Feature.POINTED_DRIPSTONE, 6, 70, 9));
		assertTrue(bate(Feature.POINTED_DRIPSTONE, 15, 70, 9), "a pedra dela se espalha em volta");
		assertFalse(bate(Feature.POINTED_DRIPSTONE, 16, 70, 9));
		assertTrue(bate(Feature.DRIPSTONE_CLUSTER, 20, 98, 9), "o cacho procura o chão doze blocos abaixo");
		assertFalse(bate(Feature.DRIPSTONE_CLUSTER, 20, 99, 9));
		assertTrue(bate(Feature.LARGE_DRIPSTONE, 24, 110, 9), "a coluna grande vem do teto da gruta, e a casa nasceria em volta dela");
		assertFalse(bate(Feature.LARGE_DRIPSTONE, 25, 110, 9));
		assertTrue(bate(Feature.VEGETATION_PATCH, 20, 70, 9), "o musgo cobriria o calçamento");
		assertFalse(bate(Feature.VEGETATION_PATCH, 21, 70, 9));
		for (Feature<?> f : List.of(Feature.POINTED_DRIPSTONE, Feature.DRIPSTONE_CLUSTER, Feature.LARGE_DRIPSTONE, Feature.VEGETATION_PATCH, Feature.WATERLOGGED_VEGETATION_PATCH)) {
			assertTrue(bate(f, 6, 72, 9), "nem dentro da casa");
			assertFalse(bate(f, 6, 65, 9), "a gruta embaixo dela fica como é");
		}
	}

	@Test
	void florCapimENeveContinuam() {
		for (Feature<?> f : List.of(Feature.RANDOM_PATCH, Feature.FLOWER, Feature.FREEZE_TOP_LAYER, Feature.SIMPLE_BLOCK))
			assertEquals(-1, Clareira.folga(f));
	}
}
