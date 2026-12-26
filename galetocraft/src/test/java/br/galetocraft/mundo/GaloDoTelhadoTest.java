package br.galetocraft.mundo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.mundo.GaloDoTelhadoRegras.Apoio;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import org.junit.jupiter.api.Test;

/** O galo do telhado: em que ele se apoia, que Mestre escolhe, para que lado fica, como procura e como para de girar. */
class GaloDoTelhadoTest {
	private static final BlockPos CASA = new BlockPos(100, 70, -40);

	private static BlockPos a(int dx, int dz) {
		return CASA.offset(dx, 0, dz);
	}

	// ---------------------------------------------------------------- o rumo

	@Test
	void oRumoDosOitoLados() {
		final int[][] lados = { { 0, -50 }, { 50, -50 }, { 50, 0 }, { 50, 50 }, { 0, 50 }, { -50, 50 }, { -50, 0 }, { -50, -50 } };
		for (int i = 0; i < 8; i++)
			assertEquals(i * 45f, GaloDoTelhadoRegras.rumo(CASA, a(lados[i][0], lados[i][1])), 0.01f, "lado " + i);
		assertNull(GaloDoTelhadoRegras.rumo(CASA, CASA.atY(0)), "no próprio lugar não há rumo, seja qual for a altura");
	}

	// ---------------------------------------------------------------- a escolha

	private static final Set<String> TODOS = Set.copyOf(Plumas.MESTRES);

	@Test
	void oToqueRodaNaOrdemDoEstandarteSoEntreOsQueFaltam() {
		final Map<String, BlockPos> achados = Map.of("braseiro", a(900, 0), "mare", a(10, 0), "verdejar", a(0, 20), "cascalho", a(5, 5),
				"ventania", a(70, 0), "faisca", a(80, 0), "terreiro", a(90, 0));
		final Set<String> faltam = Set.of("mare", "cascalho", "terreiro");
		final List<String> roda = new ArrayList<>();
		String m = "mare";
		for (int i = 0; i < 4; i++)
			roda.add(m = GaloDoTelhadoRegras.proximo(faltam, m, achados, true).orElseThrow());
		assertEquals(List.of("cascalho", "terreiro", "mare", "cascalho"), roda);
		assertEquals(Optional.of("mare"), GaloDoTelhadoRegras.proximo(Set.of("mare"), "mare", achados, true), "só falta um: volta a ele");
		assertEquals(Optional.of(""), GaloDoTelhadoRegras.proximo(Set.of(), "mare", achados, true), "não falta ninguém");
	}

	@Test
	void quemNaoTemLugarPorPertoEPuladoSoDepoisDaProcura() {
		final Map<String, BlockPos> achados = Map.of("mare", a(10, 0), "cascalho", a(50, 0));
		assertEquals(Optional.empty(), GaloDoTelhadoRegras.proximo(TODOS, "mare", achados, false), "Verdejar vem antes: espera a procura");
		assertEquals(Optional.of("cascalho"), GaloDoTelhadoRegras.proximo(TODOS, "mare", achados, true));
		assertEquals(Optional.of(""), GaloDoTelhadoRegras.proximo(TODOS, "", Map.of(), true), "nada por perto");
	}

	@Test
	void sozinhoEscolheOMaisPertoQueFalta() {
		final Map<String, BlockPos> achados = Map.of("braseiro", a(300, 0), "mare", a(-20, 5), "verdejar", a(0, 40), "terreiro", a(0, 0));
		assertEquals(Optional.of("mare"), GaloDoTelhadoRegras.maisPerto(TODOS, CASA, achados, false));
		assertEquals(Optional.of("verdejar"), GaloDoTelhadoRegras.maisPerto(Set.of("braseiro", "verdejar", "terreiro"), CASA, achados, true));
		// o que é aqui mesmo só vale quando não há outro
		assertEquals(Optional.empty(), GaloDoTelhadoRegras.maisPerto(Set.of("terreiro", "faisca"), CASA, achados, false));
		assertEquals(Optional.of("terreiro"), GaloDoTelhadoRegras.maisPerto(Set.of("terreiro", "faisca"), CASA, achados, true));
		assertEquals(Optional.of(""), GaloDoTelhadoRegras.maisPerto(Set.of("faisca"), CASA, achados, true));
	}

	@Test
	void todoMestreTemOLugarEscritoSemONomeDele() {
		for (Textos.Lingua l : Textos.Lingua.values())
			for (String m : Plumas.MESTRES) {
				final String lugar = l.textos().get("galetocraft.galo_do_telhado.lugar." + m);
				assertTrue(lugar != null && !lugar.isBlank(), m);
				assertFalse(lugar.contains(Aprendizado.get().mestre(m).curto(l)), m + ": " + lugar);
			}
	}

	// ---------------------------------------------------------------- a procura

	private static Map<String, BlockPos> procurar(BuscaDeLugares<Character> b) {
		while (!b.acabou())
			b.andar();
		return b.achados();
	}

	@Test
	void achaOMaisPertoDeCadaUm() {
		// deserto a leste de 600, rio numa faixa ao norte, floresta aqui
		final BuscaDeLugares<Character> b = new BuscaDeLugares<>(CASA.getX(), CASA.getZ(), 3000,
				Map.of("braseiro", Set.of('d'), "mare", Set.of('r'), "verdejar", Set.of('f')), (x, z) -> x > 600 ? 'd' : z < -240 && z > -270 ? 'r' : 'f');
		final Map<String, BlockPos> r = procurar(b);
		assertEquals(List.of("verdejar", "mare", "braseiro"), List.copyOf(r.keySet()), "do perto para o longe");
		assertEquals(CASA.atY(0), r.get("verdejar"));
		assertEquals(0, Mth.wrapDegrees(GaloDoTelhadoRegras.rumo(CASA, r.get("mare"))), 25);
		assertEquals(90, GaloDoTelhadoRegras.rumo(CASA, r.get("braseiro")), 15);
		assertTrue(r.get("braseiro").getX() > 600 && r.get("braseiro").getX() < 640, "a beira do deserto, não o meio: " + r);
	}

	@Test
	void oQueNaoExisteNesteMundoNemEProcurado() {
		final int[] olhou = { 0 };
		final BuscaDeLugares<Character> b = new BuscaDeLugares<>(0, 0, 6400, Map.of("braseiro", Set.of(), "verdejar", Set.of('f')), (x, z) -> {
			olhou[0]++;
			return 'f';
		});
		assertEquals(Set.of("verdejar"), procurar(b).keySet());
		assertEquals(1, olhou[0]);
	}

	@Test
	void aProcuraTemFimEFicaDentroDoRaio() {
		final int raio = GaloDoTelhadoRegras.N.raio();
		final int[] olhou = { 0 };
		final BuscaDeLugares<Character> b = new BuscaDeLugares<>(0, 0, raio, Map.of("braseiro", Set.of('d')), (x, z) -> {
			olhou[0]++;
			assertTrue(Math.hypot(x, z) <= raio + 1);
			return 'f';
		});
		assertTrue(procurar(b).isEmpty());
		assertTrue(olhou[0] > 20_000 && olhou[0] < 60_000, "pontos: " + olhou[0]);
	}

	/** Os Donos do Pedaço: nenhum perto do começo do mundo, e nenhum colado no outro, mesmo gostando do mesmo lugar. */
	@Test
	void osDonosFicamLongeDaquiEUmDoOutro() {
		final BuscaDeLugares<Character> b = new BuscaDeLugares<>(500, -200, 300, 10_000, 250, 0, Map.of("a", Set.of('f'), "b", Set.of('f'), "c", Set.of('f', 'd'), "d", Set.of('d')),
				(x, z) -> x > 2000 ? 'd' : 'f');
		final Map<String, BlockPos> r = procurar(b);
		assertEquals(Set.of("a", "b", "c", "d"), r.keySet());
		for (Map.Entry<String, BlockPos> e : r.entrySet()) {
			assertTrue(Math.hypot(e.getValue().getX() - 500, e.getValue().getZ() + 200) >= 299, "" + e);
			for (Map.Entry<String, BlockPos> o : r.entrySet())
				assertTrue(o == e || o.getKey().equals(e.getKey()) || Math.hypot(e.getValue().getX() - o.getValue().getX(), e.getValue().getZ() - o.getValue().getZ()) >= 250, e + " e " + o);
		}
	}

	/** Uma nesga de deserto à beira da floresta não serve a quem precisa de chão em volta: vale o deserto grande, mais longe. */
	@Test
	void quemPrecisaDeChaoNaoMoraNumaNesga() {
		final BuscaDeLugares.Mapa<Character> mapa = (x, z) -> x > 100 && x < 120 || x > 900 ? 'd' : 'f';
		assertTrue(procurar(new BuscaDeLugares<>(0, 0, 0, 3000, 0, 0, Map.of("a", Set.of('d')), mapa)).get("a").getX() < 120);
		assertTrue(procurar(new BuscaDeLugares<>(0, 0, 0, 3000, 0, 24, Map.of("a", Set.of('d')), mapa)).get("a").getX() > 900);
	}

	/** Nos biomas do Minecraft: em cada mundo há lugar para os seis Donos, e o chão em volta é do bioma deles. */
	@Test
	void osSeisDonosTemChaoNoMundoDeVerdade() {
		final br.galetocraft.chefe.DonosRegras n = br.galetocraft.chefe.DonosRegras.N;
		final Map<String, List<String>> lugares = new java.util.HashMap<>();
		n.donos().values().forEach(d -> lugares.put(d.especie(), d.biomas()));
		for (long semente : new long[] { 1, 2026, -77 }) {
			final MundoDeVerdade m = new MundoDeVerdade(semente);
			final Map<String, BlockPos> r = m.procurar(m.comeco(), n.longeDoComeco(), n.raio(), n.longeUmDoOutro(), n.folga(), lugares);
			assertEquals(lugares.keySet(), r.keySet(), "semente " + semente);
			r.forEach((id, onde) -> assertTrue(m.parte(onde, 33, lugares.get(id)) >= 0.65, "semente " + semente + ", " + id + " em " + onde));
		}
	}

	// ---------------------------------------------------------------- o apoio

	private static Apoio em(BlockState b) {
		return GaloDoTelhadoRegras.apoio(b.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
	}

	@Test
	void ondeEleSeApoia() {
		for (Block b : List.of(Blocks.OAK_PLANKS, Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.GLASS, Blocks.OAK_LEAVES, Blocks.DIRT_PATH))
			assertEquals(Apoio.CHEIO, em(b.defaultBlockState()), b.toString());
		final BlockState laje = Blocks.OAK_SLAB.defaultBlockState();
		assertEquals(Apoio.BAIXO, em(laje.setValue(SlabBlock.TYPE, SlabType.BOTTOM)));
		assertEquals(Apoio.CHEIO, em(laje.setValue(SlabBlock.TYPE, SlabType.TOP)));
		for (BlockState e : Blocks.OAK_STAIRS.getStateDefinition().getPossibleStates())
			assertEquals(e.getValue(StairBlock.HALF) == Half.TOP ? Apoio.CHEIO : Apoio.DEGRAU, em(e), e.toString());
		assertEquals(StairsShape.values().length, 5, "todos os cantos de escada entraram na conta");
		for (Block b : List.of(Blocks.AIR, Blocks.WATER, Blocks.SHORT_GRASS, Blocks.OAK_PRESSURE_PLATE, Blocks.OAK_TRAPDOOR, Blocks.CAULDRON, Blocks.TORCH, Blocks.LADDER))
			assertNull(em(b.defaultBlockState()), b.toString());
	}

	// ---------------------------------------------------------------- o giro

	/** Gira solto e depois se ajeita. Devolve em quantos ticks ficou no rumo de vez. */
	private static int parar(GiroDoGalo g, float rumo, double vento, long comeco) {
		for (int i = 0; i < GaloDoTelhadoRegras.N.ticksGirando(); i++)
			g.tick(true, null, vento, comeco + i);
		int fora = 0;
		for (int i = 0; i < 400; i++) {
			g.tick(false, rumo, vento, comeco + 30 + i);
			if (Math.abs(Mth.wrapDegrees(g.angulo(1) - rumo)) > 5)
				fora = i + 1;
		}
		return fora;
	}

	@Test
	void giraEParaNoRumoDeOndeEstiver() {
		for (int de = 0; de < 360; de += 30)
			for (float rumo = 0; rumo < 360; rumo += 45) {
				final GiroDoGalo g = new GiroDoGalo();
				g.parar(de);
				final int ticks = parar(g, rumo, 0.8, de * 7L);
				assertTrue(g.angulo(1) - de > 360, "deu mais de uma volta");
				assertTrue(ticks > 20 && ticks < 160, "de " + de + " para " + rumo + ": " + ticks + " ticks");
			}
	}

	@Test
	void oVentoSoBalancaQuemAponta() {
		final GiroDoGalo g = new GiroDoGalo();
		g.parar(200);
		double menor = 360, maior = 0;
		for (int i = 0; i < 4000; i++) {
			g.tick(false, 200f, GaloDoTelhadoRegras.N.ventoTempestade(), i);
			menor = Math.min(menor, g.angulo(1));
			maior = Math.max(maior, g.angulo(1));
		}
		assertTrue(menor > 190 && maior < 210 && maior - menor > 2, menor + " a " + maior);
	}

	@Test
	void semRumoRodaMaisDepressaNaTempestade() {
		final double[] voltas = new double[3];
		final double[] ventos = { GaloDoTelhadoRegras.N.ventoBom(), GaloDoTelhadoRegras.N.ventoChuva(), GaloDoTelhadoRegras.N.ventoTempestade() };
		for (int v = 0; v < 3; v++) {
			final GiroDoGalo g = new GiroDoGalo();
			for (int i = 0; i < 1200; i++)
				g.tick(false, null, ventos[v], i);
			voltas[v] = g.angulo(1) / 360;
		}
		assertTrue(voltas[0] > 1 && voltas[1] > voltas[0] * 2 && voltas[2] > voltas[1] * 1.5, java.util.Arrays.toString(voltas));
	}
}
