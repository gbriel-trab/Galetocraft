package br.galetocraft.lacos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.LugaresDoMato.Solto;
import net.minecraft.core.BlockPos;

/** De volta ao mato: a contagem que faz um lugar virar reduto. */
class LugaresDoMatoTest {
	private static Solto solto(String especie, String mundo, int x, int z) {
		return new Solto(especie, mundo, new BlockPos(x, 70, z), "minecraft:savanna");
	}

	private static LugaresDoMato soltar(LugaresDoMato l, String especie, int x, int z, int vezes) {
		for (int i = 0; i < vezes; i++)
			l = l.mais(solto(especie, "minecraft:overworld", x + i, z)).comReduto(3);
		return l;
	}

	@Test
	void tresIguaisNoMesmoLugarViramReduto() {
		LugaresDoMato l = soltar(LugaresDoMato.NENHUM, "taturico", 0, 0, 2);
		assertNull(l.pronto());
		assertEquals(2, l.juntos("taturico", "minecraft:overworld", new BlockPos(10, 0, 10)));
		l = l.mais(solto("taturico", "minecraft:overworld", 40, 0));
		assertNotNull(l.pronto());
		l = l.comReduto(3);
		assertEquals(1, l.redutos().size());
		assertEquals("taturico", l.redutos().get(0).especie());
		assertEquals(3, l.redutos().get(0).dia()); // só traz gente a partir do dia seguinte
		assertTrue(l.soltos().isEmpty());
	}

	@Test
	void especieLugarOuMundoDiferenteNaoSoma() {
		final LugaresDoMato l = soltar(LugaresDoMato.NENHUM, "taturico", 0, 0, 2);
		assertNull(l.mais(solto("vagalo", "minecraft:overworld", 0, 0)).pronto());
		assertNull(l.mais(solto("taturico", "minecraft:the_nether", 0, 0)).pronto());
		assertNull(l.mais(solto("taturico", "minecraft:overworld", 200, 0)).pronto());
	}

	@Test
	void oRedutoCresceComQuemEhSoltoAli() {
		LugaresDoMato l = soltar(LugaresDoMato.NENHUM, "taturico", 0, 0, 5);
		assertEquals(5, l.redutos().get(0).soltos());
		assertEquals(1, l.redutos().get(0).tamanho());
		assertEquals(6, l.redutos().get(0).proximo());
		assertTrue(l.soltos().isEmpty(), "o que é solto num reduto conta para ele, e não para um lugar novo");
		l = soltar(l, "taturico", 0, 0, 1);
		assertEquals(2, l.redutos().get(0).tamanho());
		assertEquals(10, l.redutos().get(0).proximo());
		l = soltar(l, "taturico", 0, 0, 4);
		assertEquals(3, l.redutos().get(0).tamanho());
		assertSame(l, l.mais(solto("taturico", "minecraft:overworld", 5, 5)), "no maior, ele só volta para casa");
	}

	/** Dois redutos da mesma espécie podem ter um pedaço em comum: quem é solto ali vai para o que ainda cresce. */
	@Test
	void entreDoisRedutosQuemCresceEOQueAindaPode() {
		final int longe = Numeros.RAIO + 10, meio = longe / 2;
		LugaresDoMato l = soltar(soltar(LugaresDoMato.NENHUM, "taturico", 0, 0, 10), "taturico", longe, 0, 3);
		assertEquals(2, l.redutos().size());
		assertEquals(3, l.redutos().get(0).tamanho());
		l = soltar(l, "taturico", meio, 0, 1);
		assertEquals(java.util.List.of(10, 4), l.redutos().stream().map(Reduto::soltos).toList());
		assertTrue(l.soltos().isEmpty());
		l = soltar(l, "taturico", meio, 0, 6);
		assertEquals(java.util.List.of(10, 10), l.redutos().stream().map(Reduto::soltos).toList());
		assertSame(l, l.mais(solto("taturico", "minecraft:overworld", meio, 0)), "com os dois no maior, ele só volta para casa");
	}

	@Test
	void doisPorDiaComSeisEOPrimeiroTemSangueMelhorComDez() {
		for (int soltos : new int[] { 3, 6, 10 }) {
			LugaresDoMato l = soltar(LugaresDoMato.NENHUM, "taturico", 0, 0, soltos);
			assertTrue(!l.redutos().get(0).falta(3), "no dia em que nasce, ninguém");
			for (int vez = 1; vez <= (soltos == 3 ? 1 : 2); vez++) {
				assertTrue(l.redutos().get(0).falta(4), soltos + " soltos, vez " + vez);
				assertEquals(soltos == 10 && vez == 1, l.redutos().get(0).sangueMelhor(4), soltos + " soltos, vez " + vez);
				l = l.veioAlguem(l.redutos().get(0), 4);
			}
			assertTrue(!l.redutos().get(0).falta(4), "com " + soltos + " soltos, chega por hoje");
			assertTrue(l.redutos().get(0).falta(5));
		}
	}

	/** O reduto guardado por uma versão antiga não tem a conta dos soltos nem a de quantos vieram. */
	@Test
	void redutoAntigoContinuaTrazendoUmPorDia() {
		final Reduto r = Reduto.CODEC.parse(JsonOps.INSTANCE, com.google.gson.JsonParser.parseString(
				"{\"especie\":\"taturico\",\"dimensao\":\"minecraft:overworld\",\"onde\":[1,70,2],\"bioma\":\"minecraft:savanna\",\"dia\":8}")).getOrThrow();
		assertEquals(Numeros.SOLTOS, r.soltos());
		assertTrue(!r.falta(8) && r.falta(9));
	}

	@Test
	void sangueMelhorNuncaPiora() {
		final var esp = br.galetocraft.dados.DadosGaletocraft.get().especie("taturico");
		final var rnd = net.minecraft.util.RandomSource.create(7);
		double antes = 0, depois = 0;
		for (int i = 0; i < 400; i++) {
			final var ind = br.galetocraft.galo.Individuo.novo(esp, rnd, 10);
			final int[] era = java.util.Arrays.stream(br.galetocraft.dados.Atributo.values()).mapToInt(ind::sangue).toArray();
			ind.melhorarSangue(rnd);
			for (var a : br.galetocraft.dados.Atributo.values()) {
				assertTrue(ind.sangue(a) >= era[a.ordinal()] && ind.sangue(a) <= 40);
				antes += era[a.ordinal()];
				depois += ind.sangue(a);
			}
		}
		final double n = 400 * br.galetocraft.dados.Atributo.values().length;
		assertEquals(20.5, antes / n, 0.8);
		assertEquals(27, depois / n, 0.8);
	}

	@Test
	void oSextoEsperaOJogadorDesfazerUm() {
		LugaresDoMato l = LugaresDoMato.NENHUM;
		for (int i = 0; i < 5; i++)
			l = soltar(l, "taturico", i * 1000, 0, 3);
		assertEquals(5, l.redutos().size());
		l = soltar(l, "vagalo", 9000, 0, 3);
		assertEquals(5, l.redutos().size());
		assertNotNull(l.pronto());
		// desiste do novo: os cinco ficam como estavam
		final LugaresDoMato semNovo = l.sem(l.pronto()).comReduto(4);
		assertEquals(l.redutos(), semNovo.redutos());
		assertNull(semNovo.pronto());
		// desfaz um: o novo toma o lugar
		final Reduto primeiro = l.redutos().get(0);
		final LugaresDoMato trocado = l.sem(primeiro).comReduto(4);
		assertEquals(5, trocado.redutos().size());
		assertTrue(trocado.redutos().stream().noneMatch(primeiro::mesmo));
		assertEquals("vagalo", trocado.redutos().get(4).especie());
	}

	@Test
	void umPorDiaEVoltaDoArquivo() {
		final LugaresDoMato l = soltar(LugaresDoMato.NENHUM, "taturico", 0, 0, 3).mais(solto("vagalo", "minecraft:overworld", 7, 7));
		final LugaresDoMato veio = l.veioAlguem(l.redutos().get(0), 9);
		assertEquals(9, veio.redutos().get(0).dia());
		assertEquals(veio, LugaresDoMato.CODEC.parse(JsonOps.INSTANCE, LugaresDoMato.CODEC.encodeStart(JsonOps.INSTANCE, veio).getOrThrow()).getOrThrow());
		assertSame(l, l.sem(new Reduto("vagalo", "minecraft:the_end", BlockPos.ZERO, "", 0)));
	}
}
