package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.dados.Aprendizado;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.junit.jupiter.api.Test;

/**
 * Os arquivos de mundo das vilas, lidos pelo próprio jogo. Um JSON errado aqui impede qualquer mundo de abrir, e um bloco com o
 * nome errado vira ar sem avisar: por isso eles são conferidos antes de alguém abrir o jogo.
 */
public class ConferirVilasTest {
	private static final Path MONTADOS = Path.of("build/resources/main");
	private static final TagKey<Structure> MARAVILHAS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("galetocraft", "maravilha"));
	private static final TagKey<Structure> SOLTAS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("galetocraft", "solta"));
	private static final TagKey<Structure> CASAS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("galetocraft", "casa_de_mestre"));
	private static final TagKey<Structure> VILAS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("galetocraft", "vilas"));

	/** As etiquetas de bloco do Minecraft e do mod, que no jogo chegam com o mundo. */
	public static void ligarEtiquetas() {
		try (CloseableResourceManager arquivos = arquivos()) {
			TagLoader.loadTagsForExistingRegistries(arquivos, RegistryLayer.createRegistryAccess().getLayer(RegistryLayer.STATIC)).forEach(Registry.PendingTags::apply);
		}
	}

	private static CloseableResourceManager arquivos() {
		final PackLocationInfo nosso = new PackLocationInfo("galetocraft", Component.literal("galetocraft"), PackSource.BUILT_IN, Optional.empty());
		return new MultiPackResourceManager(PackType.SERVER_DATA, List.of(ServerPacksSource.createVanillaPackSource(), new PathPackResources(nosso, MONTADOS)));
	}

	/** O mesmo caminho de WorldLoader: as etiquetas prontas, e por cima delas todos os registros do mundo. */
	private static RegistryAccess.Frozen comoOJogoLe() {
		try (CloseableResourceManager arquivos = arquivos()) {
			final LayeredRegistryAccess<RegistryLayer> camadas = RegistryLayer.createRegistryAccess();
			final List<Registry.PendingTags<?>> etiquetas = TagLoader.loadTagsForExistingRegistries(arquivos, camadas.getLayer(RegistryLayer.STATIC));
			return RegistryDataLoader.load(arquivos, TagLoader.buildUpdatedLookups(camadas.getAccessForLoading(RegistryLayer.WORLDGEN), etiquetas), RegistryDataLoader.WORLDGEN_REGISTRIES);
		}
	}

	@Test
	void oJogoLeOsArquivosDeMundo() {
		final RegistryAccess.Frozen mundo = comoOJogoLe(); // um arquivo errado estoura aqui, com o nome dele
		final Registry<Structure> construcoes = mundo.lookupOrThrow(Registries.STRUCTURE);
		final Set<String> nossas = construcoes.keySet().stream().filter(k -> k.getNamespace().equals("galetocraft")).map(Identifier::getPath).collect(Collectors.toCollection(TreeSet::new));
		assertTrue(nossas.containsAll(List.of("cidade_fazenda", "sitio_fazenda", "vila_fazenda", "terra")), "veio " + nossas);
		final Set<String> maravilhas = etiquetadas(construcoes, MARAVILHAS), vilas = etiquetadas(construcoes, VILAS);
		assertEquals(nossas.stream().filter(n -> n.startsWith("maravilha_")).collect(Collectors.toCollection(TreeSet::new)), maravilhas, "toda construção solta está na etiqueta, e só elas");
		assertEquals(13, maravilhas.size());
		for (String nome : maravilhas) {
			final Structure s = construcoes.getValue(Identifier.fromNamespaceAndPath("galetocraft", nome));
			assertTrue(s.biomes().size() > 0 && s.biomes().stream().allMatch(Holder::isBound), nome + ": nasce em algum bioma que existe");
		}
		nossas.removeAll(maravilhas);
		final Set<String> casas = etiquetadas(construcoes, CASAS);
		assertEquals(nossas.stream().filter(n -> n.startsWith("casa_de_mestre_")).collect(Collectors.toCollection(TreeSet::new)), casas, "toda casa de Mestre está na etiqueta, e só elas");
		assertEquals(Aprendizado.get().mestres().stream().map(m -> "casa_de_mestre_" + m.slug()).collect(Collectors.toCollection(TreeSet::new)), casas, "cada Mestre tem a sua");
		for (String nome : casas)
			assertTrue(construcoes.getValue(Identifier.fromNamespaceAndPath("galetocraft", nome)).biomes().stream().allMatch(Holder::isBound), nome + ": nasce em biomas que existem");
		nossas.removeAll(casas);
		final Set<String> soltas = etiquetadas(construcoes, SOLTAS), todas = new TreeSet<>(maravilhas);
		todas.addAll(casas);
		todas.add("terra");
		assertEquals(todas, soltas, "nenhuma árvore do Minecraft nasce dentro delas (Clareira)");
		nossas.remove("terra");
		assertEquals(nossas, vilas, "toda vila nossa está na etiqueta, e só elas");
		for (String nome : nossas) {
			assertTrue(nome.matches("(sitio|vila|cidade)_[a-z]+"), nome + ": o nome diz o tamanho e o estilo");
			assertTrue(DadosDaVila.estilos().contains(nome.substring(nome.indexOf('_') + 1)), nome + ": o estilo tem nomes de lugar e galetos da terra em vilas.json");
			final Structure s = construcoes.getValue(Identifier.fromNamespaceAndPath("galetocraft", nome));
			assertTrue(s.biomes().size() > 0, nome + ": nasce em algum bioma");
			for (Holder<Biome> b : s.biomes())
				assertTrue(b.isBound(), nome + ": o bioma existe");
		}
	}

	private static Set<String> etiquetadas(Registry<Structure> construcoes, TagKey<Structure> etiqueta) {
		final Set<String> l = new TreeSet<>();
		construcoes.getTagOrEmpty(etiqueta).forEach(h -> l.add(h.unwrapKey().orElseThrow().identifier().getPath()));
		return l;
	}

	@Test
	void osConjuntosDoJogoSaoOsNossos() {
		final RegistryAccess.Frozen mundo = comoOJogoLe();
		final Registry<StructureSet> conjuntos = mundo.lookupOrThrow(Registries.STRUCTURE_SET);
		final StructureSet vilas = conjuntos.getValue(ResourceKey.create(Registries.STRUCTURE_SET, Identifier.withDefaultNamespace("villages")));
		assertTrue(vilas.structures().stream().allMatch(e -> e.structure().is(VILAS)), "no lugar das vilas de aldeão nascem as nossas");
		assertTrue(conjuntos.getValue(Identifier.fromNamespaceAndPath("galetocraft", "cidades")).structures().stream().allMatch(e -> e.structure().is(VILAS)), "e há o conjunto das cidades");
		final Registry<StructureTemplatePool> pecas = mundo.lookupOrThrow(Registries.TEMPLATE_POOL);
		assertTrue(pecas.keySet().stream().filter(k -> k.getNamespace().equals("galetocraft")).allMatch(k -> pecas.getValue(k).size() > 0), "nenhum conjunto de peças vazio");
	}

	/** Um bloco ou uma propriedade que não existe vira ar, ou o jeito padrão do bloco, sem nenhum aviso. */
	@Test
	void todoBlocoDasPecasExiste() throws IOException {
		final Set<String> ruins = new TreeSet<>();
		int quantas = 0;
		try (Stream<Path> arquivos = Files.walk(MONTADOS.resolve("data/galetocraft/structure"))) {
			for (Path a : arquivos.filter(f -> f.toString().endsWith(".nbt")).toList()) {
				quantas++;
				final CompoundTag peca = NbtIo.readCompressed(a, NbtAccounter.unlimitedHeap());
				assertEquals(SharedConstants.getCurrentVersion().dataVersion().version(), peca.getIntOr("DataVersion", 0), a + ": versão dos dados");
				for (var t : peca.getListOrEmpty("palette")) {
					final CompoundTag b = (CompoundTag) t;
					final Identifier nome = Identifier.parse(b.getStringOr("Name", ""));
					if (nome.getNamespace().equals("galetocraft")) {
						if (!Files.exists(MONTADOS.resolve("assets/galetocraft/blockstates/" + nome.getPath() + ".json")))
							ruins.add(nome.toString());
						continue;
					}
					if (!BuiltInRegistries.BLOCK.containsKey(nome)) {
						ruins.add(nome.toString());
						continue;
					}
					final Block bloco = BuiltInRegistries.BLOCK.getValue(nome);
					final CompoundTag props = b.getCompoundOrEmpty("Properties");
					for (String k : props.keySet()) {
						final Property<?> p = bloco.getStateDefinition().getProperty(k);
						if (p == null || p.getValue(props.getStringOr(k, "")).isEmpty())
							ruins.add(nome + "[" + k + "=" + props.getStringOr(k, "") + "]");
					}
				}
			}
		}
		assertEquals(Set.of(), ruins);
		assertTrue(quantas >= 80, "só " + quantas + " peças: a pasta é outra?");
	}

	/** A busca da vila mais perto olha o clima no meio da praça uma vez só para todos os povos: a praça de um tamanho mede o mesmo em todos. */
	@Test
	void aPracaDeUmTamanhoMedeOMesmoEmTodoPovo() throws IOException {
		final Map<String, Set<String>> medidas = new TreeMap<>();
		try (Stream<Path> arquivos = Files.walk(MONTADOS.resolve("data/galetocraft/structure/vila"))) {
			for (Path a : arquivos.filter(f -> f.endsWith("praca.nbt")).toList()) {
				final ListTag medida = NbtIo.readCompressed(a, NbtAccounter.unlimitedHeap()).getListOrEmpty("size");
				medidas.computeIfAbsent(a.getParent().getFileName().toString(), t -> new TreeSet<>()).add(medida.getIntOr(0, 0) + " por " + medida.getIntOr(2, 0));
			}
		}
		assertEquals(Map.of("sitio", Set.of("27 por 27"), "vila", Set.of("39 por 39"), "cidade", Set.of("57 por 49")), medidas);
	}

	/** Numa casa de várias portas, cada porta tem a sua gente: se duas contam a mesma pessoa, ela mora na vila duas vezes. */
	@Test
	void ninguemMoraEmDuasPortas() throws IOException {
		final Set<String> ruins = new TreeSet<>();
		int portas = 0;
		try (Stream<Path> arquivos = Files.walk(MONTADOS.resolve("data/galetocraft/structure/vila"))) {
			for (Path a : arquivos.filter(f -> f.toString().endsWith(".nbt")).toList()) {
				final Set<Integer> moram = new TreeSet<>();
				for (var t : NbtIo.readCompressed(a, NbtAccounter.unlimitedHeap()).getListOrEmpty("blocks")) {
					final CompoundTag memoria = ((CompoundTag) t).getCompoundOrEmpty("nbt");
					if (!memoria.getStringOr("id", "").equals("galetocraft:lugar_da_vila"))
						continue;
					portas++;
					for (int i = 0; i < Math.max(0, memoria.getIntOr("gente", 0)); i++)
						if (!moram.add(memoria.getIntOr("porta", 0) + i))
							ruins.add(MONTADOS.relativize(a) + ": pessoa " + (memoria.getIntOr("porta", 0) + i));
				}
			}
		}
		assertEquals(Set.of(), ruins);
		assertTrue(portas > 300, "só " + portas + " portas: o nome do campo mudou?");
	}

	/** O que está escrito dentro dos blocos: item de prateleira, desenho de pano e tabela de baú com nome errado somem sem avisar. */
	@Test
	void aMemoriaDosBlocosExiste() throws IOException {
		final var desenhos = comoOJogoLe().lookupOrThrow(Registries.BANNER_PATTERN);
		final Set<String> ruins = new TreeSet<>();
		int itens = 0, panos = 0, baus = 0;
		try (Stream<Path> arquivos = Files.walk(MONTADOS.resolve("data/galetocraft/structure"))) {
			for (Path a : arquivos.filter(f -> f.toString().endsWith(".nbt")).toList())
				for (var t : NbtIo.readCompressed(a, NbtAccounter.unlimitedHeap()).getListOrEmpty("blocks")) {
					final CompoundTag memoria = ((CompoundTag) t).getCompoundOrEmpty("nbt");
					for (var i : memoria.getListOrEmpty("Items")) {
						itens++;
						final String nome = ((CompoundTag) i).getStringOr("id", "");
						if (!BuiltInRegistries.ITEM.containsKey(Identifier.parse(nome)))
							ruins.add("item " + nome);
					}
					for (var i : memoria.getListOrEmpty("patterns")) {
						panos++;
						final CompoundTag p = (CompoundTag) i;
						if (!desenhos.containsKey(Identifier.parse(p.getStringOr("pattern", ""))) || DyeColor.byName(p.getStringOr("color", ""), null) == null)
							ruins.add("pano " + p);
					}
					final String tabela = memoria.getStringOr("LootTable", "");
					if (!tabela.isEmpty()) {
						baus++;
						final Identifier nome = Identifier.parse(tabela);
						if (!Files.exists(MONTADOS.resolve("data/" + nome.getNamespace() + "/loot_table/" + nome.getPath() + ".json")))
							ruins.add("baú " + tabela);
					}
				}
		}
		assertEquals(Set.of(), ruins);
		assertTrue(itens > 50 && panos > 10 && baus > 5, itens + " itens, " + panos + " desenhos, " + baus + " baús");
	}

	/** O conferidor do gerador (ferramentas/conferir_vilas.py) também tem de sair limpo: ele confere encaixe por encaixe. */
	@Test
	void oConferidorDoGeradorPassa() throws IOException, InterruptedException {
		final Path conferidor = Path.of("../ferramentas/conferir_vilas.py");
		assumeTrue(Files.exists(conferidor) && temPython(), "sem python3 nesta máquina");
		final Process p = new ProcessBuilder("python3", conferidor.toString()).redirectErrorStream(true).start();
		final String saida = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		assertEquals(0, p.waitFor(), saida);
	}

	/** E ele não pode passar tudo: cada arquivo estragado de propósito tem de ser recusado. */
	@Test
	void oConferidorPegaOsErros() throws IOException, InterruptedException {
		final Path provas = Path.of("../ferramentas/conferir_vilas_prova.py");
		assumeTrue(Files.exists(provas) && temPython(), "sem python3 nesta máquina");
		final Process p = new ProcessBuilder("python3", provas.toString()).redirectErrorStream(true).start();
		final String saida = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		assertEquals(0, p.waitFor(), saida);
	}

	static boolean temPython() throws InterruptedException {
		try {
			return new ProcessBuilder("python3", "--version").redirectErrorStream(true).start().waitFor() == 0;
		} catch (IOException e) {
			return false;
		}
	}
}
