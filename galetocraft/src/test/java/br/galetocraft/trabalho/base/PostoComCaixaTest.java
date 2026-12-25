package br.galetocraft.trabalho.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** O que o posto faz não se perde nem se multiplica: caixa cheia, baú cheio, funil e quem carrega. */
class PostoComCaixaTest {
	/** Um posto qualquer que dá coisas. Os blocos do mod só existem com o jogo aberto; o barril empresta o lugar dele. */
	private static final class Posto extends PostoComCaixa {
		private @Nullable Parado falta;

		Posto() {
			super(BlockEntityType.BARREL, BlockPos.ZERO, Blocks.BARREL.defaultBlockState());
		}

		@Override
		public Talento talento() {
			return Talento.MINA;
		}

		@Override
		protected @Nullable Parado falta(ServerLevel mundo) {
			return falta;
		}

		@Override
		protected int servir(ServerLevel mundo, int quantos) {
			return quantos;
		}

		/** Como a estaca: cinco neves ficam para o trabalho. */
		@Override
		public int sobram(ItemStack oque) {
			return super.sobram(oque) - (oque.is(Items.SNOWBALL) ? 5 : 0);
		}
	}

	private static int quantos(Container c, Item qual) {
		int n = 0;
		for (int i = 0; i < c.getContainerSize(); i++)
			n += c.getItem(i).is(qual) ? c.getItem(i).getCount() : 0;
		return n;
	}

	@Test
	void oQueNaoCabeEsperaEOPostoPara() {
		final Posto p = new Posto();
		assertTrue(p.guardar(null, PostoComCaixa.pilhas(new ItemStack(Items.TUFF), 9 * 64)), "coube tudo");
		assertFalse(p.guardar(null, PostoComCaixa.pilhas(new ItemStack(Items.TUFF), 70)), "agora encheu");
		assertEquals(9 * 64, quantos(p, Items.TUFF));
		assertEquals(Parado.CHEIO, p.impede(null));
		// alguém tira uma pilha: a sobra entra, e nada sumiu
		assertEquals(64, p.removeItem(0, 64).getCount());
		assertEquals(Parado.CHEIO, p.impede(null), "ainda há 6 esperando");
		assertEquals(9 * 64, quantos(p, Items.TUFF));
		assertEquals(10, p.removeItem(3, 10).getCount());
		p.falta = Parado.SEM_PEDIDO;
		assertEquals(Parado.SEM_PEDIDO, p.impede(null), "coube tudo: agora só falta o que o posto pedir");
		assertEquals(9 * 64 - 10 + 6, quantos(p, Items.TUFF));
	}

	@Test
	void pilhasDoTamanhoCerto() {
		assertEquals(List.of(64, 64, 2), PostoComCaixa.pilhas(new ItemStack(Items.STONE), 130).stream().map(ItemStack::getCount).toList());
		assertEquals(List.of(16, 4), PostoComCaixa.pilhas(new ItemStack(Items.SNOWBALL), 20).stream().map(ItemStack::getCount).toList());
		assertTrue(PostoComCaixa.pilhas(new ItemStack(Items.STONE), 0).isEmpty());
	}

	@Test
	void quemCarregaDeixaDeVoltaOQueNaoCabe() {
		final Posto p = new Posto();
		p.guardar(null, PostoComCaixa.pilhas(new ItemStack(Items.DIORITE), 40));
		final SimpleContainer bau = new SimpleContainer(1);
		bau.setItem(0, new ItemStack(Items.DIORITE, 60));
		final int foram = p.mandar(new ItemStack(Items.DIORITE), 16, i -> {
			final ItemStack resto = i.copy();
			Baus.guardar(bau, resto);
			return resto;
		});
		assertEquals(4, foram);
		assertEquals(64, bau.getItem(0).getCount());
		assertEquals(36, quantos(p, Items.DIORITE));
		assertEquals(0, p.mandar(new ItemStack(Items.DIAMOND), 16, i -> ItemStack.EMPTY), "não leva o que não há");
	}

	/** Mil trocas sorteadas entre o posto, dois baús pequenos e um funil: a soma é sempre a que entrou. */
	@Test
	void nadaSePerdeNemSeMultiplica() {
		final Random r = new Random(9);
		final Item[] coisas = {Items.TUFF, Items.COAL, Items.SNOWBALL};
		for (int rodada = 0; rodada < 60; rodada++) {
			final Posto p = new Posto();
			final List<SimpleContainer> baus = List.of(new SimpleContainer(2), new SimpleContainer(1));
			final int[] entrou = new int[coisas.length], saiu = new int[coisas.length];
			for (int vez = 0; vez < 100; vez++) {
				final int c = r.nextInt(coisas.length);
				switch (r.nextInt(3)) {
					case 0 -> {
						if (p.impede(null) == Parado.CHEIO)
							continue; // cheio não trabalha
						final int n = 1 + r.nextInt(90);
						p.guardar(null, PostoComCaixa.pilhas(new ItemStack(coisas[c]), n));
						entrou[c] += n;
					}
					case 1 -> p.mandar(new ItemStack(coisas[c]), 1 + r.nextInt(20), i -> {
						final ItemStack resto = i.copy();
						baus.forEach(b -> Baus.guardar(b, resto));
						return resto;
					});
					default -> {
						final int i = r.nextInt(9);
						final ItemStack s = p.getItem(i);
						if (p.canTakeItemThroughFace(i, s, Direction.DOWN) && !s.isEmpty())
							for (int k = 0; k < coisas.length; k++)
								if (s.is(coisas[k])) {
									saiu[k] += p.removeItem(i, 1).getCount();
									break;
								}
					}
				}
			}
			// abre lugar até a sobra toda entrar na caixa
			final List<ItemStack> tirei = new ArrayList<>();
			while (p.impede(null) == Parado.CHEIO)
				tirei.add(p.removeItem(r.nextInt(9), 64));
			for (int k = 0; k < coisas.length; k++) {
				final Item qual = coisas[k];
				assertEquals(entrou[k], saiu[k] + quantos(p, qual) + baus.stream().mapToInt(b -> quantos(b, qual)).sum()
						+ tirei.stream().filter(i -> i.is(qual)).mapToInt(ItemStack::getCount).sum(), qual.toString());
			}
		}
	}

	@Test
	void oQueEDoTrabalhoNaoVaiEmbora() {
		final Posto p = new Posto();
		p.setItem(2, new ItemStack(Items.SNOWBALL, 9));
		p.setItem(4, new ItemStack(Items.COAL, 3));
		assertEquals(4, p.paraLevar().getCount());
		assertTrue(p.paraLevar().is(Items.SNOWBALL), "o que mais sobra vai primeiro");
		assertEquals(4, p.mandar(new ItemStack(Items.SNOWBALL), 16, i -> ItemStack.EMPTY));
		assertEquals(5, p.getItem(2).getCount());
		assertFalse(p.canTakeItemThroughFace(2, p.getItem(2), Direction.DOWN), "nem o funil leva as que ficam");
		assertTrue(p.canTakeItemThroughFace(4, p.getItem(4), Direction.DOWN));
		assertFalse(p.canTakeItemThroughFace(4, p.getItem(4), Direction.NORTH), "o funil só tira por baixo");
		assertTrue(p.paraLevar().is(Items.COAL));
	}
}
