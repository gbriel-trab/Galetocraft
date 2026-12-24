package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import br.galetocraft.MinecraftLigado;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * No sertão o chão do quintal é o de cada lugar ({@link ChaoDoLugar}), e a planta tem de pegar em todos eles. No chão errado ela aparece ao
 * nascer e some quando alguém mexe do lado.
 */
@ExtendWith(MinecraftLigado.class)
class PlantasPegamTest {
	private static final Path PLANTAS = Path.of("build/resources/main/data/galetocraft/structure/vila/sertao");

	@BeforeAll
	static void ler() {
		ConferirVilasTest.ligarEtiquetas();
	}

	/** A peça de uma vila, com este chão no quintal. */
	private static LevelReader mundo(Map<BlockPos, BlockState> b, Block chao) {
		return (LevelReader) Proxy.newProxyInstance(PlantasPegamTest.class.getClassLoader(), new Class<?>[] { LevelReader.class }, (eu, oQue, com) -> switch (oQue.getName()) {
			case "getBlockState" -> {
				final BlockState s = b.getOrDefault(com[0], Blocks.AIR.defaultBlockState());
				yield s.is(Blocks.COARSE_DIRT) ? chao.defaultBlockState() : s;
			}
			case "getFluidState" -> b.getOrDefault(com[0], Blocks.AIR.defaultBlockState()).getFluidState();
			case "getRawBrightness" -> 12; // a lavoura pede claridade e o cogumelo, sombra: aqui os dois ficam bem
			default -> throw new AssertionError("não era para perguntar " + oQue);
		});
	}

	@Test
	void todaPlantaPegaEmQualquerQuintal() throws IOException {
		final Map<String, Integer> soltas = new TreeMap<>();
		int quantas = 0;
		try (Stream<Path> l = Files.walk(PLANTAS)) {
			for (Path f : l.filter(a -> a.toString().endsWith(".nbt")).toList()) {
				final CompoundTag planta = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap());
				final List<BlockState> paleta = planta.getListOrEmpty("palette").stream().map(t -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) t)).toList();
				final Map<BlockPos, BlockState> b = new HashMap<>();
				for (var t : planta.getListOrEmpty("blocks")) {
					final var q = ((CompoundTag) t).getListOrEmpty("pos");
					b.put(new BlockPos(q.getIntOr(0, 0), q.getIntOr(1, 0), q.getIntOr(2, 0)), paleta.get(((CompoundTag) t).getIntOr("state", 0)));
				}
				for (var e : b.entrySet())
					if (e.getValue().getBlock() instanceof VegetationBlock && b.containsKey(e.getKey().below())) {
						quantas++;
						for (Block chao : List.of(Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.GRASS_BLOCK))
							if (!e.getValue().canSurvive(mundo(b, chao), e.getKey()))
								soltas.merge(PLANTAS.relativize(f) + ", com quintal de " + chao + ": " + e.getValue().getBlock() + " sobre " + b.get(e.getKey().below()).getBlock(), 1, Integer::sum);
					}
			}
		}
		assertTrue(quantas > 500, "poucas plantas: " + quantas);
		assertEquals(Map.of(), soltas);
	}
}
