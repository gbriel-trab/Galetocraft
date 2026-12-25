package br.galetocraft.comercio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.DadosComercio.Mercadoria;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Procura lucro sem trabalho: comprar numa banca, transformar com qualquer receita do jogo (bancada, forno, cortador,
 * ferraria, trocas do mascate) e vender noutra. As receitas são as do próprio Minecraft e as do mod, lidas dos dados deles.
 */
class LucroTest {
	private static final DadosComercio D = DadosComercio.get();
	private static final List<DadosComercio.Banca> BANCAS = ComercioTest.TODAS.stream().map(ComercioTest.Uma::banca).toList();

	/** Uma receita: de cada ingrediente, os itens que servem. */
	private record Receita(String nome, String faz, int quantos, List<Set<String>> pede) {}

	private static final List<Receita> RECEITAS = new ArrayList<>();
	private static final Map<String, Set<String>> ETIQUETAS = new HashMap<>();

	// ---------------------------------------------------------------- os livros de receitas

	/** Uma pasta de dados do Minecraft (dentro do .jar) ou do mod. */
	private static Path pasta(String caminho) throws IOException, URISyntaxException {
		final URI uri = Objects.requireNonNull(LucroTest.class.getResource(caminho), caminho).toURI();
		if (!uri.getScheme().equals("jar"))
			return Path.of(uri);
		FileSystem jar;
		try {
			jar = FileSystems.getFileSystem(uri);
		} catch (FileSystemNotFoundException e) {
			jar = FileSystems.newFileSystem(uri, Map.of());
		}
		return jar.getPath(caminho);
	}

	private static List<Path> jsons(Path pasta) throws IOException {
		try (Stream<Path> l = Files.walk(pasta)) {
			return l.filter(p -> p.toString().endsWith(".json")).toList();
		}
	}

	private static Set<String> etiqueta(String nome) throws IOException, URISyntaxException {
		if (!ETIQUETAS.containsKey(nome)) {
			final Set<String> itens = new HashSet<>();
			ETIQUETAS.put(nome, itens);
			final Identifier id = Identifier.parse(nome);
			for (JsonElement e : JsonParser.parseString(Files.readString(pasta("/data/" + id.getNamespace() + "/tags/item/" + id.getPath() + ".json"))).getAsJsonObject()
					.getAsJsonArray("values")) {
				final String v = e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString();
				itens.addAll(v.startsWith("#") ? etiqueta(v.substring(1)) : Set.of(v));
			}
		}
		return ETIQUETAS.get(nome);
	}

	/** "minecraft:stick", "#minecraft:planks" ou uma lista deles. */
	private static Set<String> opcoes(JsonElement e) throws IOException, URISyntaxException {
		final Set<String> s = new HashSet<>();
		if (e.isJsonArray())
			for (JsonElement x : e.getAsJsonArray())
				s.addAll(opcoes(x));
		else {
			final String t = e.getAsString();
			s.addAll(t.startsWith("#") ? etiqueta(t.substring(1)) : Set.of(t));
		}
		return s;
	}

	@BeforeAll
	static void lerReceitas() throws IOException, URISyntaxException {
		for (String livro : List.of("/data/minecraft/recipe", "/data/galetocraft/recipe"))
			for (Path p : jsons(pasta(livro))) {
				final JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
				if (!o.has("result")) // enfeite de armadura, fogos, cópia de mapa: não vira outra coisa
					continue;
				final JsonElement r = o.get("result");
				final List<Set<String>> pede = new ArrayList<>();
				if (o.has("pattern"))
					for (JsonElement linha : o.getAsJsonArray("pattern"))
						for (char c : linha.getAsString().toCharArray())
							if (c != ' ')
								pede.add(opcoes(o.getAsJsonObject("key").get(String.valueOf(c))));
				if (o.has("ingredients"))
					for (JsonElement e : o.getAsJsonArray("ingredients"))
						pede.add(opcoes(e));
				for (String campo : List.of("ingredient", "input", "material", "template", "base", "addition"))
					if (o.has(campo))
						pede.add(opcoes(o.get(campo)));
				if (pede.isEmpty())
					throw new IllegalStateException("não sei ler " + p + ": " + o);
				RECEITAS.add(new Receita(p.getFileName().toString(), r.isJsonObject() ? r.getAsJsonObject().get("id").getAsString() : r.getAsString(),
						r.isJsonObject() && r.getAsJsonObject().has("count") ? r.getAsJsonObject().get("count").getAsInt() : 1, pede));
			}
	}

	@Test
	void osLivrosDeReceitasForamLidos() {
		assertTrue(RECEITAS.size() > 1400, "só " + RECEITAS.size() + " receitas");
		assertTrue(RECEITAS.stream().anyMatch(r -> r.faz().equals("galetocraft:poleiro")), "as do mod também");
		assertTrue(RECEITAS.stream().anyMatch(r -> r.nome().equals("bread.json") && r.pede().size() == 3 && r.pede().getFirst().equals(Set.of("minecraft:wheat"))));
	}

	// ---------------------------------------------------------------- quanto custa cada coisa, no mínimo

	/** O item que sobra na bancada: o balde do bolo, a garrafa do mel. */
	private static String sobra(String item) {
		final ItemStack resto = BuiltInRegistries.ITEM.getValue(Identifier.parse(item)).getCraftingRemainder();
		return resto.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(resto.getItem()).toString();
	}

	/** O maior desconto que esta mercadoria pode ter um dia. */
	private static int maiorDesconto(Mercadoria m) {
		final int fregues = D.fregues().lastEntry().getValue();
		return Math.max(Math.max(fregues, D.daTerra()), Math.max(D.ofertaDoDia(), D.comida().contains(m.oque().id()) ? D.xepa() : 0));
	}

	/**
	 * O custo mínimo de cada item para quem só compra e transforma. Item que não está aqui precisa de trabalho (plantar, minerar,
	 * pescar), e aí o Grão é merecido.
	 *
	 * @param comDesconto o preço mais baixo que um dia pode ter, em vez do preço de tabela
	 */
	private static Map<String, Double> custos(Collection<DadosComercio.Banca> bancas, List<Receita> receitas, boolean comDesconto) {
		final Map<String, Double> custo = new HashMap<>();
		for (DadosComercio.Banca b : bancas)
			ComercioTest.vende(b).forEach(m -> custo.merge(m.oque().id(), m.preco() * (comDesconto ? 100 - maiorDesconto(m) : 100) / 100.0 / m.oque().quantos(), Math::min));
		boolean mudou = true;
		while (mudou) {
			mudou = false;
			for (Receita r : receitas) {
				double total = 0;
				for (Set<String> serve : r.pede())
					total += serve.stream().mapToDouble(i -> custo.getOrDefault(i, Double.POSITIVE_INFINITY)
							- (sobra(i) == null ? 0 : custo.getOrDefault(sobra(i), 0.0))).min().orElse(Double.POSITIVE_INFINITY);
				mudou |= barateou(custo, r.faz(), Math.max(0, total) / r.quantos());
			}
			for (DadosComercio.Banca b : bancas)
				for (DadosComercio.Troca t : Stream.concat(b.trocas().stream(), b.trocasQueGiram().stream()).toList())
					mudou |= barateou(custo, t.da().id(), t.quer().stream().mapToDouble(q -> custo.getOrDefault(q.id(), Double.POSITIVE_INFINITY) * q.quantos()).min().orElseThrow()
							/ t.da().quantos());
		}
		return custo;
	}

	private static boolean barateou(Map<String, Double> custo, String item, double agora) {
		if (agora >= custo.getOrDefault(item, Double.POSITIVE_INFINITY) - 1e-9)
			return false;
		custo.put(item, agora);
		return true;
	}

	/** Quanto custa juntar este lote, comprando e transformando (infinito = só com trabalho). */
	private static double lote(Lote l, Map<String, Double> custo) throws IOException, URISyntaxException {
		return (l.id().startsWith("#") ? etiqueta(l.id().substring(1)) : Set.of(l.id())).stream().mapToDouble(i -> custo.getOrDefault(i, Double.POSITIVE_INFINITY)).min()
				.orElseThrow() * l.quantos();
	}

	private static List<String> daLucro(Collection<DadosComercio.Banca> bancas, List<Receita> receitas, boolean comDesconto, double vezes) throws IOException, URISyntaxException {
		final Map<String, Double> custo = custos(bancas, receitas, comDesconto);
		final List<String> l = new ArrayList<>();
		for (DadosComercio.Banca b : bancas)
			for (Mercadoria m : b.compra())
				if (lote(m.oque(), custo) < m.preco() * vezes - 1e-9)
					l.add(m.oque().quantos() + " " + m.oque().id() + " rende " + m.preco() + " e custa " + lote(m.oque(), custo));
		return l;
	}

	@Test
	void ninguemLucraSoComprandoETransformando() throws IOException, URISyntaxException {
		assertEquals(List.of(), daLucro(BANCAS, RECEITAS, true, 1.000001), "com o maior desconto que existe");
	}

	/** "Quem vende cobra pelo menos o dobro do que alguém paga", mesmo passando pela bancada. */
	@Test
	void vendeSePeloDobroDoQueSePaga() throws IOException, URISyntaxException {
		assertEquals(List.of(), daLucro(BANCAS, RECEITAS, false, 2), "a preço de tabela");
	}

	/** A regra pega mesmo: com fardo de feno barato ou trigo caro demais, ela reclama. */
	@Test
	void aRegraDoLucroFunciona() throws IOException, URISyntaxException {
		final DadosComercio.Banca feno = new DadosComercio.Banca(0, 24000, false, false, List.of(),
				List.of(new Mercadoria(new Lote("minecraft:hay_block", 4), 20)), Map.of(), 2, List.of(),
				List.of(new Mercadoria(new Lote("minecraft:wheat", 16), 10)), List.of(), List.of(), List.of());
		// 4 fardos = 36 trigos por 14 Grãos (30% de desconto): vendendo, 22 Grãos
		assertEquals(1, daLucro(List.of(feno), RECEITAS, true, 1).size());
		assertEquals(List.of(), daLucro(List.of(feno), List.of(), true, 1), "sem a receita não há caminho");
	}
}
