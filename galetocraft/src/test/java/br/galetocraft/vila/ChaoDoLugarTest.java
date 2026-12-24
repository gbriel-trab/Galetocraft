package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** O quintal do estilo que mora em mais de um chão, posto em cada um deles com o processador que está nos arquivos do jogo. */
class ChaoDoLugarTest {
	private static final Path CONJUNTOS = Path.of("build/resources/main/data/galetocraft/worldgen/template_pool/vila");
	/** O morro, no mundo de mentira: o primeiro bloco livre fica aqui; a planta é posta mais alta, como em ladeira. */
	private static final int TOPO = 70;
	private static final BlockPos CANTO = new BlockPos(100, 74, -300);

	private static ChaoDoLugar regra;

	@BeforeAll
	static void ler() throws IOException {
		ConferirVilasTest.ligarEtiquetas();
		final List<ChaoDoLugar> achadas = new ArrayList<>();
		try (Stream<Path> l = Files.walk(CONJUNTOS)) {
			for (Path a : l.filter(f -> f.toString().endsWith(".json")).toList())
				for (JsonElement e : JsonParser.parseString(Files.readString(a)).getAsJsonObject().getAsJsonArray("elements")) {
					final JsonObject peca = e.getAsJsonObject().getAsJsonObject("element");
					for (JsonElement p : peca.getAsJsonObject("processors").getAsJsonArray("processors"))
						if (StructureProcessorType.SINGLE_CODEC.parse(JsonOps.INSTANCE, p).getOrThrow() instanceof ChaoDoLugar c) {
							assertEquals("rigid", peca.get("projection").getAsString(), "a rua tem o chão dela: " + a);
							achadas.add(c);
						}
				}
		}
		assertTrue(achadas.size() > 20, "lote, praça e quintal do sertão pedem o chão do lugar: " + achadas.size());
		regra = achadas.getFirst();
	}

	/** Um mundo de uma capa só, que não deixa ninguém olhar fora do pedaço que está nascendo. */
	private static ServerLevelAccessor mundo(BlockState capa, BoundingBox caixa) {
		return (ServerLevelAccessor) Proxy.newProxyInstance(ChaoDoLugarTest.class.getClassLoader(), new Class<?>[] { ServerLevelAccessor.class }, (eu, oQue, com) -> switch (oQue.getName()) {
			case "getHeight" -> {
				assertEquals(Heightmap.Types.WORLD_SURFACE_WG, com[0], "enquanto o mundo nasce, a altura que vale é a de antes das construções");
				assertTrue(caixa.minX() <= (int) com[1] && (int) com[1] <= caixa.maxX() && caixa.minZ() <= (int) com[2] && (int) com[2] <= caixa.maxZ(), "olhou fora do pedaço que está nascendo");
				yield TOPO;
			}
			case "getBlockState" -> {
				final BlockPos p = (BlockPos) com[0];
				yield p.getY() >= TOPO ? Blocks.AIR.defaultBlockState() : p.getY() == TOPO - 1 ? capa : Blocks.STONE.defaultBlockState();
			}
			default -> throw new AssertionError("não era para perguntar " + oQue);
		});
	}

	private static List<Block> por(Block capa, BoundingBox caixa, Block... planta) {
		final List<StructureBlockInfo> l = new ArrayList<>();
		for (int i = 0; i < planta.length; i++)
			l.add(new StructureBlockInfo(new BlockPos(i, 3, 0), planta[i].defaultBlockState(), null));
		final StructurePlaceSettings como = new StructurePlaceSettings().setBoundingBox(caixa).addProcessor(regra);
		return StructureTemplate.processBlockInfos(mundo(capa.defaultBlockState(), caixa), CANTO, CANTO, como, l).stream().map(b -> b.state().getBlock()).toList();
	}

	private static final BoundingBox TUDO = new BoundingBox(96, 0, -304, 111, 300, -289);

	@Test
	void oQuintalTemOChaoDeCadaLugar() {
		for (Block chao : List.of(Blocks.SAND, Blocks.RED_SAND, Blocks.GRASS_BLOCK, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.COARSE_DIRT))
			assertEquals(List.of(chao, Blocks.PACKED_MUD, chao), por(chao, TUDO, Blocks.COARSE_DIRT, Blocks.PACKED_MUD, Blocks.COARSE_DIRT));
	}

	@Test
	void aguaECopaNaoViramChao() {
		for (Block outro : List.of(Blocks.WATER, Blocks.ACACIA_LEAVES, Blocks.AIR, Blocks.STONE_BRICKS))
			assertEquals(List.of(Blocks.COARSE_DIRT), por(outro, TUDO, Blocks.COARSE_DIRT));
	}

	@Test
	void oQueEDeOutroPedacoEsperaAVez() {
		// só a primeira coluna está dentro: a outra nem é perguntada ao mundo, e fica para quando aquele pedaço nascer
		final BoundingBox beira = new BoundingBox(85, 0, -304, 100, 300, -289);
		assertEquals(List.of(Blocks.SAND, Blocks.COARSE_DIRT), por(Blocks.SAND, beira, Blocks.COARSE_DIRT, Blocks.COARSE_DIRT));
		assertFalse(beira.isInside(CANTO.offset(1, 3, 0)));
	}
}
