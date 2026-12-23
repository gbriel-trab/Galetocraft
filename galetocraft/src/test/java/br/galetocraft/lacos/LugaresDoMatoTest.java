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
	void ondeJaEhRedutoOSoltoSoVoltaParaCasa() {
		final LugaresDoMato l = soltar(LugaresDoMato.NENHUM, "taturico", 0, 0, 3);
		assertSame(l, l.mais(solto("taturico", "minecraft:overworld", 5, 5)));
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
