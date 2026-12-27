package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.registro.ModBlocos;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.junit.jupiter.api.Test;

/** A lista de desenhos da parede é uma só: no bloco, na arte, no item, no cortador de pedra e nas casas que os usam. */
class BarroPintadoTest {
	private static final Path RECURSOS = Path.of("build/resources/main"), ARTE = RECURSOS.resolve("assets/galetocraft"), DADOS = RECURSOS.resolve("data/galetocraft");
	private static final Set<String> DESENHOS = Arrays.stream(BarroPintado.Desenho.values()).map(BarroPintado.Desenho::getSerializedName).collect(Collectors.toCollection(TreeSet::new));

	private static JsonObject json(Path arquivo) throws IOException {
		return JsonParser.parseString(Files.readString(arquivo)).getAsJsonObject();
	}

	private static Set<String> nomes(Path pasta, String antes, String fim) throws IOException {
		try (Stream<Path> l = Files.list(pasta)) {
			return l.map(f -> f.getFileName().toString()).filter(n -> n.startsWith(antes) && n.endsWith(fim))
					.map(n -> n.substring(antes.length(), n.length() - fim.length())).collect(Collectors.toCollection(TreeSet::new));
		}
	}

	@Test
	void todoDesenhoTemArte() throws IOException {
		assertEquals(DESENHOS, nomes(ARTE.resolve("textures/block/barro"), "", ".png"));
		assertEquals(DESENHOS, nomes(ARTE.resolve("models/block/barro"), "", ".json"));
		for (String d : DESENHOS)
			assertEquals("galetocraft:block/barro/" + d, json(ARTE.resolve("models/block/barro/" + d + ".json")).getAsJsonObject("textures").get("side").getAsString());
		final JsonObject estados = json(ARTE.resolve("blockstates/barro_pintado.json")).getAsJsonObject("variants");
		assertEquals(DESENHOS.stream().map(d -> "desenho=" + d).collect(Collectors.toSet()), estados.keySet());
		final Set<String> doItem = new TreeSet<>();
		for (var caso : json(ARTE.resolve("items/barro_pintado.json")).getAsJsonObject("model").getAsJsonArray("cases")) {
			final String d = caso.getAsJsonObject().get("when").getAsString();
			doItem.add(d);
			assertEquals("galetocraft:block/barro/" + d, caso.getAsJsonObject().getAsJsonObject("model").get("model").getAsString());
			assertEquals("galetocraft:block/barro/" + d, estados.getAsJsonObject("desenho=" + d).get("model").getAsString());
		}
		assertEquals(DESENHOS, doItem);
	}

	/** O cortador faz cada um deles, e o que ele entrega é o mesmo item que o bloco dá quando alguém o escolhe na aba do criativo. */
	@Test
	void oCortadorFazTodos() throws IOException {
		assertEquals(DESENHOS, nomes(DADOS.resolve("recipe"), "barro_pintado_", ".json"));
		final var modos = net.minecraft.data.registries.VanillaRegistries.createLookup().createSerializationContext(JsonOps.INSTANCE);
		final Set<String> vieram = new TreeSet<>();
		for (ItemStack um : ((ModBlocos.ComDesenhos) BarroPintado.BARRO).desenhos()) {
			final String d = um.get(DataComponents.BLOCK_STATE).get(BarroPintado.DESENHO).getSerializedName();
			vieram.add(d);
			final var receita = (StonecutterRecipe) Recipe.CODEC.parse(modos, json(DADOS.resolve("recipe/barro_pintado_" + d + ".json"))).getOrThrow();
			final ItemStack feito = receita.assemble(null, null);
			assertTrue(ItemStack.isSameItemSameComponents(um, feito), d + ": " + feito.getComponentsPatch() + " e " + um.getComponentsPatch());
			assertEquals(1, feito.getCount());
			assertEquals(d, um.get(DataComponents.BLOCK_STATE).apply(BarroPintado.BARRO.defaultBlockState()).getValue(BarroPintado.DESENHO).getSerializedName());
		}
		assertEquals(DESENHOS, vieram);
	}

	/** Um desenho escrito errado nasceria calado, com a cara do primeiro da lista. */
	@Test
	void asCasasSoUsamDesenhoQueExiste() throws IOException {
		final Set<String> usados = new HashSet<>();
		final String nome = BuiltInRegistries.BLOCK.getKey(BarroPintado.BARRO).toString();
		try (Stream<Path> l = Files.walk(DADOS.resolve("structure"))) {
			for (Path f : l.filter(a -> a.toString().endsWith(".nbt")).toList())
				for (var b : NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()).getListOrEmpty("palette"))
					if (((CompoundTag) b).getStringOr("Name", "").equals(nome))
						usados.add(((CompoundTag) b).getCompoundOrEmpty("Properties").getStringOr("desenho", "nenhum em " + f.getFileName()));
		}
		assertTrue(DESENHOS.containsAll(usados), "desenhos que não existem: " + usados.stream().filter(d -> !DESENHOS.contains(d)).toList());
		assertTrue(usados.size() > 15, "a vila dos Kassena usa quase todos: " + new TreeSet<>(usados));
	}
}
