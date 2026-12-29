package br.galetocraft.trabalho.companheiro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import br.galetocraft.trabalho.Tombo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** O que é árvore do mato e o que é coisa de gente: na dúvida, o companheiro não mexe. */
class ArvoreTest {
	private static final BlockPos PE = new BlockPos(0, 1, 0);
	private static final BlockState FOLHA = Blocks.OAK_LEAVES.defaultBlockState(), POSTA = FOLHA.setValue(LeavesBlock.PERSISTENT, true);

	/** Um carvalho comum: tronco de 5 e copa em volta dos três de cima. */
	private static MundoDeMentira carvalho(BlockState folha) {
		return copa(new MundoDeMentira(Blocks.GRASS_BLOCK), 0, 0, folha).encher(0, 1, 0, 0, 5, 0, Blocks.OAK_LOG);
	}

	private static MundoDeMentira copa(MundoDeMentira m, int x, int z, BlockState folha) {
		return m.encher(x - 2, 4, z - 2, x + 2, 5, z + 2, folha).encher(x - 1, 6, z - 1, x + 1, 6, z + 1, folha);
	}

	@Test
	void carvalhoDoMatoEArvoreDeCimaParaBaixo() {
		final Arvore a = Arvore.achar(carvalho(FOLHA), PE);
		assertNotNull(a);
		assertEquals(List.of(5, 4, 3, 2, 1), a.toras().stream().map(BlockPos::getY).toList());
		assertEquals(List.of(PE), a.pes());
		assertEquals(25 * 2 - 2 + 9, a.copa().size());
	}

	/** Tronco de 4: a folha começa na altura da cabeça. Ele tira uma de cada vez, de fora para dentro, pelo lado de onde vem. */
	@Test
	void naBaixinhaEleAbreCaminhoAteOTronco() {
		final MundoDeMentira m = new MundoDeMentira(Blocks.GRASS_BLOCK).encher(-2, 2, -2, 2, 3, 2, FOLHA).encher(-1, 4, -1, 1, 5, 1, FOLHA).encher(0, 1, 0, 0, 4, 0, Blocks.OAK_LOG);
		final Vec3 daqui = new Vec3(6.5, 1, 0.5);
		assertEquals(new BlockPos(2, 2, 0), Tombo.ramo(m, PE, daqui));
		m.tirar(new BlockPos(2, 2, 0));
		assertEquals(new BlockPos(1, 2, 0), Tombo.ramo(m, PE, daqui));
		m.tirar(new BlockPos(1, 2, 0));
		assertNotNull(Arvore.achar(m, PE), "sem duas folhas, ela ainda é uma árvore");
		// do outro lado há um muro: vai por onde só há folha
		m.encher(-4, 1, -1, -4, 3, 1, Blocks.COBBLESTONE);
		m.por(1, 2, 0, FOLHA).por(2, 2, 0, FOLHA);
		assertEquals(2, Tombo.ramo(m, PE, new Vec3(-6.5, 1, 0.5)).distManhattan(new BlockPos(0, 2, 0)));
		assertNull(Tombo.ramo(new MundoDeMentira(Blocks.GRASS_BLOCK).encher(0, 1, 0, 0, 4, 0, Blocks.OAK_LOG), PE, daqui), "sem folha no caminho não há o que tirar");
	}

	/** Apontar para a copa vale como apontar para a árvore: a folha sabe a quantos passos está do tronco dela. */
	@Test
	void aFolhaLevaAoTroncoDela() {
		final MundoDeMentira m = new MundoDeMentira(Blocks.GRASS_BLOCK).encher(0, 1, 0, 0, 5, 0, Blocks.OAK_LOG);
		for (int x = 1; x <= 6; x++)
			m.por(x, 5, 0, FOLHA.setValue(LeavesBlock.DISTANCE, x));
		m.por(7, 5, 0, FOLHA.setValue(LeavesBlock.DISTANCE, 7)).por(0, 5, 1, POSTA.setValue(LeavesBlock.DISTANCE, 1));
		final BlockPos tronco = new BlockPos(0, 5, 0);
		assertEquals(tronco, Arvore.tronco(m, new BlockPos(1, 5, 0)));
		assertEquals(tronco, Arvore.tronco(m, new BlockPos(6, 5, 0)));
		assertEquals(PE, Arvore.tronco(m, PE));
		assertNull(Arvore.tronco(m, new BlockPos(7, 5, 0)), "solta: já vai cair sozinha");
		assertNull(Arvore.tronco(m, new BlockPos(0, 5, 1)), "posta por alguém");
		assertNull(Arvore.tronco(m, new BlockPos(3, 0, 0)));
	}

	/** A pessoa tirou um tronco do meio, ou os de baixo, e só depois chamou: continua a ser a árvore toda. */
	@Test
	void comUmPedacoFaltandoAindaEUmaSo() {
		final MundoDeMentira m = carvalho(FOLHA);
		m.tirar(new BlockPos(0, 2, 0));
		assertEquals(List.of(5, 4, 3, 1), Arvore.achar(m, new BlockPos(0, 4, 0)).toras().stream().map(BlockPos::getY).toList());
		assertEquals(4, Arvore.achar(m, PE).toras().size(), "apontando para o toco também");
		assertEquals(List.of(PE), Arvore.achar(m, PE).pes());
		m.tirar(PE);
		final Arvore semPe = Arvore.achar(m, new BlockPos(0, 3, 0));
		assertEquals(3, semPe.toras().size());
		assertEquals(List.of(PE), semPe.pes(), "a muda volta ao chão de antes");
		assertNull(Arvore.achar(new MundoDeMentira(Blocks.GRASS_BLOCK).por(0, 1, 0, Blocks.OAK_LOG), PE), "um tronco sozinho não é árvore");
	}

	@Test
	void soFolhaNaoETronco() {
		assertNull(Arvore.achar(carvalho(FOLHA), new BlockPos(1, 5, 0)));
		assertNull(Arvore.achar(carvalho(FOLHA), new BlockPos(0, 0, 0)));
	}

	@Test
	void copaDeFolhaPostaPorAlguemNaoEArvore() {
		assertNull(Arvore.achar(carvalho(POSTA), PE));
		// uma só posta no meio das outras, encostada no tronco, já é sinal de gente
		assertNull(Arvore.achar(carvalho(FOLHA).por(1, 5, 0, POSTA), PE));
	}

	@Test
	void posteDeToraSemCopaNaoEArvore() {
		assertNull(Arvore.achar(new MundoDeMentira(Blocks.GRASS_BLOCK).encher(0, 1, 0, 0, 5, 0, Blocks.OAK_LOG), PE));
	}

	@Test
	void troncoEncostadoEmCoisaDeGenteFica() {
		for (Block b : new Block[] { Blocks.OAK_PLANKS, Blocks.GLASS, Blocks.OAK_DOOR, Blocks.OAK_SLAB, Blocks.OAK_STAIRS, Blocks.OAK_FENCE, Blocks.COBBLESTONE, Blocks.CHEST, Blocks.WHITE_WOOL,
				Blocks.WALL_TORCH, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_WOOD, Blocks.BRICKS })
			assertNull(Arvore.achar(carvalho(FOLHA).por(1, 2, 0, b), PE), b.toString());
		for (Block b : new Block[] { Blocks.VINE, Blocks.COCOA, Blocks.SNOW, Blocks.SHORT_GRASS, Blocks.POPPY, Blocks.STONE, Blocks.BIRCH_LOG, Blocks.BEE_NEST, Blocks.WATER, Blocks.PUMPKIN })
			assertNotNull(Arvore.achar(carvalho(FOLHA).por(1, 2, 0, b), PE), b.toString());
	}

	@Test
	void casaDeTorasEncostadaNumaArvoreFicaDePe() {
		// cabana só de toras, sem tábua nenhuma, com uma árvore de verdade colada numa quina
		final MundoDeMentira m = carvalho(FOLHA).encher(1, 1, 1, 5, 3, 1, Blocks.OAK_LOG).encher(1, 1, 5, 5, 3, 5, Blocks.OAK_LOG).encher(1, 1, 1, 1, 3, 5, Blocks.OAK_LOG)
				.encher(5, 1, 1, 5, 3, 5, Blocks.OAK_LOG);
		assertNull(Arvore.achar(m, PE));
		assertNull(Arvore.achar(m, new BlockPos(3, 2, 1)));
	}

	@Test
	void galhoEmDiagonalVaiJunto() {
		final Arvore a = Arvore.achar(carvalho(FOLHA).por(1, 4, 1, Blocks.OAK_LOG).por(2, 5, 2, Blocks.OAK_LOG), PE);
		assertNotNull(a);
		assertEquals(7, a.toras().size());
	}

	@Test
	void quemQuebraUmTroncoDeixaORestoParaOCompanheiro() {
		final MundoDeMentira m = carvalho(FOLHA);
		final BlockPos meio = new BlockPos(0, 2, 0);
		final BlockState tora = m.getBlockState(meio);
		m.tirar(meio);
		assertEquals(4, Arvore.resto(m, meio, tora).toras().size());
		// quebrou o pé: a muda volta para onde ele estava
		final MundoDeMentira n = carvalho(FOLHA);
		n.tirar(PE);
		assertEquals(List.of(PE), Arvore.resto(n, PE, tora).pes());
		// e quem quebra a última tora não deixa nada
		final MundoDeMentira u = copa(new MundoDeMentira(Blocks.GRASS_BLOCK), 0, 0, FOLHA);
		assertNull(Arvore.resto(u, PE, tora));
	}

	@Test
	void cogumeloMangueECauleDoNetherTambemValem() {
		final MundoDeMentira cogumelo = new MundoDeMentira(Blocks.MYCELIUM).encher(0, 1, 0, 0, 5, 0, Blocks.MUSHROOM_STEM).encher(-3, 6, -3, 3, 6, 3, Blocks.BROWN_MUSHROOM_BLOCK);
		assertEquals(5, Arvore.achar(cogumelo, PE).toras().size());
		assertTrue(Arvore.achar(cogumelo, PE).copa().size() >= 25);

		final BlockState folha = Blocks.MANGROVE_LEAVES.defaultBlockState();
		final MundoDeMentira mangue = copa(new MundoDeMentira(Blocks.MUD), 0, 0, folha).encher(0, 3, 0, 0, 5, 0, Blocks.MANGROVE_LOG).por(1, 2, 0, Blocks.MANGROVE_ROOTS).por(1, 1, 0, Blocks.MANGROVE_ROOTS)
				.por(-1, 2, 0, Blocks.MANGROVE_ROOTS).por(-1, 1, 0, Blocks.MANGROVE_ROOTS);
		assertEquals(7, Arvore.achar(mangue, new BlockPos(0, 4, 0)).toras().size());

		final MundoDeMentira nether = new MundoDeMentira(Blocks.CRIMSON_NYLIUM).encher(-2, 4, -2, 2, 6, 2, Blocks.NETHER_WART_BLOCK).por(1, 4, 1, Blocks.SHROOMLIGHT).encher(0, 1, 0, 0, 5, 0, Blocks.CRIMSON_STEM);
		assertEquals(5, Arvore.achar(nether, PE).toras().size());
	}
}
