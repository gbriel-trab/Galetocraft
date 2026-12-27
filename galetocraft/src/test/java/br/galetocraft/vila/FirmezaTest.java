package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import br.galetocraft.MinecraftLigado;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * A vila nasce sem ninguém perguntar se cada bloco para em pé: o lampião sem gancho e o cacto encostado na cerca aparecem, e caem quando alguém
 * mexe do lado (o cacto, até quando ele mesmo cresce). Aqui a pergunta é feita antes, em toda peça de todos os estilos. No sertão, e em quem
 * mais for assim, o chão do quintal é o de cada lugar ({@link ChaoDoLugar}), e tudo tem de parar em todos eles.
 */
@ExtendWith(MinecraftLigado.class)
class FirmezaTest {
	private static final Path PLANTAS = Path.of("build/resources/main/data/galetocraft/structure/vila"), CONJUNTOS = Path.of("build/resources/main/data/galetocraft/worldgen/template_pool/vila");

	@BeforeAll
	static void ler() {
		ConferirVilasTest.ligarEtiquetas();
	}

	/** A peça de uma vila, com este chão no quintal. */
	private static LevelReader mundo(Map<BlockPos, BlockState> b, Block chao) {
		return (LevelReader) Proxy.newProxyInstance(FirmezaTest.class.getClassLoader(), new Class<?>[] { LevelReader.class }, (eu, oQue, com) -> switch (oQue.getName()) {
			case "getBlockState" -> {
				final BlockState s = b.getOrDefault(com[0], Blocks.AIR.defaultBlockState());
				yield s.is(Blocks.COARSE_DIRT) ? chao.defaultBlockState() : s;
			}
			case "getFluidState" -> b.getOrDefault(com[0], Blocks.AIR.defaultBlockState()).getFluidState();
			case "getRawBrightness" -> 12; // a lavoura pede claridade e o cogumelo, sombra: aqui os dois ficam bem
			default -> {
				assertTrue(oQue.isDefault(), "não era para perguntar " + oQue);
				yield InvocationHandler.invokeDefault(eu, oQue, com);
			}
		});
	}

	/**
	 * O que só cai junto com o que o segura não está solto: o bolo com a mesa de andaime, a fruta com a folha, a torneira com a parede (que pode estar na
	 * peça vizinha). E a terra batida embaixo de um móvel vira terra, sem ninguém ver.
	 */
	private static boolean seguro(BlockState e, BlockState embaixo) {
		return e.getBlock() instanceof CakeBlock && embaixo.is(Blocks.SCAFFOLDING) || e.is(BlockTags.BUTTONS) || e.is(Blocks.TRIPWIRE_HOOK) || e.is(Blocks.DIRT_PATH);
	}

	/** Os estilos em que o chão do quintal é o do lugar: o mundo passa as peças deles pela troca de chão. */
	private static Set<String> comChaoDoLugar() throws IOException {
		final Set<String> r = new HashSet<>();
		try (Stream<Path> l = Files.walk(CONJUNTOS)) {
			for (Path f : l.filter(a -> a.toString().endsWith(".json")).toList())
				if (Files.readString(f).contains("galetocraft:chao_do_lugar"))
					r.add(CONJUNTOS.relativize(f).getName(0).toString());
		}
		return r;
	}

	@Test
	void nadaCaiQuandoAlguemMexeDoLado() throws IOException {
		final Set<String> doLugar = comChaoDoLugar();
		assertTrue(doLugar.contains("sertao"), "o sertão é assim: " + doLugar);
		final Map<String, Integer> soltos = new TreeMap<>();
		int quantos = 0;
		try (Stream<Path> l = Files.walk(PLANTAS)) {
			for (Path f : l.filter(a -> a.toString().endsWith(".nbt")).toList()) {
				final CompoundTag planta = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap());
				final List<BlockState> paleta = planta.getListOrEmpty("palette").stream().map(t -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) t)).toList();
				final Map<BlockPos, BlockState> b = new HashMap<>();
				for (var t : planta.getListOrEmpty("blocks")) {
					final var q = ((CompoundTag) t).getListOrEmpty("pos");
					b.put(new BlockPos(q.getIntOr(0, 0), q.getIntOr(1, 0), q.getIntOr(2, 0)), paleta.get(((CompoundTag) t).getIntOr("state", 0)));
				}
				for (Block chao : doLugar.contains(PLANTAS.relativize(f).getName(0).toString()) ? List.of(Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.GRASS_BLOCK) : List.of(Blocks.COARSE_DIRT)) {
					final LevelReader m = mundo(b, chao);
					for (BlockPos q : b.keySet()) {
						// embaixo da peça é o mundo: a camada de baixo de todas não tem o que perguntar
						if (!b.containsKey(q.below()))
							continue;
						quantos++;
						final BlockState e = m.getBlockState(q);
						if (seguro(e, m.getBlockState(q.below())))
							continue;
						if (!e.canSurvive(m, q) || e.getBlock() instanceof FallingBlock && FallingBlock.isFree(m.getBlockState(q.below())))
							soltos.merge(PLANTAS.relativize(f) + ", com quintal de " + chao + ": " + e.getBlock() + " sobre " + m.getBlockState(q.below()).getBlock() + ", debaixo de " + m.getBlockState(q.above()).getBlock(), 1, Integer::sum);
					}
				}
			}
		}
		assertTrue(quantos > 100_000, "poucos blocos: " + quantos);
		assertEquals(Map.of(), soltos);
	}
}
