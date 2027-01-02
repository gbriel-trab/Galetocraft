package br.galetocraft.trabalho;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/** Guardar no baú como quem arruma: primeiro junta com o igual, depois ocupa lugar vazio, e nada some nem aparece. */
class BausTest {
	private static int quantos(SimpleContainer c) {
		int n = 0;
		for (int i = 0; i < c.getContainerSize(); i++)
			n += c.getItem(i).getCount();
		return n;
	}

	@Test
	void juntaComOIgualAntesDeOcuparLugarVazio() {
		final SimpleContainer c = new SimpleContainer(3);
		c.setItem(1, new ItemStack(Items.OAK_LOG, 60));
		final ItemStack s = new ItemStack(Items.OAK_LOG, 10);
		Baus.guardar(c, s);
		assertTrue(s.isEmpty());
		assertEquals(64, c.getItem(1).getCount());
		assertEquals(6, c.getItem(0).getCount());
	}

	/** Cada família da moldura tem a sua lista, e nenhuma lista ficou sem dono. */
	@Test
	void asFamiliasDaMolduraSaoAsDasListas() throws java.io.IOException {
		try (var l = java.nio.file.Files.list(java.nio.file.Path.of("src/main/resources/data/galetocraft/tags/item/familia"))) {
			assertEquals(new java.util.TreeSet<>(Baus.FAMILIAS), l.map(p -> p.getFileName().toString().replace(".json", "")).collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new)));
		}
		assertTrue(Baus.FAMILIAS.indexOf("peixe") < Baus.FAMILIAS.indexOf("comida") && Baus.FAMILIAS.indexOf("roca") < Baus.FAMILIAS.indexOf("comida"), "a mais miúda vem antes");
	}

	@Test
	void oQueNaoCabeFicaNaMao() {
		final SimpleContainer c = new SimpleContainer(2);
		c.setItem(0, new ItemStack(Items.COBBLESTONE, 63));
		c.setItem(1, new ItemStack(Items.DIRT, 1));
		final ItemStack s = new ItemStack(Items.COBBLESTONE, 40);
		Baus.guardar(c, s);
		assertEquals(39, s.getCount());
		assertEquals(65, quantos(c));
		assertEquals(1, c.getItem(1).getCount());
	}

	@Test
	void ferramentaNaoEmpilha() {
		final SimpleContainer c = new SimpleContainer(3);
		c.setItem(0, new ItemStack(Items.IRON_PICKAXE));
		final ItemStack s = new ItemStack(Items.IRON_PICKAXE);
		Baus.guardar(c, s);
		assertTrue(s.isEmpty());
		assertEquals(1, c.getItem(0).getCount());
		assertFalse(c.getItem(1).isEmpty());
	}

	@Test
	void oBicoValePelaPicaretaDoNivel() {
		assertEquals(Items.STONE_PICKAXE, Maos.picareta(1).getItem());
		assertEquals(Items.IRON_PICKAXE, Maos.picareta(2).getItem());
		assertEquals(Items.DIAMOND_PICKAXE, Maos.picareta(3).getItem());
		assertEquals(Items.NETHERITE_PICKAXE, Maos.picareta(9).getItem());
	}
}
