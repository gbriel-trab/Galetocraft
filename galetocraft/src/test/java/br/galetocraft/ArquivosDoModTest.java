package br.galetocraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.Test;

/** Os arquivos como vão para o .jar, depois da montagem: o Minecraft perdoa um JSON torto, mas os outros programas não. */
class ArquivosDoModTest {
	private static final Path MONTADOS = Path.of("build/resources/main");

	@Test
	void todoJsonAbreSemPerdao() throws IOException {
		final List<String> tortos = new ArrayList<>();
		int quantos = 0;
		try (Stream<Path> arquivos = Files.walk(MONTADOS)) {
			for (Path a : arquivos.filter(a -> a.toString().endsWith(".json") || a.toString().endsWith(".mcmeta")).sorted().toList()) {
				quantos++;
				try {
					abrir(a);
				} catch (JsonParseException e) {
					tortos.add(MONTADOS.relativize(a) + ": " + e.getMessage());
				}
			}
		}
		assertEquals(List.of(), tortos);
		assertTrue(quantos > 350, "só " + quantos + " arquivos: a pasta é outra?");
	}

	@Test
	void aFichaDoModDizTudo() throws IOException {
		final JsonObject f = abrir(MONTADOS.resolve("fabric.mod.json"));
		assertTrue(f.get("version").getAsString().matches("\\d+\\.\\d+\\.\\d+.*"), "a versão entra na montagem");
		final String[] linguas = f.get("description").getAsString().split("\n\n");
		assertEquals(2, linguas.length, "a descrição em português e em inglês, uma embaixo da outra");
		assertTrue(linguas[0].contains("somos contra") && linguas[1].contains("we stand against it"), "o aviso vem nas duas");
	}

	/** O livro de receitas só mostra a receita que alguma conquista entrega; e o que ela faz precisa ter nome. */
	@Test
	void todaReceitaApareceNoLivro() throws IOException {
		final Path dados = MONTADOS.resolve("data/galetocraft");
		final JsonObject textos = abrir(MONTADOS.resolve("assets/galetocraft/lang/pt_br.json"));
		final Set<String> entregues = new TreeSet<>(), receitas = new TreeSet<>();
		try (Stream<Path> l = Files.walk(dados.resolve("advancement/recipes"))) {
			for (Path a : l.filter(f -> f.toString().endsWith(".json")).toList()) {
				final JsonObject c = abrir(a);
				final String id = c.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString();
				assertEquals(id, c.getAsJsonObject("criteria").getAsJsonObject("tem_a_receita").getAsJsonObject("conditions").get("recipe").getAsString(), a.toString());
				assertEquals(c.getAsJsonObject("criteria").keySet().stream().sorted().toList(),
						c.getAsJsonArray("requirements").get(0).getAsJsonArray().asList().stream().map(JsonElement::getAsString).sorted().toList(), a.toString());
				entregues.add(id);
			}
		}
		try (Stream<Path> l = Files.list(dados.resolve("recipe"))) {
			for (Path r : l.toList()) {
				receitas.add("galetocraft:" + r.getFileName().toString().replace(".json", ""));
				final String faz = abrir(r).getAsJsonObject("result").get("id").getAsString().replace(':', '.');
				if (faz.startsWith("galetocraft.")) // o que é do Minecraft (a cama de feno) tem o nome nos textos dele
					assertTrue(textos.has("item." + faz) || textos.has("block." + faz), faz + " não tem nome");
			}
		}
		assertEquals(receitas, entregues);
	}

	/** Espécie, bicho, item e bloco sem nome aparecem no jogo como "entity.galetocraft.fulano". */
	@Test
	void tudoTemNomeNasDuasLinguas() throws IOException {
		for (String lingua : List.of("pt_br", "en_us")) {
			final JsonObject textos = abrir(MONTADOS.resolve("assets/galetocraft/lang/" + lingua + ".json"));
			for (Especie e : DadosGaletocraft.get().especies())
				assertEquals(e.nome(), textos.has("entity.galetocraft." + e.id()) ? textos.get("entity.galetocraft." + e.id()).getAsString() : "sem nome", lingua + ": " + e.id());
			final List<String> semNome = new ArrayList<>();
			for (Registry<?> lista : List.of(BuiltInRegistries.ENTITY_TYPE, BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK))
				for (Identifier id : lista.keySet())
					if (id.getNamespace().equals("galetocraft")) {
						final Object coisa = lista.getValue(id);
						final String chave = coisa instanceof EntityType<?> t ? t.getDescriptionId() : coisa instanceof Item i ? i.getDescriptionId() : ((Block) coisa).getDescriptionId();
						if (chave.contains("galetocraft") && !chave.endsWith("_de_mentira") && !textos.has(chave)) // o prato de mentira é só dos testes
							semNome.add(chave);
					}
			assertEquals(List.of(), semNome, lingua);
		}
	}

	/** Sem o arquivo do item, ele aparece na mão e na aba do criativo como um quadrado roxo e preto. */
	@Test
	void todoBlocoTemDesenhoNaMao() throws IOException {
		final Path arte = MONTADOS.resolve("assets/galetocraft");
		final List<String> roxos = new ArrayList<>();
		try (Stream<Path> l = Files.list(arte.resolve("blockstates"))) {
			for (Path b : l.toList()) {
				final String nome = b.getFileName().toString();
				if (!nome.equals("pe_de_milho.json") && !Files.exists(arte.resolve("items").resolve(nome))) // o pé de milho só existe plantado
					roxos.add(nome);
			}
		}
		assertEquals(List.of(), roxos);
	}

	private static JsonObject abrir(Path a) throws IOException {
		try (Reader r = Files.newBufferedReader(a)) {
			final JsonReader leitor = new JsonReader(r);
			leitor.setStrictness(Strictness.STRICT);
			return JsonParser.parseReader(leitor) instanceof JsonObject o ? o : new JsonObject();
		}
	}
}
