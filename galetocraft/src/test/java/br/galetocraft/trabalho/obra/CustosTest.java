package br.galetocraft.trabalho.obra;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import br.galetocraft.comercio.DadosComercio;
import br.galetocraft.comercio.DadosComercio.Mercadoria;
import br.galetocraft.vila.ConferirVilasTest;
import br.galetocraft.vila.Oficio;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Os sete materiais: quanto vale cada coisa, quanto custa cada bloco, e que ninguém lucra construindo para quebrar. */
class CustosTest {
	/** O que um bloco dá, quando não é ele mesmo. */
	private static final Map<Block, ItemStack> DA = Map.of(Blocks.CLAY, new ItemStack(Items.CLAY_BALL, 4), Blocks.MELON, new ItemStack(Items.MELON_SLICE, 7), Blocks.CAMPFIRE,
			new ItemStack(Items.CHARCOAL, 2), Blocks.GLOWSTONE, new ItemStack(Items.GLOWSTONE_DUST, 4), Blocks.COPPER_BLOCK, new ItemStack(Items.COPPER_INGOT, 9), Blocks.WAXED_COPPER_BLOCK,
			new ItemStack(Items.COPPER_INGOT, 9), Blocks.HAY_BLOCK, new ItemStack(Items.WHEAT, 9));

	@BeforeAll
	static void ligar() {
		ConferirVilasTest.ligarEtiquetas();
	}

	private static int[] custo(int madeira, int pedra, int barro, int vidro, int pano, int metal, int luz) {
		return new int[] { madeira, pedra, barro, vidro, pano, metal, luz };
	}

	private static void vale(Material m, int decimos, Item i) {
		assertEquals(new Custos.Valor(m, decimos), Custos.valor(new ItemStack(i)), i.toString());
	}

	@Test
	void quantoValeCadaCoisa() {
		vale(Material.MADEIRA, 10, Items.OAK_PLANKS);
		vale(Material.MADEIRA, 40, Items.CHERRY_LOG);
		vale(Material.MADEIRA, 5, Items.STICK);
		vale(Material.PEDRA, 10, Items.COBBLESTONE);
		vale(Material.BARRO, 10, Items.CLAY_BALL);
		vale(Material.VIDRO, 10, Items.SAND);
		vale(Material.PANO, 10, Items.RED_WOOL);
		vale(Material.PANO, 1, Items.WHEAT);
		vale(Material.METAL, 1, Items.IRON_NUGGET);
		vale(Material.LUZ, 10, Items.TORCH);
		for (Item nada : List.of(Items.DIAMOND, Items.DIRT, Items.BREAD, Items.IRON_PICKAXE, Items.CHEST))
			assertNull(Custos.valor(new ItemStack(nada)), nada.toString());
		assertNull(Custos.valor(ItemStack.EMPTY));
	}

	@Test
	void coisaComNomeEhDeAlguem() {
		final ItemStack l = new ItemStack(Items.RED_WOOL);
		l.set(DataComponents.CUSTOM_NAME, Component.literal("lembrança"));
		assertNull(Custos.valor(l));
	}

	@Test
	void quantoCustaCadaBloco() {
		assertArrayEquals(custo(10, 0, 0, 0, 0, 0, 0), Custos.de(Blocks.OAK_STAIRS.defaultBlockState()));
		assertArrayEquals(custo(0, 20, 0, 0, 0, 0, 0), Custos.de(Blocks.SMOOTH_QUARTZ.defaultBlockState()));
		assertArrayEquals(custo(60, 0, 0, 0, 30, 0, 0), Custos.de(Blocks.BOOKSHELF.defaultBlockState()));
		assertArrayEquals(custo(0, 0, 0, 0, 0, 10, 10), Custos.de(Blocks.LANTERN.defaultBlockState()));
		assertArrayEquals(custo(0, 0, 0, 5, 0, 0, 0), Custos.de(Blocks.GLASS_PANE.defaultBlockState()));
		assertArrayEquals(custo(0, 0, 0, 0, 0, 0, 0), Custos.de(Blocks.WATER.defaultBlockState()));
		final BlockState laje = Blocks.BRICK_SLAB.defaultBlockState();
		assertArrayEquals(custo(0, 0, 10, 0, 0, 0, 0), Custos.de(laje));
		assertArrayEquals(custo(0, 0, 20, 0, 0, 0, 0), Custos.de(laje.setValue(SlabBlock.TYPE, SlabType.DOUBLE)));
	}

	/** Um bloco que ninguém escreveu ainda custa um do que ele parece ser. */
	@Test
	void oQueNaoEstaEscritoSeAdivinha() {
		assertNull(Custos.escrito(Blocks.PURPUR_BLOCK.defaultBlockState()));
		assertArrayEquals(custo(0, 10, 0, 0, 0, 0, 0), Custos.de(Blocks.PURPUR_BLOCK.defaultBlockState()));
	}

	/** Quem quebra o que a obra pôs não sai com mais material do que ela gastou. */
	@Test
	void quebrarNaoDevolveMais() {
		final Set<String> lucro = new TreeSet<>();
		for (Block b : daPlantas()) {
			final ItemStack da = DA.getOrDefault(b, new ItemStack(b.asItem()));
			final Custos.Valor v = Custos.valor(da);
			if (v != null && v.decimos() * da.getCount() > Custos.de(b.defaultBlockState())[v.material().ordinal()])
				lucro.add(b.getDescriptionId());
		}
		assertEquals(Set.of(), lucro);
	}

	/** E o que a feira compra (flor, cana, cogumelo) não sai de graça de uma obra: custa ao menos o que o trigo gasto valeria lá. */
	@Test
	void nadaSaiDaObraParaAFeira() {
		final double[] graos = new double[Material.values().length];
		graos[Material.PANO.ordinal()] = preco(new ItemStack(Items.WHEAT)) * 10;
		graos[Material.VIDRO.ordinal()] = preco(new ItemStack(Items.SAND));
		graos[Material.BARRO.ordinal()] = preco(new ItemStack(Items.CLAY_BALL));
		graos[Material.METAL.ordinal()] = preco(new ItemStack(Items.COPPER_INGOT));
		graos[Material.LUZ.ordinal()] = preco(new ItemStack(Items.COAL));
		assertTrue(graos[Material.PANO.ordinal()] > 0);
		final Set<String> lucro = new TreeSet<>();
		for (Block b : daPlantas()) {
			final ItemStack da = DA.getOrDefault(b, new ItemStack(b.asItem()));
			final int[] custo = Custos.de(b.defaultBlockState());
			double gastou = 0;
			for (int m = 0; m < custo.length; m++)
				gastou += graos[m] * custo[m] / Custos.UM;
			if (preco(da) * da.getCount() > gastou + 1e-9)
				lucro.add(b.getDescriptionId() + " rende " + preco(da) * da.getCount() + " e custa " + gastou);
		}
		assertEquals(Set.of(), lucro);
	}

	/** O melhor preço que alguém paga por um destes, em Grãos. */
	private static double preco(ItemStack oque) {
		double melhor = 0;
		if (!oque.isEmpty())
			for (Oficio o : Oficio.values())
				for (Mercadoria m : DadosComercio.get().banca(o) == null ? List.<Mercadoria>of() : DadosComercio.get().banca(o).compra())
					if (m.oque().serve(oque))
						melhor = Math.max(melhor, (double) m.preco() / m.oque().quantos());
		return melhor;
	}

	private static Set<Block> daPlantas() {
		final Set<Block> s = new java.util.HashSet<>();
		for (Plantas.Folha f : Plantas.todas())
			for (String v : f.variantes()) {
				final Planta p = Plantas.ler(f.id(), v);
				for (int i = 0; i < p.lugares(); i++)
					if (p.estado(i) != null && !p.estado(i).isAir())
						s.add(p.estado(i).getBlock());
			}
		return s;
	}
}
