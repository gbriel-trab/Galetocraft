package br.galetocraft.mestre;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;

/** Plumas e acampamento dos Mestres (ideias 19 e 20): sorteio, estadia, textos, desenhos e a conta dos dias. */
class MestresTest {
	private static final String RECURSOS = "/assets/galetocraft/";

	private static JsonObject json(String caminho) throws IOException {
		try (InputStream in = MestresTest.class.getResourceAsStream(caminho)) {
			assertNotNull(in, "falta " + caminho);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	private static void existe(String caminho) throws IOException {
		try (InputStream in = MestresTest.class.getResourceAsStream(caminho)) {
			assertNotNull(in, "falta " + caminho);
		}
	}

	@Test
	void ficaTresDiasEOMundoAntigoNaoConta() {
		assertEquals(72000, Acampamento.regras().estadia());
		assertEquals(3, Acampamento.regras().dias());
		assertFalse(Acampamento.acabou(1000, 1000 + 71999));
		assertTrue(Acampamento.acabou(1000, 1000 + 72000));
		assertTrue(Acampamento.acabou(0, 5_000_000), "o tempo com o lugar descarregado conta igual");
		assertFalse(Acampamento.acabou(-1, 5_000_000), "sem data de chegada, não parte");
	}

	/** A tela de treino mostra a classe de quem ensina: as três Mestras são Instrutora, Veterana ou Mestra. */
	@Test
	void aClasseDasMestrasSaiNoFeminino() {
		for (String slug : Plumas.MESTRES) {
			final boolean ela = Lingua.PT.textos().get("galetocraft.mestre." + slug + ".nome").startsWith("Mestra ");
			final List<String> classes = new ArrayList<>();
			for (int c = 0; c < 3; c++)
				classes.add(Lingua.PT.textos().get(((TranslatableContents) Mestres.classe(c, slug).getContents()).getKey()));
			assertEquals(ela ? List.of("Instrutora", "Veterana", "Mestra") : List.of("Instrutor", "Veterano", "Mestre"), classes, slug);
		}
	}

	@Test
	void quemFaltaPesaMaisNoSorteio() {
		final RandomSource rnd = RandomSource.create(7);
		int falta = 0;
		for (int i = 0; i < 9000; i++)
			if ("falta".equals(Acampamento.sortear(List.of("vencido", "falta"), "vencido"::equals, rnd)))
				falta++;
		assertEquals(8000, falta, 200, "oito vezes mais");
		assertEquals("vencido", Acampamento.sortear(List.of("vencido"), x -> true, rnd), "vencido também volta");
		assertNull(Acampamento.sortear(List.of(), x -> true, rnd));
		assertTrue(Acampamento.chance(true) > Acampamento.chance(false));
	}

	@Test
	void osNoveDoEstandarteSaoOsNoveDosDados() {
		assertEquals(new HashSet<>(Plumas.MESTRES), new HashSet<>(Aprendizado.get().mestres().stream().map(Aprendizado.Mestre::slug).toList()));
		assertEquals(9, new HashSet<>(Plumas.MESTRES).size());
	}

	/** Um Mestre para cada elemento, e o Terreiro para o que é Neutro ou não tem elemento. */
	@Test
	void cadaElementoTemUmMestreSo() {
		final List<Elemento> deles = Aprendizado.get().mestres().stream().map(Aprendizado.Mestre::elementoBase).toList();
		for (Elemento e : Elemento.values())
			assertEquals(e == Elemento.NEUTRO ? 0 : 1, Collections.frequency(deles, e), "Mestres de " + e);
		assertEquals(1, Collections.frequency(deles, null), "o do Terreiro");
	}

	/** Cada Mestre só ensina golpes do próprio elemento, e todo golpe de Mestre tem exatamente um que o ensina. */
	@Test
	void cadaMestreSoEnsinaODoElementoDele() {
		final Aprendizado ap = Aprendizado.get();
		int vistos = 0;
		for (Especie e : DadosGaletocraft.get().especies()) {
			final List<Aprendizado.Item> todos = ap.porMestre(e.numero()), juntos = new ArrayList<>();
			for (Aprendizado.Mestre m : ap.mestres())
				for (Aprendizado.Item i : ap.porMestre(e.numero(), m)) {
					final Elemento dele = i.elemento() == Elemento.NEUTRO ? null : i.elemento();
					assertEquals(m.elementoBase(), dele, m.slug() + " ensinaria " + i.nome() + " (" + i.elemento() + ") a " + e.id());
					assertEquals(m, ap.quemEnsina(i), i.nome());
					juntos.add(i);
				}
			assertEquals(todos.size(), juntos.size(), e.id() + ": nenhum golpe sem Mestre nem com dois");
			assertEquals(new HashSet<>(todos), new HashSet<>(juntos), e.id());
			vistos += juntos.size();
		}
		assertTrue(vistos > 500, "golpes de Mestre conferidos: " + vistos);
		for (Aprendizado.Mestre m : ap.mestres())
			assertTrue(StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).anyMatch(e -> !ap.porMestre(e.numero(), m).isEmpty()), m.slug() + " tem a quem ensinar");
	}

	@Test
	void cadaPlumaTemDesenhoNaArenaENoLivro() throws IOException {
		final var modelos = json(RECURSOS + "items/plumas.json").getAsJsonObject("model").getAsJsonArray("models");
		assertEquals(10, modelos.size(), "o nó e as nove");
		for (int i = 0; i < Plumas.MESTRES.size(); i++) {
			final String slug = Plumas.MESTRES.get(i);
			final JsonObject m = modelos.get(i + 1).getAsJsonObject();
			assertEquals(i, m.get("index").getAsInt());
			assertEquals("galetocraft:item/plumas/" + slug, m.getAsJsonObject("on_true").get("model").getAsString(), "a ordem das plumas é a de Plumas.MESTRES");
			for (String nome : List.of(slug, "palha_" + i)) {
				existe(RECURSOS + "textures/item/plumas/" + nome + ".png");
				existe(RECURSOS + "models/item/plumas/" + nome + ".json");
				existe(RECURSOS + "textures/gui/plumas/" + nome + ".png");
			}
			existe(RECURSOS + "textures/gui/plumas/fio_" + i + ".png");
			existe(RECURSOS + "textures/gui/plumas/lugar_" + slug + ".png");
		}
		existe(RECURSOS + "textures/gui/plumas/estandarte.png");
		existe(RECURSOS + "textures/gui/plumas/lugar_fumaca.png");
	}

	@Test
	void osTextosDosMestresSaoOsDosDados() {
		for (Aprendizado.Mestre m : Aprendizado.get().mestres())
			for (Lingua l : Lingua.values()) {
				assertTrue(Textos.em(l, "mestres.do." + m.slug()).endsWith(m.nome(l)), l + " " + m.slug());
				assertFalse(Textos.em(l, "mestres.casa." + m.slug()).startsWith("galetocraft."), l + " " + m.slug());
			}
		for (Aprendizado.Mestre m : Aprendizado.get().mestres())
			assertEquals(m.estrutura(), Textos.em(Lingua.PT, "mestres.casa." + m.slug()));
	}

	@Test
	void oBerranteSeOuveDeLonge() {
		// o som cai em linha reta até volume x 16 blocos; o nível Baixo das vozes (0,35), se o jogador não mexer, só desconta no fim (SoundEngineMixin)
		final double alcance = Mestres.VOLUME_BERRANTE * 16, forca = 0.35 * (1 - 64 / alcance);
		assertTrue(alcance >= 100, "alcance " + alcance);
		assertTrue(forca >= 0.25, "a 64 blocos ainda chega com um quarto da força: " + forca);
	}

	// ---------------------------------------------------------------- quantos dias até vencer os nove

	private static Set<String> daEtiqueta(String t) throws IOException {
		final Set<String> s = new TreeSet<>();
		final String[] p = t.split(":");
		for (JsonElement v : json("/data/" + p[0] + "/tags/worldgen/biome/" + p[1] + ".json").getAsJsonArray("values")) {
			final String b = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
			if (b.startsWith("#"))
				s.addAll(daEtiqueta(b.substring(1)));
			else
				s.add(b.replace("minecraft:", ""));
		}
		return s;
	}

	/** Bioma → quem acampa nele, pelos dados de verdade e pelas etiquetas do jogo. */
	private static Map<String, List<String>> quemAcampa() throws IOException {
		final Map<String, List<String>> r = new LinkedHashMap<>();
		for (Aprendizado.Mestre m : Aprendizado.get().mestres())
			for (String b : m.biomas())
				for (String bioma : b.startsWith("#") ? daEtiqueta(b.substring(1)) : Set.of(b.replace("minecraft:", ""))) {
					final List<String> l = r.computeIfAbsent(bioma, x -> new ArrayList<>());
					if (!l.contains(m.slug()))
						l.add(m.slug());
				}
		return r;
	}

	/** Biomas de terra firme e quanto do mundo cada um ocupa, mais ou menos (serve só para esta conta). */
	private static final Map<String, Double> MUNDO = Map.ofEntries(Map.entry("plains", 12.), Map.entry("forest", 11.), Map.entry("taiga", 11.5),
			Map.entry("birch_forest", 6.), Map.entry("savanna", 6.), Map.entry("desert", 6.), Map.entry("jungle", 7.), Map.entry("dark_forest", 4.),
			Map.entry("swamp", 2.5), Map.entry("mangrove_swamp", 1.), Map.entry("snowy_plains", 7.), Map.entry("meadow", 3.), Map.entry("grove", 2.),
			Map.entry("snowy_slopes", 3.), Map.entry("jagged_peaks", 2.5), Map.entry("stony_peaks", 1.), Map.entry("windswept_hills", 2.),
			Map.entry("windswept_forest", 1.5), Map.entry("windswept_savanna", 0.5), Map.entry("savanna_plateau", 1.5), Map.entry("badlands", 2.8),
			Map.entry("river", 6.), Map.entry("beach", 5.), Map.entry("stony_shore", 1.), Map.entry("sunflower_plains", 1.));

	/** Uma vida de faz de conta, minuto a minuto (20 fazem um dia do jogo): quantos dias até a nona pluma. */
	private static double dias(Map<String, List<String>> quem, boolean seguindoOLivro, RandomSource rnd) {
		final List<String> biomas = List.copyOf(new TreeSet<>(quem.keySet()));
		final Set<String> venceu = new HashSet<>();
		int minuto = 0;
		while (!venceu.containsAll(Plumas.MESTRES)) {
			// quem segue os desenhos do livro anda dez minutos até um lugar de quem falta e espera; quem passeia muda de bioma a cada dez
			String aqui;
			if (seguindoOLivro) {
				minuto += 10;
				do
					aqui = biomas.get(rnd.nextInt(biomas.size()));
				while (quem.get(aqui).stream().noneMatch(m -> Plumas.MESTRES.contains(m) && !venceu.contains(m)));
			} else
				aqui = aoAcaso(rnd);
			final List<String> daqui = quem.getOrDefault(aqui, List.of());
			for (int espera = seguindoOLivro ? 60 : 10; espera > 0; espera--) {
				minuto++;
				if (!daqui.isEmpty() && rnd.nextDouble() < Acampamento.chance(true)) {
					venceu.add(Acampamento.sortear(daqui, venceu::contains, rnd));
					minuto += 5; // vai até a fumaça e treina
					break; // ele fica três dias ali: outro, só a mais de 96 blocos
				}
			}
		}
		return minuto / 20.0;
	}

	private static String aoAcaso(RandomSource rnd) {
		double sorte = rnd.nextDouble() * MUNDO.values().stream().mapToDouble(x -> x).sum();
		for (var e : MUNDO.entrySet())
			if ((sorte -= e.getValue()) < 0)
				return e.getKey();
		return "plains";
	}

	@Test
	void osNoveEmPoucasSemanasDoJogo() throws IOException {
		final Map<String, List<String>> quem = quemAcampa();
		final Set<String> achados = new HashSet<>();
		quem.values().forEach(achados::addAll);
		assertEquals(new HashSet<>(Aprendizado.get().mestres().stream().map(Aprendizado.Mestre::slug).toList()), achados, "todo Mestre tem onde acampar");
		final RandomSource rnd = RandomSource.create(2026);
		final double livro = java.util.stream.IntStream.range(0, 4000).mapToDouble(i -> dias(quem, true, rnd)).average().orElseThrow(),
				acaso = java.util.stream.IntStream.range(0, 4000).mapToDouble(i -> dias(quem, false, rnd)).average().orElseThrow();
		System.out.printf("dias do jogo até as nove plumas: seguindo os desenhos do livro %.1f; passeando ao acaso %.1f%n", livro, acaso);
		assertTrue(livro > 5 && livro < 12, "seguindo os desenhos: " + livro);
		assertTrue(acaso > 10 && acaso < 30, "passeando: " + acaso);
	}
}
