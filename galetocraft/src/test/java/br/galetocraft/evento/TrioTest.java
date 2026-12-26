package br.galetocraft.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.mundo.Calendario;
import br.galetocraft.rinha.Plano;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** "Sumiu o milho!": o que cada vila guarda, os planos em rodízio e o rastro que dá para seguir. */
@ExtendWith(MinecraftLigado.class)
class TrioTest {
	private static final List<String> DE_SEMPRE = List.of("fazenda", "praia", "rio", "colonia", "sertao", "serra");

	@Test
	void todaVilaTemUmCeleiro() {
		final Set<Integer> cores = new HashSet<>();
		final List<String> estilos = Stream.concat(DE_SEMPRE.stream(), Povos.todos().stream().map(PovoDoMundo::id)).toList();
		for (String e : estilos) {
			final TrioRegras.Celeiro c = TrioRegras.N.celeiros().get(e);
			assertTrue(c != null, "trio.json não diz o que guarda o celeiro de " + e);
			cores.add(c.cor());
			assertTrue(BuiltInRegistries.ITEM.containsKey(GaletocraftMod.id(TrioRegras.N.prato(e))), e + " agradece com um prato que não existe: " + TrioRegras.N.prato(e));
			for (Textos.Lingua l : List.of(Textos.Lingua.PT, Textos.Lingua.EN))
				assertTrue(Textos.em(l, "trio.grao." + e).contains(" "), e + ": o nome do grão vai com o artigo");
		}
		assertEquals(estilos.size(), TrioRegras.N.celeiros().size(), "sobra celeiro em trio.json");
		assertTrue(cores.size() > estilos.size() / 2, "os grãos têm quase todos a mesma cor");
	}

	@Test
	void cadaPlanoTemNomeRegraDesenhoETresFrases() {
		for (Plano p : Plano.values()) {
			for (Textos.Lingua l : List.of(Textos.Lingua.PT, Textos.Lingua.EN))
				for (String s : List.of("", ".regra", ".1", ".2", ".3"))
					assertTrue(l.textos().containsKey("galetocraft.trio.plano." + p.id() + s), l + " " + p.id() + s);
			assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/galetocraft/textures/gui/trio/" + p.id() + ".png")), "falta o desenho de " + p.id());
		}
		for (String quem : CenaDoTrio.CARAS)
			assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/galetocraft/gente/povos/" + quem.substring(5) + ".geo.json")), quem);
	}

	@Test
	void oPlanoNuncaSeRepeteEmSeguidaETodosTemVez() {
		final int n = Plano.values().length;
		for (long semente = 1; semente < 60; semente++) {
			int antes = -1;
			final Set<Integer> vistos = new HashSet<>();
			for (int vez = 0; vez < 5 * n; vez++) {
				final int k = Calendario.rodizio(vez, semente, "trio", n);
				assertNotEquals(antes, k, "semente " + semente + ", vez " + vez);
				antes = k;
				if (vez < n)
					vistos.add(k);
			}
			assertEquals(n, vistos.size(), "em oito vezes, os oito planos");
		}
	}

	@Test
	void oRastroSaiDaPorteiraEDaParaSeguir() {
		final BlockPos beira = new BlockPos(100, 64, -40);
		for (long semente = 0; semente < 200; semente++) {
			final RandomSource rnd = RandomSource.create(semente);
			final double giro = Math.toRadians(-52 + rnd.nextInt(105)), longe = 58 + rnd.nextInt(31);
			final BlockPos fim = beira.offset((int) Math.round(Math.sin(giro) * longe), 0, (int) Math.round(Math.cos(giro) * longe));
			final List<Vec3> l = Trilha.tracar(beira, Direction.SOUTH, fim, rnd, (x, z) -> 0);
			assertTrue(l.getFirst().distanceTo(Vec3.atBottomCenterOf(beira)) < 0.01);
			assertTrue(l.getLast().distanceTo(Vec3.atBottomCenterOf(fim)) < 0.01);
			for (int i = 1; i < l.size(); i++)
				assertTrue(l.get(i).distanceTo(l.get(i - 1)) < Trilha.PASSO * 1.8, "semente " + semente + ": um buraco de " + l.get(i).distanceTo(l.get(i - 1)) + " blocos no rastro");
			assertTrue(l.get(2).z > beira.getZ() + 2, "ele começa para fora da vila");
			assertTrue(l.size() <= 128, "cabe no pacote");
			final double anda = Trilha.comprimento(l);
			assertTrue(anda >= longe - 1 && anda < longe * 1.45, "semente " + semente + ": " + anda + " blocos para " + longe);
		}
	}

	@Test
	void entreOsDesenhosEleEscolheOQueCruzaMenosAgua() {
		final BlockPos beira = BlockPos.ZERO, fim = new BlockPos(0, 0, 80);
		double comLago = 0, semOlhar = 0;
		for (long semente = 0; semente < 60; semente++) {
			final java.util.function.ToDoubleBiFunction<Double, Double> lago = (x, z) -> Math.hypot(x - 5, z - 40) < 7 ? 1 : 0;
			comLago += Trilha.custo(Trilha.tracar(beira, Direction.SOUTH, fim, RandomSource.create(semente), lago), lago);
			semOlhar += Trilha.custo(Trilha.tracar(beira, Direction.SOUTH, fim, RandomSource.create(semente), (x, z) -> 0), lago);
		}
		assertTrue(comLago < semOlhar * 0.4, comLago / 60 + " contra " + semOlhar / 60);
	}

	@Test
	void osTresDelesVemNoNivelDeQuemLutaENaFantasiaSaoDaMesmaEspecie() {
		final List<Especie> seus = Stream.of("cocorak", "vagalo", "sirenoco").map(DadosGaletocraft.get()::especie).toList();
		for (Plano p : EnumSet.allOf(Plano.class)) {
			final List<Guardado> time = TrioRegras.N.time(p, seus, 37, RandomSource.create(5));
			assertEquals(p == Plano.FANTASIA ? List.of("cocorak", "vagalo", "sirenoco") : TrioRegras.N.galetos(), time.stream().map(Guardado::especie).toList());
			time.forEach(g -> assertEquals(37, g.individuo().nivel()));
		}
		assertEquals(3, new ArrayList<>(TrioRegras.N.galetos()).size());
	}
}
