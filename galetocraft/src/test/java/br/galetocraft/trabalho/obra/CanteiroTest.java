package br.galetocraft.trabalho.obra;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.vila.ConferirVilasTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtOps;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A obra inteira num mundo de mentira: a casa sai igual à planta, e nenhum material some ou se multiplica no caminho. */
class CanteiroTest {
	private static final BlockPos CANTO = new BlockPos(100, TerrenoDeMentira.CHAO, -40);

	@BeforeAll
	static void ligar() {
		ConferirVilasTest.ligarEtiquetas();
	}

	/** Uma cor de cada planta, cada uma virada para um lado. */
	private static List<Encaixe> casas() {
		final List<Encaixe> l = new ArrayList<>();
		int giro = 0;
		for (Plantas.Folha f : Plantas.todas())
			l.add(new Encaixe(Plantas.ler(f.id(), f.variantes().get(giro % f.variantes().size())), CANTO, Rotation.values()[giro++ % 4]));
		return l;
	}

	private static Encaixe casa(String id) {
		return new Encaixe(Plantas.ler(id, Plantas.folha(id).variantes().getFirst()), CANTO, Rotation.CLOCKWISE_90);
	}

	private static int[] custo(Planta p) {
		return Arrays.stream(Material.values()).mapToInt(p::custo).toArray();
	}

	/** Salva, fecha o mundo com os blocos que estiverem no ar e abre de novo. */
	private static Canteiro reabrir(Canteiro c, TerrenoDeMentira t) {
		t.fechar();
		return Canteiro.CODEC.parse(NbtOps.INSTANCE, Canteiro.CODEC.encodeStart(NbtOps.INSTANCE, c).getOrThrow()).getOrThrow();
	}

	private static void ateOFim(Canteiro c, TerrenoDeMentira t) {
		for (int i = 0; i < 20000 && c.fase() != Fase.PRONTA; i++) {
			assertNull(c.impede(t), c.casa().planta().id() + " parou: faltam " + Arrays.toString(c.falta()));
			c.servir(t, 5);
			t.passar(false);
		}
		assertEquals(Fase.PRONTA, c.fase(), c.casa().planta().id());
	}

	private static void igualAPlanta(Encaixe casa, TerrenoDeMentira t) {
		final Planta p = casa.planta();
		final List<String> errados = new ArrayList<>();
		for (int i = 0; i < p.lugares(); i++) {
			final BlockState pede = casa.estado(i), ali = t.getBlockState(casa.onde(i));
			if (pede == null)
				continue;
			final boolean chao = i < p.largura() * p.fundo() && p.chao(i) != Planta.Chao.BLOCO;
			if (chao ? !Canteiro.firme(t, casa.onde(i)) : ali != pede && !Planta.igual(ali, pede))
				errados.add(p.onde(i) + ": " + ali + " no lugar de " + pede);
		}
		assertEquals(List.of(), errados, p.id() + " " + casa.giro());
	}

	private static int soma(int[] l) {
		return Arrays.stream(l).sum();
	}

	@Test
	void todaCasaSaiIgualAPlantaEPeloPrecoCerto() {
		for (Encaixe casa : casas()) {
			final TerrenoDeMentira t = new TerrenoDeMentira();
			t.encher(custo(casa.planta()));
			final int[] antes = t.estoque();
			final Canteiro c = new Canteiro(casa, false);
			ateOFim(c, t);
			igualAPlanta(casa, t);
			final int[] sobrou = t.tudo();
			for (Material m : Material.values())
				assertEquals(antes[m.ordinal()] - casa.planta().custo(m), sobrou[m.ordinal()], casa.planta().id() + ": " + m);
			assertEquals(0, soma(c.testeSaldo()));
			assertEquals(Parado.SEM_PEDIDO, c.impede(t));
			assertEquals(c.total(), c.prontas());
		}
	}

	/** Parar no meio, salvar com blocos no ar e voltar quantas vezes for: a mesma casa, pelo mesmo preço. */
	@Test
	void pararEVoltarNaoPerdeNemRepete() {
		final Random sorte = new Random(7);
		for (Encaixe casa : casas().subList(0, 20)) {
			final TerrenoDeMentira t = new TerrenoDeMentira();
			t.voo = sorte;
			t.encher(custo(casa.planta()));
			final int[] antes = t.estoque();
			Canteiro c = new Canteiro(casa, false);
			for (int i = 0; i < 20000 && c.fase() != Fase.PRONTA; i++) {
				c.servir(t, 1 + sorte.nextInt(5));
				t.passar(false);
				if (sorte.nextInt(12) == 0)
					c = reabrir(c, t);
				else if (sorte.nextInt(8) == 0)
					c.conferir(t);
			}
			igualAPlanta(casa, t);
			for (Material m : Material.values())
				assertEquals(antes[m.ordinal()] - casa.planta().custo(m), t.tudo()[m.ordinal()], casa.planta().id() + ": " + m);
			assertEquals(0, t.voando());
		}
	}

	/** O que se lê na tela: a casa pronta continua inteira depois de reabrir o mundo, e ao desfazer a conta desce até o fim. */
	@Test
	void aContaDeProntasSobrevive() {
		final Encaixe casa = casas().getFirst();
		final TerrenoDeMentira t = new TerrenoDeMentira();
		t.encher(custo(casa.planta()));
		Canteiro c = new Canteiro(casa, false);
		ateOFim(c, t);
		c = reabrir(c, t);
		assertEquals(c.total(), c.prontas());
		c.desfazer();
		int antes = c.prontas();
		assertTrue(antes > c.total() * 0.8 && antes <= c.total(), antes + " de " + c.total());
		while (!c.desfeita(t)) {
			c.servir(t, 1);
			assertTrue(c.prontas() < antes || c.prontas() == 0, "desce: " + antes + " e " + c.prontas());
			antes = c.prontas();
		}
		assertEquals(0, antes);
	}

	/** Sem material, ela faz o que dá, diz o que falta, e com exatamente isso ela acaba. */
	@Test
	void faltaMaterialEChega() {
		for (String id : List.of("base/abrigo", "sertao/doceira", "serra/oleiro", "praia/rede")) {
			final Encaixe casa = casa(id);
			final TerrenoDeMentira t = new TerrenoDeMentira();
			final int[] tudo = custo(casa.planta()), metade = Arrays.stream(tudo).map(n -> n / 20 * 10).toArray();
			metade[Material.MADEIRA.ordinal()] = 0;
			t.encher(metade);
			final Canteiro c = new Canteiro(casa, false);
			for (int i = 0; i < 5000 && c.impede(t) == null; i++)
				c.servir(t, 3);
			assertEquals(Parado.SEM_MATERIAL, c.impede(t), id);
			assertTrue(t.postos > 0, id + ": o que dava para fazer foi feito");
			assertEquals(0, c.servir(t, 10));
			assertEquals(tudo[Material.MADEIRA.ordinal()], c.falta()[Material.MADEIRA.ordinal()], id);
			t.encher(c.falta());
			assertEquals(Parado.SEM_MATERIAL, c.impede(t), "só nota quando olha de novo");
			c.conferir(t);
			assertArrayEquals(new int[7], c.falta());
			ateOFim(c, t);
			igualAPlanta(casa, t);
		}
	}

	/** Desfazer devolve tudo: o que valia nos baús antes é o que vale depois, e o mundo fica como era. */
	@Test
	void desfazerDevolveTudo() {
		final Random sorte = new Random(11);
		for (Encaixe casa : casas()) {
			final TerrenoDeMentira t = new TerrenoDeMentira((x, z) -> TerrenoDeMentira.CHAO - Math.floorMod(x, 4));
			final int[] tem = custo(casa.planta());
			tem[Material.PEDRA.ordinal()] += 20000;
			t.bau.put(Items.CHERRY_LOG, tem[0] / 40 + 1);
			t.bau.put(Items.CLAY, tem[2] / 40 + 1);
			tem[0] = tem[2] = 0;
			t.encher(tem);
			final Map<Item, Integer> antes = new HashMap<>(t.bau);
			final int[] valia = t.estoque();
			Canteiro c = new Canteiro(casa, false);
			if (sorte.nextInt(3) == 0)
				ateOFim(c, t);
			else
				for (int i = sorte.nextInt(400); i > 0 && c.fase() != Fase.PRONTA; i--)
					c.servir(t, 3);
			c.desfazer();
			for (int i = 0; i < 20000 && !c.desfeita(t); i++) {
				c.servir(t, 4);
				if (sorte.nextInt(50) == 0)
					c = reabrir(c, t);
			}
			assertTrue(c.desfeita(t));
			c.trocado(t);
			assertArrayEquals(valia, t.tudo(), casa.planta().id());
			for (Item i : List.of(Items.CHERRY_LOG, Items.CLAY))
				assertEquals(antes.get(i), t.bau.get(i), 1, "a tora volta tora: " + casa.planta().id());
			for (var e : t.blocos.entrySet())
				assertTrue(e.getValue().isAir() || e.getValue().is(BlockTags.DIRT) || e.getValue().is(BlockTags.SAND), casa.planta().id() + " deixou " + e.getValue());
		}
	}

	/** Terra e areia de graça não viram material: o que a casa tira do chão ao ser desfeita é só o que ela pôs. */
	@Test
	void desfazerFechaOBuracoDoPiso() {
		final Encaixe casa = casa("base/abrigo");
		final TerrenoDeMentira t = new TerrenoDeMentira();
		t.encher(custo(casa.planta()));
		final Canteiro c = new Canteiro(casa, false);
		ateOFim(c, t);
		c.desfazer();
		while (!c.desfeita(t))
			c.servir(t, 4);
		for (int i = 0; i < casa.planta().largura() * casa.planta().fundo(); i++)
			assertTrue(Canteiro.firme(t, casa.onde(i)), "ficou um buraco em " + casa.onde(i));
	}

	/**
	 * Uma pessoa mexendo o tempo todo: quebra, ajuda, põe outra coisa no lugar e atrapalha o caminho. A obra acaba, não tira nada que ela
	 * pôs, e a conta fecha: o que saiu dos baús é o que está de pé, mais o que ela quebrou.
	 */
	@Test
	void genteMexendoNaoConfundeAObra() {
		final Random sorte = new Random(3);
		for (Encaixe casa : casas().subList(0, 24)) {
			final TerrenoDeMentira t = new TerrenoDeMentira();
			t.voo = sorte;
			final int[] tem = custo(casa.planta());
			for (int m = 0; m < tem.length; m++)
				tem[m] = tem[m] * 3 + 1000;
			t.encher(tem);
			final int[] antes = t.estoque();
			final int[] quebrado = new int[7];
			final Map<BlockPos, BlockState> dela = new HashMap<>();
			Canteiro c = new Canteiro(casa, false);
			while (c.fase() == Fase.LIMPAR)
				c.servir(t, 1);
			final List<Planta.Passo> passos = casa.planta().passos();
			for (int i = 0; i < 20000 && c.fase() != Fase.PRONTA; i++) {
				c.servir(t, 1 + sorte.nextInt(4));
				t.passar(false);
				if (i < 400) {
					final Planta.Passo passo = passos.get(sorte.nextInt(passos.size()));
					final BlockPos p = casa.onde(passo.lugar());
					final BlockState pede = casa.estado(passo.lugar()), ali = t.getBlockState(p);
					switch (sorte.nextInt(5)) {
						case 0 -> { // quebra um bloco pronto (com os outros dele, se são dois)
							if (Planta.igual(ali, pede) && !dela.containsKey(p) && !(pede.getBlock() instanceof LiquidBlock)) {
								for (int l : passo.lugares())
									t.set(casa.onde(l), Blocks.AIR);
								for (int m = 0; m < 7; m++)
									quebrado[m] += passo.custo()[m];
							}
						}
						case 1 -> { // ajuda com o bloco certo
							if (ali.isAir() && passo.lugares().length == 1 && Planta.fica(t, p, pede)) {
								t.blocos.put(p, pede);
								dela.put(p, pede);
							}
						}
						case 2 -> { // põe outra coisa
							if (ali.isAir() && sorte.nextInt(8) == 0) {
								t.set(p, Blocks.LAPIS_BLOCK);
								dela.put(p, Blocks.LAPIS_BLOCK.defaultBlockState());
							}
						}
						case 3 -> t.gente.add(p);
						default -> t.gente.clear();
					}
				} else
					t.gente.clear();
				if (i % 4 == 3)
					c.conferir(t);
				if (sorte.nextInt(30) == 0)
					c = reabrir(c, t);
			}
			final String nome = casa.planta().id();
			assertEquals(Fase.PRONTA, c.fase(), nome);
			dela.forEach((p, s) -> assertEquals(s, t.getBlockState(p), nome + ": mexeu no que era dela"));
			final int[] sobrou = t.tudo(), dePe = new int[7];
			for (Planta.Passo passo : passos) {
				final BlockPos p = casa.onde(passo.lugar());
				if (dela.containsKey(p))
					continue;
				if (Planta.igual(t.getBlockState(p), casa.estado(passo.lugar())))
					for (int m = 0; m < 7; m++)
						dePe[m] += passo.custo()[m];
			}
			for (Material m : Material.values())
				assertEquals(antes[m.ordinal()], sobrou[m.ordinal()] + dePe[m.ordinal()] + quebrado[m.ordinal()], nome + ": " + m);
		}
	}

	/** Num barranco sobe um alicerce até a casa, com as pedras que a vistoria prometeu; terra não custa nada. */
	@Test
	void noBarrancoSobeOAlicerce() {
		for (Encaixe casa : casas()) {
			final TerrenoDeMentira t = new TerrenoDeMentira((x, z) -> TerrenoDeMentira.CHAO - Math.floorDiv(Math.floorMod(x, 12), 2));
			final Vistoria v = Vistoria.de(t, CANTO, casa);
			assertEquals(Map.of(), v.problemas(), casa.planta().id());
			final int[] tem = custo(casa.planta());
			tem[Material.PEDRA.ordinal()] += v.pedras() * 10 + 5000;
			t.encher(tem);
			final int antes = t.estoque()[Material.PEDRA.ordinal()];
			final Canteiro c = new Canteiro(casa, false);
			ateOFim(c, t);
			igualAPlanta(casa, t);
			int escondida = 0; // a pedra debaixo da parede só se paga onde não havia chão
			for (int i = 0; i < casa.planta().largura() * casa.planta().fundo(); i++) {
				if (casa.planta().chao(i) == Planta.Chao.NADA)
					continue;
				for (int d = 0; d <= Custos.FUNDO; d++)
					if (d > 0 || casa.planta().chao(i) != Planta.Chao.BLOCO)
						escondida += t.blocos.getOrDefault(casa.onde(i).below(d), Blocks.AIR.defaultBlockState()).isAir() || Canteiro.ehTerra(casa, i) ? 0 : 1;
				assertTrue(Canteiro.firme(t, casa.onde(i).below()), casa.planta().id() + ": sem chão em " + casa.onde(i));
			}
			assertEquals(v.pedras(), escondida, casa.planta().id());
			assertEquals(antes - casa.planta().custo(Material.PEDRA) - v.pedras() * 10, t.estoque()[Material.PEDRA.ordinal()], 80, casa.planta().id());
		}
	}

	private static void arvore(TerrenoDeMentira t, BlockPos pe) {
		for (int y = 1; y <= 5; y++)
			t.set(pe.above(y), Blocks.OAK_LOG);
		for (int x = -2; x <= 2; x++)
			for (int z = -2; z <= 2; z++)
				for (int y = 4; y <= 6; y++)
					if (!t.getBlockState(pe.offset(x, y, z)).is(Blocks.OAK_LOG))
						t.blocos.put(pe.offset(x, y, z), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 2));
	}

	/** Mato, morro e árvore no caminho: sai tudo o que é do mundo, a árvore inteira, e vai para os baús. */
	@Test
	void limpaOTerreno() {
		final Encaixe casa = casa("base/deposito");
		final TerrenoDeMentira t = new TerrenoDeMentira((x, z) -> TerrenoDeMentira.CHAO + (x > CANTO.getX() + 6 ? 3 : 0));
		arvore(t, CANTO.offset(2, 0, 2));
		t.set(CANTO.offset(4, 1, 4), Blocks.SHORT_GRASS);
		t.set(CANTO.offset(3, 1, 5), Blocks.POPPY);
		assertTrue(Vistoria.de(t, CANTO, casa).serve());
		t.encher(custo(casa.planta()));
		final Canteiro c = new Canteiro(casa, false);
		ateOFim(c, t);
		igualAPlanta(casa, t);
		assertEquals(5, t.doMato.stream().filter(s -> s.is(Blocks.OAK_LOG)).count(), "a árvore toda");
		assertTrue(t.doMato.stream().anyMatch(s -> s.is(Blocks.POPPY)));
		assertTrue(t.doMato.stream().filter(s -> s.is(Blocks.DIRT) || s.is(Blocks.GRASS_BLOCK)).count() > 20, "o morro");
	}

	@Test
	void aVistoriaDizPorQueNao() {
		final Encaixe casa = casa("base/abrigo");
		final TerrenoDeMentira t = new TerrenoDeMentira();
		assertTrue(Vistoria.de(t, CANTO, casa).serve());
		assertEquals(Vistoria.Nao.LONGE, Vistoria.de(t, CANTO.offset(60, 0, 0), casa).primeiro());
		assertEquals(Vistoria.Nao.FORA, Vistoria.de(t, CANTO.atY(318), new Encaixe(casa.planta(), CANTO.atY(318), casa.giro())).primeiro());
		assertEquals(Vistoria.Nao.FUNDO, Vistoria.de(new TerrenoDeMentira((x, z) -> TerrenoDeMentira.CHAO - 8), CANTO, casa).primeiro());
		assertTrue(Vistoria.de(new TerrenoDeMentira((x, z) -> TerrenoDeMentira.CHAO - Custos.FUNDO), CANTO, casa).serve() || casa.planta().chao(0) == Planta.Chao.NADA);
		final BlockPos dentro = CANTO.offset(3, 2, 3);
		for (Block b : List.of(Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.GLASS, Blocks.OAK_LOG, Blocks.CHEST)) {
			final TerrenoDeMentira o = new TerrenoDeMentira();
			o.set(dentro, b);
			final Vistoria v = Vistoria.de(o, CANTO, casa);
			assertEquals(Vistoria.Nao.OCUPADO, v.primeiro(), b.toString());
			assertEquals(List.of(dentro), v.problemas().get(Vistoria.Nao.OCUPADO));
		}
		for (Block b : List.of(Blocks.WATER, Blocks.LAVA)) {
			final TerrenoDeMentira o = new TerrenoDeMentira();
			o.set(dentro, b);
			assertEquals(Vistoria.Nao.AGUA, Vistoria.de(o, CANTO, casa).primeiro());
		}
		for (Block b : List.of(Blocks.DIRT, Blocks.SAND, Blocks.STONE, Blocks.SHORT_GRASS, Blocks.DANDELION, Blocks.SNOW, Blocks.SNOW_BLOCK)) {
			final TerrenoDeMentira o = new TerrenoDeMentira();
			o.set(dentro, b);
			assertTrue(Vistoria.de(o, CANTO, casa).serve(), b + " é do mundo");
		}
	}

	@Test
	void noCriativoNaoGastaNemDevolve() {
		final Encaixe casa = casa("base/torre");
		final TerrenoDeMentira t = new TerrenoDeMentira();
		final Canteiro c = new Canteiro(casa, true);
		ateOFim(c, t);
		igualAPlanta(casa, t);
		c.desfazer();
		while (!c.desfeita(t))
			c.servir(t, 9);
		c.trocado(t);
		assertEquals(0, soma(t.estoque()));
	}

	/** O giro da casa e o de cada bloco dela são o mesmo: a frente sempre olha para fora. */
	@Test
	void aFrenteViraJunto() {
		final Planta p = Plantas.ler("base/abrigo", "");
		for (Rotation g : Rotation.values()) {
			final Encaixe e = new Encaixe(p, CANTO, g);
			final var caixa = e.caixa();
			final Direction frente = e.frente();
			for (int x = 0; x < p.largura(); x++) {
				final BlockPos n = e.onde(p.lugar(x, 1, 0));
				assertTrue(caixa.isInside(n));
				assertFalse(caixa.isInside(n.relative(frente)), "a camada z = 0 é a da frente");
			}
			for (Direction d : Direction.Plane.HORIZONTAL)
				assertSame(g.rotate(d), Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, d).rotate(g)
						.getValue(net.minecraft.world.level.block.StairBlock.FACING));
		}
	}

	/** Meio vidro, um décimo de pano: toda sobra tem uma coisa em que voltar. */
	@Test
	void todaSobraVoltaInteira() {
		for (Material m : Material.values()) {
			int passo = 0;
			for (Encaixe e : casas())
				for (Planta.Passo p : e.planta().passos())
					passo = mdc(passo, p.custo()[m.ordinal()]);
			for (Item i : Custos.testeQueValem())
				if (Custos.valor(new ItemStack(i)).material() == m)
					passo = mdc(passo, Custos.valor(new ItemStack(i)).decimos());
			assertEquals(0, passo % Custos.troco(m).getLast().decimos(), m + " anda de " + passo + " em " + passo + " décimos");
			for (Custos.Troco c : Custos.troco(m)) {
				final Custos.Valor v = Custos.valor(new ItemStack(c.oque()));
				assertTrue(v == null || v.equals(new Custos.Valor(m, c.decimos())), c + " vale outra coisa em \"vale\"");
			}
		}
	}

	private static int mdc(int a, int b) {
		return b == 0 ? a : mdc(b, a % b);
	}
}
