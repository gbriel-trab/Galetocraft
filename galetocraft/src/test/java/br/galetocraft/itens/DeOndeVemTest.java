package br.galetocraft.itens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.vila.Povos;
import org.junit.jupiter.api.Test;

/** De onde vem cada item de Rinha que só se acha pelo mundo: todo item tem um lugar, e cada lugar tem o seu. */
class DeOndeVemTest {
	private static final Pattern ITEM = Pattern.compile("(?:\\d+(?:-\\d+)? )(?:galetocraft:)?([a-z_]+)");

	private static JsonObject dados(String nome) {
		return JsonParser.parseReader(new InputStreamReader(DeOndeVemTest.class.getResourceAsStream("/" + nome), StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/** Os itens de Rinha que este pedaço dos dados entrega, sem repetir. */
	private static Set<String> itens(JsonElement e) {
		final Set<String> s = new HashSet<>();
		final Matcher m = ITEM.matcher(e.toString());
		while (m.find())
			if (ItemDeRinha.de(m.group(1)) != null)
				s.add(m.group(1));
		return s;
	}

	private static Set<String> daVila() {
		final Set<String> s = new HashSet<>();
		Povos.todos().forEach(p -> s.add(p.guarda().id().replace("galetocraft:", "")));
		return s;
	}

	@Test
	void cadaPovoGuardaUmItemSoDele() {
		assertEquals(11, Povos.todos().size());
		assertEquals(11, daVila().size(), "dois povos com o mesmo: " + daVila());
		for (String i : daVila())
			assertTrue(ItemDeRinha.de(i) != null, i);
		for (String i : daVila())
			for (String onde : List.of("chefoes.json", "achados.json", "premios.json", "copa.json", "comercio.json"))
				assertTrue(!itens(dados("galetocraft_dados/" + onde)).contains(i), i + " também sai em " + onde + ": não é mais só da vila");
	}

	@Test
	void todoItemNovoTemDeOndeVir() {
		final Set<String> sai = daVila();
		for (String onde : List.of("chefoes.json", "achados.json", "premios.json", "comercio.json"))
			sai.addAll(itens(dados("galetocraft_dados/" + onde)));
		for (String receita : List.of("limao_em_conserva", "quebra_queixo", "sopa_de_pedra"))
			assertEquals("galetocraft:" + receita, dados("data/galetocraft/recipe/" + receita + ".json").getAsJsonObject("result").get("id").getAsString());
		sai.addAll(List.of("limao_em_conserva", "quebra_queixo", "sopa_de_pedra"));
		assertEquals(List.of(), Stream.of(ItemDeRinha.values()).filter(ItemDeRinha::exclusivo).map(i -> i.id).filter(i -> !sai.contains(i)).toList());
	}

	@Test
	void cadaBauDoMinecraftTemEspigaEUmItemDeRinhaSoDele() {
		final Map<String, String> dono = new HashMap<>();
		dados("galetocraft_dados/achados.json").getAsJsonObject("baus").entrySet().forEach(e -> {
			if (!e.getKey().contains("chests/"))
				return;
			final List<String> l = new ArrayList<>(itens(e.getValue()));
			assertEquals(1, l.size(), e.getKey() + ": " + l);
			final String outro = dono.put(l.getFirst(), e.getKey());
			assertTrue(outro == null, l + " sai em " + outro + " e em " + e.getKey());
			assertTrue(e.getValue().toString().contains("espiga_"), e.getKey() + " sem Espiga");
		});
		assertTrue(dono.size() >= 19, "" + dono);
	}

	@Test
	void cadaTipoDeNinhoTemUmItemDeRinhaSoDele() {
		final Set<String> vistos = new HashSet<>();
		dados("galetocraft_dados/achados.json").getAsJsonObject("lugares").entrySet().forEach(e -> {
			final Set<String> l = itens(e.getValue().getAsJsonObject().get("bom"));
			assertEquals(1, l.size(), e.getKey() + ": " + l);
			assertTrue(vistos.addAll(l), e.getKey() + " repete " + l);
		});
	}

	@Test
	void cadaGrauDeChefaoTemOsItensDele() {
		final Set<String> vistos = new HashSet<>();
		dados("galetocraft_dados/chefoes.json").getAsJsonObject("graus").entrySet().forEach(e -> {
			final var bau = e.getValue().getAsJsonObject().getAsJsonArray("bau");
			final Set<String> l = itens(bau.get(bau.size() - 1));
			assertTrue(l.size() >= 3 && l.stream().allMatch(i -> ItemDeRinha.de(i).exclusivo()), e.getKey() + ": " + l);
			l.forEach(i -> assertTrue(vistos.add(i), i + " em dois graus"));
		});
	}

	/** O texto do item diz a verdade: quem se diz do chefão de prata está mesmo no baú de prata. */
	@Test
	void oTextoDizOLugarCerto() {
		final JsonObject graus = dados("galetocraft_dados/chefoes.json").getAsJsonObject("graus");
		final var textos = br.galetocraft.texto.Textos.Lingua.PT.textos();
		for (ItemDeRinha i : ItemDeRinha.values()) {
			final String como = textos.getOrDefault("item.galetocraft." + i.id + ".como", "");
			for (String grau : List.of("bronze", "prata", "ouro"))
				if (i.exclusivo())
					assertEquals(itens(graus.getAsJsonObject(grau).get("bau")).contains(i.id), como.contains("chefões de " + grau), i.id + ": " + como);
		}
	}
}
