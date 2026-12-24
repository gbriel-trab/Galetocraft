package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.junit.jupiter.api.Test;

/** Onde a neve não assenta numa vila: na calçada, e só na altura do chão. */
class VarridaTest {
	/** Do mato ninguém varre: aqui a neve fica, e é bonita. */
	private static final Set<String> MATO = Set.of("minecraft:grass_block", "minecraft:dirt", "minecraft:podzol", "minecraft:moss_block");

	private static Set<String> calcada() throws IOException {
		final Set<String> r = new TreeSet<>();
		JsonParser.parseString(Files.readString(Path.of("build/resources/main/data/galetocraft/tags/block/calcada.json"))).getAsJsonObject().getAsJsonArray("values").forEach(v -> r.add(v.getAsString()));
		return r;
	}

	@Test
	void aRuaDeTodoEstiloEVarrida() throws IOException {
		final Set<String> varrido = calcada(), faltam = new TreeSet<>();
		final var ruas = CalcamentoTest.plantas();
		for (var rua : ruas.entrySet())
			for (StructureBlockInfo b : rua.getValue()) {
				final BlockPos p = b.pos();
				final BlockState e = b.state();
				final String nome = BuiltInRegistries.BLOCK.getKey(e.getBlock()).toString();
				if (p.getY() == 0 && p.getX() >= 2 && p.getX() <= 6 && !MATO.contains(nome) && Block.isFaceFull(e.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), Direction.UP) && !varrido.contains(nome))
					faltam.add(rua.getKey() + ": " + nome);
			}
		assertTrue(ruas.size() >= 44, "só " + ruas.size() + " ruas");
		assertEquals(Set.of(), faltam);
	}

	@Test
	void aRodaEOLadrilhoSaoVarridosEOMatoNao() throws IOException {
		final Set<String> varrido = calcada();
		assertTrue(varrido.containsAll(Set.of("galetocraft:ladrilho", "minecraft:packed_mud", "minecraft:red_terracotta")));
		assertTrue(varrido.stream().noneMatch(MATO::contains));
	}

	@Test
	void oTelhadoFicaComNeve() {
		final BoundingBox casa = new BoundingBox(0, 67, 0, 12, 86, 18); // o chão do lote é a quarta camada: 70
		assertTrue(Varrida.noChao(casa, false, new BlockPos(6, 71, 1)), "o caminho até a porta");
		assertTrue(Varrida.noChao(casa, false, new BlockPos(6, 72, 5)), "a varanda, um degrau acima");
		assertFalse(Varrida.noChao(casa, false, new BlockPos(6, 80, 9)), "o telhado");
		assertFalse(Varrida.noChao(casa, false, new BlockPos(13, 71, 1)), "o vizinho");
		assertTrue(Varrida.noChao(casa, true, new BlockPos(6, 94, 9)), "a rua sobe com o morro");
	}
}
