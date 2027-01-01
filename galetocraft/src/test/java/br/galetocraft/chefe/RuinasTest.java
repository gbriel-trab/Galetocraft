package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.chefe.RuinasRegras.Ruina;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.itens.Numeros;
import br.galetocraft.rinha.Trofeus;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Ô de casa!: as quatro ruínas, quem atende em cada luta, o que se guarda e onde se procura o terreiro. */
@ExtendWith(MinecraftLigado.class)
class RuinasTest {
	private static final RuinasRegras N = RuinasRegras.N;

	@Test
	void saoQuatroRuinasDoProprioMinecraftCadaUmaComOSeuDono() {
		assertEquals(List.of("templo", "mansao", "navio", "torre"), List.copyOf(N.ruinas().keySet()));
		assertEquals(List.of("cocorak", "esporoco", "cocorrego", "cocorion"), N.ruinas().values().stream().map(Ruina::dono).toList());
		assertEquals(5, N.lutas());
		assertEquals(2, Numeros.COMIDAS, "só duas comidas na visita inteira");
		for (Ruina r : N.ruinas().values()) {
			assertEquals(3, r.vigor(), "o dono tem o Vigor de três galetos");
			assertEquals("Mítico", DadosGaletocraft.get().especie(r.dono()).raridade(), r.dono());
			assertTrue(Trofeus.TODOS.contains(r.trofeu()), r.trofeu());
			assertTrue(Files.exists(Path.of("build/resources/main/assets/galetocraft/blockstates/" + r.premio() + ".json")), r.premio());
			assertTrue(Files.exists(Path.of("build/resources/main/assets/galetocraft/textures/gui/ruina/" + r.id() + ".png")), r.id());
			assertEquals(r, N.naConstrucao(r.construcao()));
		}
		assertNull(N.naConstrucao("minecraft:igloo"));
	}

	@Test
	void osMoradoresSaoCaipirasERacudosEMudamACadaCincoDias() {
		assertEquals(22, RuinasRegras.gente().size());
		final List<String> hoje = N.moradores(42, 7, 10);
		assertEquals(8, hoje.size(), "dois para cada uma das quatro primeiras lutas");
		assertEquals(8, new HashSet<>(hoje).size(), "ninguém se repete");
		assertTrue(hoje.stream().map(DadosGaletocraft.get()::especie).allMatch(e -> Regras.caipira(e.raridade()) || e.raridade().equals("Raro")));
		for (long dia = 10; dia < 15; dia++)
			assertEquals(hoje, N.moradores(42, 7, dia), "dia " + dia);
		assertNotEquals(hoje, N.moradores(42, 7, 15), "no sexto dia são outros");
		assertNotEquals(hoje, N.moradores(42, 8, 10), "em outra ruína também");
		assertNotEquals(hoje, N.moradores(43, 7, 10), "e em outro mundo");
		assertEquals(22, IntStream.range(0, 60).mapToObj(d -> N.moradores(1, 2, d)).flatMap(List::stream).distinct().count(), "com o tempo todos passam por ali");
	}

	@Test
	void emCadaLutaHaDoisParaEscolherENaUltimaSoODono() {
		final Ruina templo = N.ruinas().get("templo");
		final List<String> moram = N.moradores(42, 7, 10);
		for (int passo = 0; passo < 4; passo++) {
			assertFalse(N.doDono(passo));
			assertEquals(moram.subList(2 * passo, 2 * passo + 2), N.atendem(templo, passo, moram));
		}
		assertTrue(N.doDono(4));
		assertEquals(List.of("cocorak"), N.atendem(templo, 4, moram));
	}

	@Test
	void oNivelSegueOTimeDeQuemVai() {
		assertEquals(50, RuinasRegras.media(List.of(40, 50, 60)));
		assertEquals(34, RuinasRegras.media(List.of(33, 34)));
		assertEquals(1, RuinasRegras.media(List.of()));
		final Ruina templo = N.ruinas().get("templo");
		assertEquals(35, N.nivel(templo, 0, 50));
		assertEquals(43, N.nivel(templo, 4, 50));
		assertEquals(1, N.nivel(templo, 0, 1), "nunca abaixo do 1");
	}

	@Test
	void oTerreiroSeProcuraDaPortaParaFora() {
		final BoundingBox caixa = new BoundingBox(100, 60, 200, 120, 80, 220);
		final BlockPos porta = new BlockPos(110, 70, 192);
		final List<Ruinas.Canto> l = Ruinas.emVolta(caixa, porta, N.aneis());
		assertTrue(l.getFirst().onde().distSqr(porta) < 5 * 5, "começa diante da porta: " + l.getFirst());
		double antes = -1;
		for (Ruinas.Canto c : l) {
			assertTrue(c.nota() >= antes, "do melhor para o pior");
			antes = c.nota();
			assertTrue(fora(caixa, c.onde()) >= N.daParede(), c + " está a " + fora(caixa, c.onde()));
		}
		final List<BlockPos> onde = l.stream().map(Ruinas.Canto::onde).toList();
		assertTrue(onde.stream().anyMatch(p -> p.getZ() > 220) && onde.stream().anyMatch(p -> p.getX() < 100) && onde.stream().anyMatch(p -> p.getX() > 120), "e dá a volta inteira");
		final int longe = IntStream.range(0, l.size()).filter(i -> fora(caixa, onde.get(i)) >= 23).findFirst().orElseThrow(),
				colado = IntStream.range(0, l.size()).filter(i -> fora(caixa, onde.get(i)) <= 8 && onde.get(i).getX() < 100).findFirst().orElseThrow();
		assertTrue(colado < longe, "antes de se afastar da parede, olha o lado dela");
	}

	private static int fora(BoundingBox caixa, BlockPos p) {
		return Math.max(Math.max(caixa.minX() - p.getX(), p.getX() - caixa.maxX()), Math.max(caixa.minZ() - p.getZ(), p.getZ() - caixa.maxZ()));
	}

	@Test
	void semPortaOTerreiroEDoLadoDeQuemChega() {
		final BoundingBox caixa = new BoundingBox(0, 60, 0, 15, 90, 15);
		final BlockPos meio = caixa.getCenter();
		for (Vec3 deOnde : List.of(new Vec3(80, 64, 8), new Vec3(-70, 64, 10), new Vec3(9, 64, 75), new Vec3(5, 64, -66), new Vec3(50, 64, 50))) {
			final BlockPos p = Ruinas.porOnde(caixa, meio, 8, deOnde);
			assertEquals(8, fora(caixa, p), 1, deOnde + " → " + p);
			assertTrue((p.getX() - 8) * (deOnde.x - 8) + (p.getZ() - 8) * (deOnde.z - 8) > 0, "do mesmo lado: " + deOnde + " → " + p);
		}
		assertEquals(meio, Ruinas.porOnde(caixa, meio, 8, null), "sem ninguém, tanto faz o lado");
		assertEquals(meio, Ruinas.porOnde(caixa, meio, 8, new Vec3(8.1, 120, 7)), "e quem já está em cima também não escolhe um");
		final BlockPos porta = new BlockPos(7, 64, -8);
		assertEquals(porta, Ruinas.porOnde(caixa, porta, 8, new Vec3(80, 64, 8)), "com porta, é diante dela, venha de onde vier");
	}

	@Test
	void oQueSeGuardaVoltaIgualEOVelhoAbre() {
		final UUID um = UUID.randomUUID(), dois = UUID.randomUUID();
		final Ruinas.Visita v = new Ruinas.Visita(77L, 12, 3, List.of(um, dois), Map.of(um, 0, dois, 41), List.of("broa_de_fuba"));
		final Ruinas.Livro cheio = new Ruinas.Livro(List.of(77L, -5L), List.of("templo"), 12, Map.of("77", 3), Optional.of(v));
		assertEquals(cheio, volta(Ruinas.Livro.CODEC, cheio));
		assertEquals(Ruinas.Livro.VAZIO, Ruinas.Livro.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow());
		final Ruinas.Lugar l = new Ruinas.Lugar(-5, "navio", new BoundingBox(1, 2, 3, 4, 5, 6), new BlockPos(9, 8, 7), Optional.empty());
		assertEquals(l, volta(Ruinas.Lugar.CODEC, l));
		final JsonObject velho = Ruinas.Lugar.CODEC.encodeStart(JsonOps.INSTANCE, l).getOrThrow().getAsJsonObject();
		velho.remove("jeito");
		assertNotEquals(l.jeito(), Ruinas.Lugar.CODEC.parse(JsonOps.INSTANCE, velho).getOrThrow().jeito(), "o de um mundo antigo se escolhe de novo");
		assertEquals(3, cheio.pagos(77, 12));
		assertEquals(0, cheio.pagos(77, 13), "no dia seguinte dá XP de novo");
		assertEquals(0, cheio.pagos(-5, 12), "em outra ruína também");
		final Ruinas.Livro depois = cheio.pagou(77, 12, 2).pagou(-5, 12, 1);
		assertEquals(3, depois.pagos(77, 12), "quem volta ao começo no mesmo dia não perde a conta");
		assertEquals(1, depois.pagos(-5, 12));
		assertEquals(Map.of("77", 1), cheio.pagou(77, 13, 1).hoje(), "os dias velhos se esquecem");
	}

	private static <T> T volta(Codec<T> codec, T valor) {
		return codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, valor).getOrThrow()).getOrThrow();
	}
}
