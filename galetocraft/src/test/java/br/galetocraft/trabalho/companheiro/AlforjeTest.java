package br.galetocraft.trabalho.companheiro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.trabalho.Baus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/** Um alforje só para a pessoa: o galeto que está fora diz quantos espaços aparecem, e nada do que está nele se perde. */
class AlforjeTest {
	private static int quantos(SimpleContainer c) {
		return c.getItems().stream().mapToInt(ItemStack::getCount).sum();
	}

	private static Guardado galeto(String especie) {
		return new Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(1), 5));
	}

	@Test
	void oNivelDizOTamanho() {
		assertEquals(0, Alforje.espacos(galeto("cocorak")) % Alforje.COLUNAS);
		int antes = 0;
		for (String especie : List.of("pirococo", "cocorion", "cocorak", "frankoco", "quetzalcoco")) {
			final int agora = Alforje.espacos(galeto(especie));
			assertEquals(0, agora % Alforje.COLUNAS, especie + ": fileiras inteiras");
			assertTrue(agora > antes || especie.equals("pirococo") && agora == 0, especie + ": " + antes + " e depois " + agora);
			antes = agora;
		}
		assertEquals(Alforje.ESPACOS, antes, "o da Lenda mostra tudo");
	}

	@Test
	void trocarOGaletoNaoPerdeNada() {
		final SimpleContainer todo = new SimpleContainer(Alforje.ESPACOS);
		for (int i = 0; i < Alforje.ESPACOS; i++)
			todo.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
		final var pequeno = new Alforje.Alcance(todo, 9);
		assertEquals(64, pequeno.getItem(8).getCount());
		assertTrue(pequeno.getItem(9).isEmpty(), "o que ele não alcança não aparece");
		final ItemStack mais = new ItemStack(Items.COBBLESTONE, 10);
		Baus.guardar(pequeno, mais);
		assertEquals(10, mais.getCount(), "cheio no que ele alcança: não some no que ele não alcança");
		pequeno.clearContent();
		assertTrue(pequeno.isEmpty());
		assertEquals((Alforje.ESPACOS - 9) * 64, quantos(todo), "o resto continua guardado");
		assertEquals(64, new Alforje.Alcance(todo, Alforje.ESPACOS).getItem(Alforje.ESPACOS - 1).getCount(), "e aparece com um galeto maior");
	}

	@Test
	void guardaEVoltaIgual() {
		final SimpleContainer c = new SimpleContainer(Alforje.ESPACOS);
		c.setItem(3, new ItemStack(Items.OAK_LOG, 12));
		c.setItem(Alforje.ESPACOS - 1, new ItemStack(Items.IRON_PICKAXE));
		final SimpleContainer volta = Alforje.de(Alforje.pilhas(c));
		assertEquals(Alforje.ESPACOS, volta.getContainerSize());
		for (int i = 0; i < Alforje.ESPACOS; i++)
			assertTrue(ItemStack.matches(c.getItem(i), volta.getItem(i)), "espaço " + i);
		// um arquivo de quando o alforje era menor, ou maior, também abre sem perder nada
		assertEquals(Alforje.ESPACOS, Alforje.de(List.of(new ItemStack(Items.DIRT, 5))).getContainerSize());
		final List<ItemStack> muitos = java.util.stream.IntStream.range(0, Alforje.ESPACOS + 9).mapToObj(i -> new ItemStack(Items.DIRT, 1)).toList();
		assertEquals(Alforje.ESPACOS + 9, quantos(Alforje.de(muitos)));
	}
}
