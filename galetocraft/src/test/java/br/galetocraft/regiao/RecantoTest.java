package br.galetocraft.regiao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import br.galetocraft.regiao.Regioes.Pedido;
import br.galetocraft.regiao.Regioes.Regiao;

/** O recanto: com que região um lugar se parece, quantas estrelas ele tem e o que os viajantes trazem para montá-lo. */
class RecantoTest {
	private static final int N = Regioes.todas().size() * Recanto.ESTRELAS;

	/** A contagem de um lugar com estes números para os três pedidos desta região. */
	private static int[] lugar(String regiao, int... tem) {
		final int[] n = new int[N];
		System.arraycopy(tem, 0, n, Regioes.todas().indexOf(Regioes.de(regiao)) * Recanto.ESTRELAS, tem.length);
		return n;
	}

	private static int[] cheio(String regiao) {
		return lugar(regiao, Regioes.de(regiao).pedidos().stream().mapToInt(Pedido::quantos).toArray());
	}

	@Test
	void cadaPedidoCumpridoEUmaEstrela() {
		for (Regiao r : Regioes.todas()) {
			assertEquals(Recanto.ESTRELAS, r.pedidos().size(), r.id());
			assertEquals(3, Recanto.ler(cheio(r.id()), r).estrelas(), r.id());
			assertEquals(0, Recanto.ler(new int[N], r).estrelas(), r.id());
			final int[] quase = cheio(r.id());
			quase[Regioes.todas().indexOf(r) * Recanto.ESTRELAS]--;
			assertEquals(2, Recanto.ler(quase, r).estrelas(), r.id() + " com um bloco a menos no primeiro pedido");
		}
	}

	@Test
	void oLugarViraARegiaoComQueSeParece() {
		assertNull(Recanto.parecida(new int[N], null, null), "nada montado, em bioma de outro mod: região nenhuma");
		assertEquals("campina", Recanto.parecida(new int[N], null, Regioes.de("campina")).id(), "nada montado: a do bioma");
		for (Regiao r : Regioes.todas())
			assertEquals(r.id(), Recanto.parecida(cheio(r.id()), null, Regioes.de("campina")).id(), "montado por inteiro na campina");
	}

	@Test
	void aRegiaoDeAntesSoDaAVezComFolga() {
		final int[] n = cheio("bosque");
		final Regiao neve = Regioes.de("neve");
		System.arraycopy(cheio("neve"), Regioes.todas().indexOf(neve) * 3, n, Regioes.todas().indexOf(neve) * 3, 3);
		assertEquals("neve", Recanto.parecida(n, neve, null).id(), "empatadas: fica a de antes");
		assertEquals("bosque", Recanto.parecida(n, Regioes.de("bosque"), null).id());
	}

	/** O que volta de uma viagem é coisa que o recanto de lá pede: é assim que explorar vira base. */
	@Test
	void oQueSeTrazServeParaORecantoDeLa() {
		for (Regiao r : Regioes.todas()) {
			assertEquals(3, r.traz().size(), r.id());
			for (int i = 0; i < 3; i++) {
				final ItemStack item = r.traz().get(i).pilha(1);
				final Pedido p = r.pedidos().get(i);
				assertTrue(item.getItem() != Items.AIR && item.getCount() <= item.getMaxStackSize() / 2, r.id() + " traz " + item);
				assertEquals(item.getCount() * 2, r.traz().get(i).pilha(2).getCount());
			}
			// os grupos do jogo não existem aqui: basta um dos três bater pelo nome, e nas cenas do Minecraft todos contam
			final List<String> pede = r.pedidos().stream().flatMap(p -> p.blocos().stream()).toList();
			assertTrue(IntStream.range(0, 3).mapToObj(i -> r.traz().get(i).pilha(1)).filter(s -> s.getItem() instanceof BlockItem b
					&& pede.contains(BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath())).count() >= 2
					|| pede.stream().anyMatch(b -> b.startsWith("#")), r.id());
		}
	}
}
