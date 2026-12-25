package br.galetocraft.trabalho.companheiro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

/** Onde o construtor põe blocos: a parede copiada para fora, o piso coberto e a fileira que continua. */
class CamadaTest {
	private static MundoDeMentira terreno() {
		return new MundoDeMentira(Blocks.GRASS_BLOCK);
	}

	private static List<BlockPos> lugares(MundoDeMentira m, BlockPos alvo, Direction face, Direction olhar, Item item, int limite) {
		return Camada.lugares(m, alvo, face, olhar, new ItemStack(item), limite);
	}

	@Test
	void copiaAParedeUmaCamadaParaFora() {
		// parede de tijolo de 5 por 3, com uma janela no meio
		final MundoDeMentira m = terreno().encher(0, 1, 0, 4, 3, 0, Blocks.BRICKS).por(2, 2, 0, Blocks.GLASS);
		final List<BlockPos> l = lugares(m, new BlockPos(1, 2, 0), Direction.NORTH, Direction.SOUTH, Items.BRICKS, 64);
		assertEquals(14, l.size());
		assertTrue(l.stream().allMatch(p -> p.getZ() == -1 && p.getY() >= 1));
		assertTrue(!l.contains(new BlockPos(2, 2, -1)), "na frente da janela não vai tijolo");
		assertEquals(new BlockPos(1, 2, -1), l.getFirst());
	}

	@Test
	void respeitaOLimiteEComecaPertoDeOndeSeClicou() {
		final MundoDeMentira m = terreno().encher(-20, 1, 0, 20, 12, 0, Blocks.BRICKS);
		final BlockPos alvo = new BlockPos(0, 5, 0);
		for (int nivel = 1; nivel <= 4; nivel++)
			assertEquals(Medidas.de("obra", nivel), lugares(m, alvo, Direction.NORTH, Direction.SOUTH, Items.BRICKS, Medidas.de("obra", nivel)).size());
		assertTrue(lugares(m, alvo, Direction.NORTH, Direction.SOUTH, Items.BRICKS, 16).stream().allMatch(p -> p.distManhattan(alvo.north()) <= 3));
	}

	@Test
	void cobreOPisoEmCimaDeQualquerChao() {
		final MundoDeMentira m = terreno().encher(-1, 0, -1, 1, 0, 1, Blocks.STONE);
		final List<BlockPos> l = lugares(m, new BlockPos(0, 0, 0), Direction.UP, Direction.NORTH, Items.OAK_PLANKS, 64);
		assertEquals(9, l.size(), "só em cima da pedra, que é o bloco clicado");
		assertTrue(l.stream().allMatch(p -> p.getY() == 1));
		// de lado, em bloco diferente do que está na mão, não é serviço
		assertTrue(lugares(m, new BlockPos(0, 0, 0), Direction.NORTH, Direction.SOUTH, Items.OAK_PLANKS, 64).isEmpty());
	}

	@Test
	void continuaAFileiraParaOndeSeOlha() {
		// uma ponte de um bloco de largura, no alto
		final MundoDeMentira m = terreno().encher(0, 5, 0, 0, 5, 3, Blocks.OAK_PLANKS).por(0, 5, 10, Blocks.STONE);
		final List<BlockPos> l = lugares(m, new BlockPos(0, 5, 3), Direction.UP, Direction.SOUTH, Items.OAK_PLANKS, 16);
		assertEquals(List.of(4, 5, 6, 7, 8, 9), l.stream().map(BlockPos::getZ).toList(), "até encostar do outro lado");
		assertEquals(Set.of(5), Set.copyOf(l.stream().map(BlockPos::getY).toList()));
		assertEquals(3, lugares(m, new BlockPos(0, 5, 3), Direction.UP, Direction.SOUTH, Items.OAK_PLANKS, 3).size());
		// um poste sobe
		final MundoDeMentira poste = terreno().encher(0, 1, 0, 0, 3, 0, Blocks.OAK_LOG);
		assertEquals(List.of(new BlockPos(0, 4, 0), new BlockPos(0, 5, 0)), lugares(poste, new BlockPos(0, 3, 0), Direction.UP, Direction.NORTH, Items.OAK_LOG, 2));
	}

	@Test
	void soBlocoCheioNaMao() {
		final MundoDeMentira m = terreno();
		for (Item i : new Item[] { Items.AIR, Items.STICK, Items.OAK_SLAB, Items.SAND, Items.CHEST, Items.TORCH })
			assertTrue(lugares(m, new BlockPos(0, 0, 0), Direction.UP, Direction.NORTH, i, 64).isEmpty(), i.toString());
	}
}
