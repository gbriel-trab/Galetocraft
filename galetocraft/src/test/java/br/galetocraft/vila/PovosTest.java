package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.imageio.ImageIO;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.comercio.DadosComercio;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.vila.PovoDoMundo.Corpo;
import br.galetocraft.vila.PovoDoMundo.Prato;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

/** O que todo povo do mundo tem de ter para entrar no jogo. Povo novo no índice é conferido sozinho: aqui não há lista nenhuma. */
class PovosTest {
	private static final Path FERRAMENTAS = Path.of("../ferramentas"), DADOS = Path.of("src/main/resources/galetocraft_dados"), ARTE = Path.of("src/main/resources/assets/galetocraft"),
			MUNDO = Path.of("src/main/resources/data/galetocraft");
	private static final Set<String> DE_SEMPRE = Set.of("sertao", "serra", "fazenda", "rio", "colonia", "praia"), IDADES = Set.of("crianca", "moca", "moco", "adulta", "adulto", "velha", "velho");

	@Test
	void todoPovoEstaCompleto() {
		final List<String> faltas = new ArrayList<>();
		Povos.todos().forEach(p -> faltas.addAll(faltas(p)));
		assertEquals(List.of(), faltas);
	}

	/** No jogo, um povo escrito errado fica de fora com um aviso no registro; aqui é erro. */
	@Test
	void todosOsDoIndiceEntraram() throws IOException {
		final Path indice = DADOS.resolve("povos.json");
		final List<String> escritos = new ArrayList<>();
		if (Files.exists(indice))
			JsonParser.parseString(Files.readString(indice)).getAsJsonObject().getAsJsonArray("povos").forEach(e -> escritos.add(e.getAsString()));
		assertEquals(escritos, Povos.todos().stream().map(PovoDoMundo::id).toList());
		assertEquals(escritos.size(), new HashSet<>(escritos).size(), "nenhum povo duas vezes");
	}

	/** Cada povo tem o seu prato, com um efeito que nenhum outro dá. */
	@Test
	void nenhumPratoNemEfeitoSeRepete() {
		final Map<String, String> donos = new HashMap<>();
		for (PovoDoMundo p : Povos.todos()) {
			assertEquals(null, donos.put(p.prato().id(), p.id()), p.id() + ": o prato " + p.prato().id() + " já é de outro povo");
			assertEquals(null, donos.put(p.prato().efeito().toString(), p.id()), p.id() + ": o efeito " + p.prato().efeito() + " já é do prato de outro povo");
		}
	}

	/** Na noite de lua cheia cada povo leva a sua lanterna na mão: um bloco que existe, que acende, e que não é o de outro povo. */
	@Test
	void cadaPovoTemASuaLanterna() throws CommandSyntaxException {
		final Map<String, String> donos = new HashMap<>();
		for (PovoDoMundo p : Povos.todos()) {
			final BlockState b = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, p.lanterna(), false).blockState();
			assertTrue(b.getLightEmission() >= 9, p.id() + ": " + p.lanterna() + " acende " + b.getLightEmission());
			assertEquals(null, donos.put(BuiltInRegistries.BLOCK.getKey(b.getBlock()).toString(), p.id()), p.id() + ": " + p.lanterna() + " já é de outro povo");
		}
	}

	/** A conferência pega mesmo: um povo que só tem os dados é recusado pelo resto, e um dado errado, pelo nome dele. */
	@Test
	void aConferenciaPegaUmPovoPelaMetade() {
		final PovoDoMundo so = PovosDeMentira.povos(1).getFirst();
		final List<String> faltas = faltas(so);
		for (String falta : List.of("falta ../ferramentas/vilas/estilos/mentiraa.py", "falta ../ferramentas/povos/mentiraa.py", "falta ../ferramentas/idiomas/povo_mentiraa.json",
				"falta src/main/resources/galetocraft_dados/povos/mentiraa.json", "falta src/main/resources/assets/galetocraft/gente/povos/mentiraa_0.geo.json",
				"falta src/main/resources/assets/galetocraft/textures/entity/povos/mentiraa_9.png", "falta src/main/resources/data/galetocraft/worldgen/structure/sitio_mentiraa.json",
				"PT: falta o texto povo.mentiraa", "EN: 0 cumprimentos, e são pelo menos 8", "PT: a dica do prato não diz \"30%%\"", "o comércio não leu as bancas dele"))
			assertTrue(faltas.contains("mentiraa: " + falta), falta + "\n" + String.join("\n", faltas));
		for (String certo : List.of("só tem letras", "4 mulheres", "corpos iguais", "a idade", "30 nomes", "na placa", "o poleiro", "não existe", "efeito", "enche"))
			assertTrue(faltas.stream().noneMatch(f -> f.contains(certo)), certo + " está certo nele, e passa:\n" + String.join("\n", faltas));
	}

	@Test
	void dadoErradoNaoEntra() {
		errado("nenhum adulto para trabalhar", o -> o.getAsJsonArray("gente").asList().removeIf(c -> !c.getAsJsonObject().get("idade").getAsString().equals("crianca")));
		errado("\"homens\" está vazio", o -> o.getAsJsonArray("homens").asList().clear());
		errado("não existe a banca \"padaria\"", o -> o.getAsJsonObject("bancas").add("padaria", o.getAsJsonArray("homens")));
	}

	/** Um corpo com nomes só dele (um robô) nunca pega o nome de uma pessoa, e ninguém mais usa os dele. */
	@Test
	void corpoComNomeProprio() {
		final JsonObject o = PovosDeMentira.dados("mentira");
		o.getAsJsonArray("gente").get(1).getAsJsonObject().add("nomes", JsonParser.parseString("[\"Lata\", \"Mola\"]"));
		final PovoDoMundo povo = PovoDoMundo.ler("mentira", o);
		final Set<String> usados = new HashSet<>();
		final List<String> dele = new ArrayList<>(), dosOutros = new ArrayList<>();
		for (int vez = 0; vez < 2; vez++)
			for (Corpo c : povo.gente())
				(c == povo.gente().get(1) ? dele : dosOutros).add(povo.pessoa(Oficio.MORADOR, c, vez * 31L, usados).nome().getString());
		assertEquals(Set.of("Lata", "Mola"), new HashSet<>(dele), "dois robôs na mesma vila têm nomes diferentes");
		assertTrue(dosOutros.stream().noneMatch(n -> n.contains("Lata") || n.contains("Mola")), dosOutros.toString());
		assertEquals(dosOutros.size(), new HashSet<>(dosOutros).size(), "ninguém repetido: " + dosOutros);
	}

	private static void errado(String erro, Consumer<JsonObject> estragar) {
		final JsonObject o = PovosDeMentira.dados("mentira");
		estragar.accept(o);
		assertEquals(erro, assertThrows(IllegalArgumentException.class, () -> PovoDoMundo.ler("mentira", o)).getMessage());
	}

	// ---------------------------------------------------------------- a conferência

	private static List<String> faltas(PovoDoMundo povo) {
		final String id = povo.id();
		final List<String> l = new ArrayList<>();
		final Consumer<String> falta = f -> l.add(id + ": " + f);
		if (!id.matches("[a-z]+") || DE_SEMPRE.contains(id))
			falta.accept("o nome só tem letras de a a z, e não é o de um estilo de sempre");
		for (Path arquivo : List.of(FERRAMENTAS.resolve("vilas/estilos/" + id + ".py"), FERRAMENTAS.resolve("povos/" + id + ".py"), DADOS.resolve("povos/" + id + ".json"),
				FERRAMENTAS.resolve("idiomas/povo_" + id + ".json"), ARTE.resolve("items/" + povo.prato().id() + ".json"), ARTE.resolve("models/item/" + povo.prato().id() + ".json"),
				ARTE.resolve("textures/item/" + povo.prato().id() + ".png"), MUNDO.resolve("worldgen/structure/sitio_" + id + ".json"),
				MUNDO.resolve("worldgen/structure/vila_" + id + ".json"), MUNDO.resolve("worldgen/structure/cidade_" + id + ".json")))
			existe(arquivo, falta);
		parede(ARTE.resolve("textures/gui/loja/povos/" + id + ".png"), falta);
		gente(povo, falta);
		nomes(povo, falta);
		textos(id, falta);
		prato(povo.prato(), falta);
		if (povo.galetos().size() < 3 || new HashSet<>(povo.galetos()).size() < povo.galetos().size())
			falta.accept("o poleiro tem pelo menos 3 galetos, e nenhum repetido");
		povo.galetos().stream().filter(g -> DadosGaletocraft.get().especie(g) == null).forEach(g -> falta.accept("não existe o galeto do poleiro " + g));
		final Map<Oficio, ?> bancas = DadosComercio.get().dosPovos().get(id);
		if (bancas == null || !bancas.keySet().equals(povo.bancas().keySet()))
			falta.accept("o comércio não leu as bancas dele");
		return l;
	}

	private static void existe(Path arquivo, Consumer<String> falta) {
		if (!Files.exists(arquivo))
			falta.accept("falta " + arquivo);
	}

	/** A parede das lojas dele: de dia à esquerda e de noite à direita, 128 por 128 cada uma. */
	private static void parede(Path arquivo, Consumer<String> falta) {
		existe(arquivo, falta);
		if (Files.exists(arquivo))
			try {
				final BufferedImage folha = ImageIO.read(arquivo.toFile());
				if (folha.getWidth() != 256 || folha.getHeight() != 128)
					falta.accept("a parede da loja tem 256 por 128, e veio com " + folha.getWidth() + " por " + folha.getHeight());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
	}

	private static void gente(PovoDoMundo povo, Consumer<String> falta) {
		final List<Corpo> gente = povo.gente();
		final long mulheres = gente.stream().filter(c -> c.mulher() && !c.crianca()).count(), homens = gente.stream().filter(c -> !c.mulher() && !c.crianca()).count();
		if (mulheres < 4 || homens < 4 || gente.size() - mulheres - homens < 2)
			falta.accept("são pelo menos 4 mulheres, 4 homens e 2 crianças, e há " + mulheres + ", " + homens + " e " + (gente.size() - mulheres - homens) + " corpos");
		if (gente.stream().map(Corpo::cara).distinct().count() < gente.size())
			falta.accept("dois corpos iguais");
		for (Corpo c : gente) {
			final String corpo = c.cara().substring(c.cara().indexOf('/') + 1);
			existe(ARTE.resolve("gente/povos/" + corpo + ".geo.json"), falta);
			existe(ARTE.resolve("textures/entity/povos/" + corpo + ".png"), falta);
			if (!IDADES.contains(c.idade()) || !c.crianca() && c.mulher() != c.idade().endsWith("a"))
				falta.accept(corpo + " não pode ter a idade " + c.idade());
		}
	}

	private static void nomes(PovoDoMundo povo, Consumer<String> falta) {
		final Set<String> todos = new HashSet<>(povo.mulheres());
		todos.addAll(povo.homens());
		if (povo.mulheres().size() < 30 || povo.homens().size() < 30 || todos.size() < povo.mulheres().size() + povo.homens().size())
			falta.accept("são pelo menos 30 nomes de mulher e 30 de homem, sem repetir");
		for (Corpo c : povo.gente())
			for (String n : c.nomes())
				if (!todos.add(n))
					falta.accept("o nome \"" + n + "\" é só de " + c.cara() + ", e mais alguém usa");
		todos.stream().filter(n -> n.isBlank() || n.length() > 16 || !n.equals(n.strip())).forEach(n -> falta.accept("o nome \"" + n + "\" não cabe na placa"));
	}

	private static void textos(String id, Consumer<String> falta) {
		for (Lingua lingua : Lingua.values()) {
			final Set<String> tem = lingua.textos().keySet();
			for (String chave : List.of("povo." + id, "vila.nome." + id + ".sitio.0", "vila.nome." + id + ".vila.0", "vila.nome." + id + ".cidade.0"))
				if (!tem.contains("galetocraft." + chave))
					falta.accept(lingua + ": falta o texto " + chave);
			quantos(lingua, "povo." + id + ".oi.%d", 1, 8, "cumprimentos", falta);
			quantos(lingua, "povo." + id + ".prosa.%d.a", 1, 6, "conversas", falta);
			quantos(lingua, "povo." + id + ".prosa.%d.b", 1, 6, "respostas", falta);
			quantos(lingua, "vila.lugar." + id + ".%d", 0, 18, "lugares", falta);
			quantos(lingua, "comercio.fala.terra." + id + ".%d", 1, 6, "falas da terra", falta);
			for (String tamanho : List.of("sitio", "vila", "cidade"))
				lingua.textos().entrySet().stream().filter(e -> e.getKey().startsWith("galetocraft.vila.nome." + id + "." + tamanho + ".") && !e.getValue().contains("%s"))
						.forEach(e -> falta.accept(lingua + ": " + e.getKey() + " não diz o lugar (%s)"));
		}
	}

	/** Contados como o jogo conta: um número pulado esconde os que vêm depois. */
	private static void quantos(Lingua lingua, String molde, int de, int minimo, String oque, Consumer<String> falta) {
		int n = 0;
		while (lingua.textos().containsKey("galetocraft." + molde.formatted(de + n)))
			n++;
		if (n < minimo)
			falta.accept(lingua + ": " + n + " " + oque + ", e são pelo menos " + minimo);
		final String comeco = "galetocraft." + molde.substring(0, molde.indexOf("%d")), fim = molde.substring(molde.indexOf("%d") + 2);
		final long escritos = lingua.textos().keySet().stream().filter(k -> k.startsWith(comeco) && k.endsWith(fim) && k.substring(comeco.length(), k.length() - fim.length()).matches("\\d+")).count();
		if (escritos != n || lingua == Lingua.PT && n != Textos.quantos(molde, de))
			falta.accept(lingua + ": " + oque + " com número pulado");
	}

	private static void prato(Prato p, Consumer<String> falta) {
		final MobEffect efeito = BuiltInRegistries.MOB_EFFECT.getValue(p.efeito());
		if (efeito == null || efeito.getCategory() != MobEffectCategory.BENEFICIAL || efeito.isInstantenous() || p.segundos() < 10 || p.segundos() > 60)
			falta.accept("o efeito do prato é bom e dura de 10 a 60 segundos: " + p);
		if (p.fome() < 1 || p.fome() > 8 || p.sustento() <= 0 || p.sustento() > 0.8f)
			falta.accept("o prato enche como a comida de gente: " + p);
		for (Lingua lingua : Lingua.values()) {
			final String item = "item.galetocraft." + p.id(), dica = lingua.textos().getOrDefault(item + ".dica", "");
			if (!lingua.textos().containsKey(item))
				falta.accept(lingua + ": o prato não tem nome");
			final String quanto = p.fome() * 100 / FoodConstants.MAX_FOOD + "%%";
			if (!dica.contains(" " + quanto))
				falta.accept(lingua + ": a dica do prato não diz \"" + quanto + "\"");
			final String tempo = lingua == Lingua.PT ? p.segundos() == 60 ? "1 minuto" : p.segundos() + " segundos" : p.segundos() == 60 ? "1 minute" : p.segundos() + " seconds";
			if (!dica.contains(" " + tempo))
				falta.accept(lingua + ": a dica do prato não diz \"" + tempo + "\"");
		}
	}
}
