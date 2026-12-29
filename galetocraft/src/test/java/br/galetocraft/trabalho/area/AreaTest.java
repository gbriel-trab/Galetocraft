package br.galetocraft.trabalho.area;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A área marcada com a estaca: de que canto a que canto, quanto cabe nela, a escadinha do buraco e a estaca de antes de haver áreas. */
class AreaTest {
	private static final BlockPos ESTACA = new BlockPos(100, 64, -30);

	@BeforeAll
	static void minecraft() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void aEstacaFicaDeForaParaQualquerLadoQueSeAponte() {
		for (int sx : new int[] { -1, 1 })
			for (int sz : new int[] { -1, 1 }) {
				final Area a = Area.de(Faina.CAVAR, ESTACA, ESTACA.getX() + 5 * sx, ESTACA.getZ() + 3 * sz, 4);
				assertEquals(5, a.largura());
				assertEquals(3, a.fundo());
				assertEquals(sx > 0 ? 101 : 95, a.x0());
				assertEquals(sz > 0 ? -29 : -33, a.z0());
				assertFalse(a.dentro(ESTACA), "a estaca não é cavada com o resto");
				assertFalse(a.dentro(ESTACA.below()), "nem o chão em que ela está fincada");
			}
	}

	@Test
	void apontarParaAPropriaEstacaMarcaUmBlocoELongeDemaisParaNoLimite() {
		final Area um = Area.de(Faina.ROCA, ESTACA, ESTACA.getX(), ESTACA.getZ(), 0);
		assertEquals(1, um.chao());
		assertFalse(um.dentro(ESTACA));
		final Area grande = Area.de(Faina.CAVAR, ESTACA, ESTACA.getX() + 500, ESTACA.getZ() - 500, 500);
		assertEquals(Area.LADO, grande.largura());
		assertEquals(Area.LADO, grande.fundo());
		assertEquals(Faina.CAVAR.maior(), grande.medida(), "o servidor não acredita em qualquer número");
		assertEquals(0, Area.de(Faina.CAVAR, ESTACA, 105, -25, -7).medida());
	}

	@Test
	void aGrandeChamaMaisGente() {
		assertEquals(1, Area.de(Faina.ROCA, ESTACA, 107, -23, 0).lugares());
		assertEquals(2, Area.de(Faina.ROCA, ESTACA, 110, -20, 0).lugares());
		assertEquals(3, Area.de(Faina.ROCA, ESTACA, 132, 2, 0).lugares());
	}

	@Test
	void quantosBlocosOMuroPede() {
		assertEquals(66, Area.de(Faina.CONSTRUIR, ESTACA, 107, -24, 3).blocos(), "7 por 6 em volta, três de altura");
		assertEquals(30, Area.de(Faina.CONSTRUIR, ESTACA, 106, -25, 0).blocos(), "o piso é o chão inteiro");
		assertEquals(20, Area.de(Faina.CONSTRUIR, ESTACA, 101, -20, 2).blocos(), "um muro reto não tem meio");
	}

	@Test
	void aEscadinhaDesceUmPorCamadaSempreEncostada() {
		for (int cx : new int[] { 93, 107 })
			for (int cz : new int[] { -35, -25 }) {
				final Area a = Area.de(Faina.CAVAR, ESTACA, cx, cz, 30);
				BlockPos antes = null;
				for (int y = 63; y > 63 - 30; y--) {
					final List<BlockPos> degraus = new ArrayList<>();
					for (int x = a.x0(); x <= a.x1(); x++)
						for (int z = a.z0(); z <= a.z1(); z++)
							if (Cava.ehDegrau(a, ESTACA, new BlockPos(x, y, z)))
								degraus.add(new BlockPos(x, y, z));
					assertEquals(1, degraus.size(), "um degrau na camada " + y);
					final BlockPos d = degraus.getFirst();
					assertTrue(a.naBeira(d.getX(), d.getZ()));
					if (antes != null)
						assertEquals(2, antes.distManhattan(d), "um para o lado e um para baixo, de " + antes + " a " + d);
					antes = d;
				}
			}
		assertFalse(Cava.ehDegrau(Area.de(Faina.CAVAR, ESTACA, 107, -25, 2), ESTACA, new BlockPos(101, 63, -29)), "do raso se sai pulando");
	}

	@Test
	void salvaELeDeVolta() {
		final HashSet<Area> todas = new HashSet<>();
		for (Faina f : Faina.values()) {
			final Area a = Area.de(f, ESTACA, 90, -20, 3);
			assertEquals(a, Area.CODEC.parse(JsonOps.INSTANCE, Area.CODEC.encodeStart(JsonOps.INSTANCE, a).getOrThrow()).getOrThrow());
			todas.add(a);
		}
		assertEquals(4, todas.size());
		assertEquals(0, Area.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"faina\":\"roca\",\"x0\":1,\"z0\":2,\"x1\":3,\"z1\":4,\"y\":5}")).getOrThrow().medida(), "sem medida também vale");
	}

	@Test
	void aEstacaAntigaContinuaCuidandoDaRocaEmVolta() {
		final Area a = Area.antiga(ESTACA, 6);
		assertEquals(Faina.ROCA, a.faina());
		assertEquals(13, a.largura());
		assertEquals(13, a.fundo());
		assertTrue(a.dentro(ESTACA.offset(-6, 0, 6)));
	}

	@Test
	void cadaFainaGuardaNaCaixaSoOQueUsa() {
		assertTrue(Roteiro.entra(Faina.ROCA, new ItemStack(Items.WHEAT_SEEDS)));
		assertTrue(Roteiro.entra(Faina.CONSTRUIR, new ItemStack(Items.COBBLESTONE)));
		assertTrue(Roteiro.entra(Faina.CONSTRUIR, new ItemStack(Items.OAK_FENCE)));
		assertFalse(Roteiro.entra(Faina.CONSTRUIR, new ItemStack(Items.CHEST)));
		assertFalse(Roteiro.entra(Faina.CONSTRUIR, new ItemStack(Items.TORCH)));
		assertFalse(Roteiro.entra(Faina.CONSTRUIR, new ItemStack(Items.SAND)), "o que cai não fica no muro");
	}
}
