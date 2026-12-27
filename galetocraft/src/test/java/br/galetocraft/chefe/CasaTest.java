package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.Trofeus;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** A casa que não estava ali ontem: os números, o que se guarda e o chão que ela escolhe na beira da vila. */
@ExtendWith(MinecraftLigado.class)
class CasaTest {
	private static final BlockPos PRACA = new BlockPos(1000, 70, -300);
	/** Um largo de 39×39, duas ruas e quatro casas. */
	private static final List<BoundingBox> VILA = List.of(new BoundingBox(981, 60, -319, 1019, 90, -281), new BoundingBox(996, 66, -280, 1004, 72, -260),
			new BoundingBox(1020, 66, -304, 1040, 72, -296), new BoundingBox(1006, 66, -278, 1022, 84, -262), new BoundingBox(978, 66, -278, 994, 84, -262),
			new BoundingBox(1024, 66, -326, 1040, 84, -308), new BoundingBox(1024, 66, -292, 1040, 84, -276));

	/** Um terreno plano e bom; cada teste muda o que quer. */
	private static class Plano implements CasasNasVilas.Terreno {
		@Override
		public int chao(int x, int z) {
			return 70;
		}

		@Override
		public boolean bom(int x, int z) {
			return true;
		}
	}

	private static BlockPos lugar(CasasNasVilas.Terreno t) {
		return CasasNasVilas.lugar(VILA, PRACA, CasaRegras.N.naVilaPerto(), CasaRegras.N.naVilaLonge(), t);
	}

	private static int daVila(BlockPos p) {
		return VILA.stream().mapToInt(b -> Math.max(Math.max(b.minX() - p.getX(), p.getX() - b.maxX()), Math.max(b.minZ() - p.getZ(), p.getZ() - b.maxZ()))).min().orElseThrow();
	}

	@Test
	void naVilaElaFicaForaDasCasasEPertoDoLargo() {
		final BlockPos p = lugar(new Plano());
		assertNotNull(p);
		assertTrue(daVila(p) >= CasaRegras.N.naVilaPerto() && daVila(p) <= CasaRegras.N.naVilaLonge(), p + " a " + daVila(p));
		assertTrue(Math.hypot(p.getX() - PRACA.getX(), p.getZ() - PRACA.getZ()) < 40, "perto do largo: " + p);
	}

	@Test
	void naVilaElaProcuraOutroLadoSeUmNaoServe() {
		final BlockPos p = lugar(new Plano() {
			@Override
			public boolean bom(int x, int z) {
				return x > 1050; // só para lá das casas do leste há terra
			}
		});
		assertNotNull(p);
		assertTrue(p.getX() >= 1053, "o chão inteiro dela é bom: " + p);
	}

	@Test
	void naLadeiraServeUmChaoComDegraus() {
		final BlockPos p = lugar(new Plano() {
			@Override
			public int chao(int x, int z) {
				return 70 + Math.floorDiv(x, 6); // um degrau a cada seis blocos
			}
		});
		assertNotNull(p);
	}

	@Test
	void naEncostaBravaOuNaAguaNaoHaLugar() {
		assertNull(lugar(new Plano() {
			@Override
			public int chao(int x, int z) {
				return 70 + 2 * x;
			}
		}));
		assertNull(lugar(new Plano() {
			@Override
			public boolean bom(int x, int z) {
				return false;
			}
		}));
		assertNull(CasasNasVilas.lugar(List.of(), PRACA, 4, 14, new Plano()), "a vila ainda não chegou");
	}

	@Test
	void oNivelDelaEODoMeioDeQuemLuta() {
		final RandomSource rnd = RandomSource.create(4);
		final var especie = DadosGaletocraft.get().especie("vagalo");
		final List<Guardado> vao = IntStream.of(12, 20, 40).mapToObj(n -> new Guardado(UUID.randomUUID(), "vagalo", Individuo.novo(especie, rnd, n))).toList();
		assertEquals(24, CasaRegras.nivel(vao));
		assertEquals(1, CasaRegras.nivel(List.of()));
	}

	private static <T> T vaiEVolta(Codec<T> codec, T oQue) {
		return codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, oQue).getOrThrow()).getOrThrow();
	}

	@Test
	void oQueSeGuardaVoltaIgual() {
		final Individuo ela = Individuo.novo(DadosGaletocraft.get().especie(CasaRegras.ESPECIE), RandomSource.create(9), 43);
		final var historia = vaiEVolta(CasaDaMata.Historia.CODEC, new CasaDaMata.Historia(17, Optional.of(ela)));
		assertEquals(17, historia.ultima());
		assertEquals(43, historia.vencida().orElseThrow().nivel());
		assertEquals(ela.sexo(), historia.vencida().orElseThrow().sexo());
		final var nunca = CasaDaMata.Historia.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
		assertTrue(5 - nunca.ultima() >= CasaRegras.N.noites(), "quem nunca a viu não espera três noites");
		final var m = vaiEVolta(CasasNasVilas.Moradora.CODEC, new CasasNasVilas.Moradora(PRACA, Optional.of(PRACA.north(30)), ela));
		assertEquals(PRACA, m.praca());
		assertEquals(PRACA.north(30), m.lugar().orElseThrow());
		assertTrue(vaiEVolta(CasasNasVilas.Moradora.CODEC, new CasasNasVilas.Moradora(PRACA, Optional.empty(), ela)).lugar().isEmpty());
	}

	@Test
	void osNumerosFazemSentido() {
		final CasaRegras n = CasaRegras.N;
		assertTrue(n.perto() >= 24 && n.longe() > n.perto() && n.longe() < Presenca.PERTO, "ela aparece longe da mão e perto o bastante para ter corpo");
		assertTrue(n.umaDaOutra() > n.longe());
		assertTrue(n.chance() > 0 && n.chance() < 1);
		assertEquals(50, n.nivelDaCaptura(), "o teto dos galetos do mato");
		assertTrue(Trofeus.TODOS.contains(CasaDaMata.TROFEU), "o desenho dela existe no estandarte");
		assertFalse(n.biomas().isEmpty());
	}
}
