package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Vila no morro: nem casa pendurada no ar, nem casa enterrada no barranco. */
class AlicerceTest {
	@BeforeAll
	static void ligar() {
		ConferirVilasTest.ligarEtiquetas();
	}

	/** O que entra debaixo do lote quando há este vão, com este bloco no meio dele, e depois este chão. */
	private static List<Block> debaixo(int vao, Block noVao, Block chao) {
		return Alicerce.coluna(n -> (n < vao ? noVao : chao).defaultBlockState(), false, Blocks.GRASS_BLOCK::defaultBlockState).stream().map(BlockState::getBlock).toList();
	}

	@Test
	void ondeOMorroFogeATerraSobeAteACasa() {
		assertEquals(List.of(Blocks.DIRT, Blocks.DIRT, Blocks.DIRT, Blocks.STONE, Blocks.STONE, Blocks.STONE), debaixo(5, Blocks.AIR, Blocks.GRASS_BLOCK), "terra em cima, pedra mais fundo, e o capim enterrado vira terra");
		assertEquals(Collections.nCopies(5, Blocks.SANDSTONE), debaixo(5, Blocks.AIR, Blocks.SAND), "areia não segura nada: por baixo vai arenito");
		assertEquals(Collections.nCopies(5, Blocks.RED_SANDSTONE), debaixo(5, Blocks.AIR, Blocks.RED_SAND));
		assertEquals(Collections.nCopies(5, Blocks.ORANGE_TERRACOTTA), debaixo(5, Blocks.AIR, Blocks.ORANGE_TERRACOTTA));
		assertEquals(List.of(Blocks.DIRT, Blocks.DIRT, Blocks.DIRT, Blocks.STONE, Blocks.STONE), debaixo(5, Blocks.AIR, Blocks.STONE), "na pedra nua vai a terra do lugar");
	}

	@Test
	void aguaCapimECopaDeArvoreNaoSeguramCasa() {
		for (Block b : new Block[] { Blocks.WATER, Blocks.SHORT_GRASS, Blocks.OAK_LEAVES, Blocks.OAK_LOG })
			assertEquals(9, debaixo(9, b, Blocks.GRAVEL).size(), b.toString());
	}

	@Test
	void ondeJaHaChaoNadaMudaEGrotaFundaNaoSeEnche() {
		assertEquals(List.of(), debaixo(0, Blocks.AIR, Blocks.DIRT));
		assertEquals(63, debaixo(63, Blocks.AIR, Blocks.STONE).size());
		assertEquals(List.of(), debaixo(64, Blocks.AIR, Blocks.STONE));
		assertEquals(List.of(), Alicerce.coluna(n -> Blocks.VOID_AIR.defaultBlockState(), false, Blocks.GRASS_BLOCK::defaultBlockState), "nem o fim do mundo");
	}

	/** Em volta do lote a terra desce como um morro, e não num paredão reto: mansa na beira, íngreme embaixo. */
	@Test
	void emVoltaDoLoteAEncostaDesceAosPoucos() {
		final List<Alicerce.Lote> lotes = List.of(new Alicerce.Lote(new BoundingBox(0, 67, 0, 12, 86, 18), 70), new Alicerce.Lote(new BoundingBox(20, 77, 0, 30, 96, 18), 80));
		for (int z = 0; z <= 18; z++) {
			int antes = 70;
			for (int d = 1; d <= Alicerce.OMBRO; d++) {
				final int aqui = Alicerce.ombro(lotes, -d, z);
				assertTrue(aqui <= antes && antes - aqui <= 12, "a " + d + " da beira a terra está em " + aqui + ", e um passo antes em " + antes);
				antes = aqui;
			}
			assertTrue(antes < 45, "a doze blocos já desceu um barranco inteiro: " + antes);
			assertEquals(69, Alicerce.ombro(lotes, -1, z), "encostada no lote ela fica um degrau abaixo do quintal");
		}
		assertEquals(Integer.MIN_VALUE, Alicerce.ombro(lotes, -Alicerce.OMBRO - 1, 9), "mais longe o morro é como o mundo o fez");
		assertEquals(79, Alicerce.ombro(lotes, 19, 9), "entre dois lotes vale o mais alto");
		assertEquals(Blocks.GRASS_BLOCK, emCima(Blocks.GRASS_BLOCK), "em cima dela cresce o capim do lugar");
		assertEquals(Blocks.GRASS_BLOCK, emCima(Blocks.DIRT));
		assertEquals(Blocks.SAND, emCima(Blocks.SAND));
		assertEquals(Blocks.GRASS_BLOCK, emCima(Blocks.GRAVEL), "do fundo de um rio a encosta sai com a terra do lugar");
	}

	private static Block emCima(Block chao) {
		return Alicerce.coluna(n -> (n < 5 ? Blocks.AIR : chao).defaultBlockState(), true, Blocks.GRASS_BLOCK::defaultBlockState).getFirst().getBlock();
	}

	/** beard_thin só limpa uns cinco blocos acima do chão da casa: morro mais alto que isso passava por cima do telhado. */
	@Test
	void oMorroECortadoAteAAlturaDosTelhados() throws IOException {
		int quantas = 0;
		try (Stream<Path> l = Files.list(Path.of("build/resources/main/data/galetocraft/worldgen/structure"))) {
			for (Path a : l.toList()) {
				final var j = JsonParser.parseString(Files.readString(a)).getAsJsonObject();
				if (!j.get("type").getAsString().equals("minecraft:jigsaw")) {
					// as soltas são uma peça só e só nascem em chão quase plano: ali não há morro para cortar
					assertTrue(!j.has("ladeira") || j.get("ladeira").getAsInt() <= 10, a + ": ladeira demais para uma construção solta");
					continue;
				}
				assertEquals("beard_box", j.get("terrain_adaptation").getAsString(), a.toString());
				quantas++;
			}
		}
		assertTrue(quantas >= 18, "seis estilos de três tamanhos: " + quantas);
	}

	/** O alicerce tem de saber onde se pisa em cada peça: já nasceu um monte de terra ao lado da banca, porque ele a tomava por casa. */
	@Test
	void ondeSePisaECamadaEmCimaDoChao() throws IOException {
		final Path raiz = Path.of("src/main/resources/data/galetocraft/structure");
		int bancas = 0, casas = 0;
		try (Stream<Path> arquivos = Files.walk(raiz.resolve("vila"))) {
			for (Path a : arquivos.filter(p -> p.toString().endsWith(".nbt")).sorted().toList()) {
				final String planta = raiz.relativize(a).toString().replace('\\', '/').replace(".nbt", "");
				if (planta.contains("/rua"))
					continue;
				final CompoundTag peca = NbtIo.readCompressed(a, NbtAccounter.unlimitedHeap());
				final ListTag cores = peca.getListOrEmpty("palette");
				final OptionalInt pes = peca.getListOrEmpty("blocks").stream().map(CompoundTag.class::cast)
						.filter(b -> Set.of("galetocraft:banca", "galetocraft:capacho").contains(cores.getCompoundOrEmpty(b.getIntOr("state", 0)).getStringOr("Name", "")))
						.mapToInt(b -> b.getListOrEmpty("pos").getIntOr(1, 0)).min();
				if (pes.isEmpty())
					continue;
				final int chao = Nivel.camadaDoChao(planta);
				if (planta.contains("/banca/")) {
					assertEquals(pes.getAsInt() - 1, chao, planta);
					bancas++;
				} else {
					assertTrue(chao < pes.getAsInt(), planta + ": pisa-se em " + chao + ", e a porta está em " + pes.getAsInt()); // há casa em cima de um degrau
					casas++;
				}
			}
		}
		assertTrue(bancas > 100 && casas > 300, bancas + " bancas e " + casas + " casas conferidas");
	}
}
