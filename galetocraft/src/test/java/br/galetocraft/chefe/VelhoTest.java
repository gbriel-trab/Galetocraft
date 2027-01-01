package br.galetocraft.chefe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.IntBinaryOperator;
import java.util.stream.LongStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.chefe.VelhoDoFim.Livro;
import br.galetocraft.chefe.VelhoRegras.Pedido;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.Mote;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.Povos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O velho do Fim: o que ele risca e pede, onde se senta, o que guarda de cada pessoa, e o desenho e o texto de cada constelação e de cada retalho. */
@ExtendWith(MinecraftLigado.class)
class VelhoTest {
	private static final VelhoRegras N = VelhoRegras.N;
	private static final Path RECURSOS = Path.of("src/main/resources/assets/galetocraft");

	private static List<Especie> time(String... ids) {
		return Arrays.stream(ids).map(DadosGaletocraft.get()::especie).toList();
	}

	@Test
	void aRinhaGrandeTemUmaRegraNovaACadaRevanche() {
		assertNull(N.riscado(0), "a primeira é sem mote");
		for (int v = 1; v < 30; v++)
			assertNotEquals(N.riscado(v), N.riscado(v + 1), "depois de " + v + " vitórias");
		assertEquals(EnumSet.copyOf(N.motes()).size(), N.motes().size());
		// mote que barra galeto não vale aqui: o Bando dele é sempre o mesmo, e o da pessoa vai inteiro
		N.motes().forEach(m -> DadosGaletocraft.get().especies().forEach(e -> assertFalse(m.barra(e, null), m + " barra " + e.id())));
		assertFalse(N.igual(N.espelho() - 1));
		assertTrue(N.igual(N.espelho()));
		assertTrue(Trofeus.TODOS.contains("fim"));
	}

	@Test
	void oPrimeiroDeleEDaEspecieDoComecoENenhumSeRepete() {
		for (String comeco : List.of("pirococo", "cocorrego", "esporoco", "cocorak", "cocorion", "cocorvolt")) {
			final List<Guardado> l = N.time(comeco, RandomSource.create(3));
			assertEquals(N.cabem(), l.size());
			assertEquals(comeco, l.getFirst().especie());
			assertEquals(N.cabem(), l.stream().map(Guardado::especie).distinct().count());
			l.forEach(g -> assertEquals(N.nivel(), g.individuo().nivel()));
		}
	}

	@Test
	void umPedidoPorDiaSemRepetirENaVoltaSaemTodos() {
		assertTrue(N.pedidos().size() >= 8);
		for (long semente : new long[] { 0, 11, -99_999_999_999L })
			for (long volta = -1; volta < 40; volta++) {
				final Set<String> saiu = new HashSet<>();
				for (long d = 0; d < N.pedidos().size(); d++) {
					final long dia = volta * N.pedidos().size() + d;
					saiu.add(N.hoje(semente, dia).id());
					assertNotEquals(N.hoje(semente, dia).id(), N.hoje(semente, dia + 1).id(), "dia " + dia);
				}
				assertEquals(N.pedidos().keySet(), saiu, "volta " + volta);
			}
	}

	@Test
	void osGaletosDeCadaPedidoCabemNoQueElePede() {
		for (Pedido p : N.pedidos().values())
			LongStream.range(0, 60).forEach(dia -> {
				final VelhoRegras.Dia d = N.galetos(p, 5, dia);
				assertEquals(d, N.galetos(p, 5, dia), "os mesmos o dia todo");
				assertEquals(p.dele(), d.dele().size(), p.id());
				assertEquals(p.empresta() ? p.seus() : 0, d.empresta().size(), p.id());
				final List<String> todos = new ArrayList<>(d.dele());
				todos.addAll(d.empresta());
				assertEquals(todos.size(), new HashSet<>(todos).size(), "ninguém dos dois lados");
				time(todos.toArray(String[]::new)).forEach(e -> {
					assertFalse(Regras.lendario(e.raridade()));
					assertTrue(p.mote() == null || !p.mote().barra(e, null), p.id() + ": " + e.id());
				});
				if (p.empresta())
					assertTrue(VelhoRegras.vantagem(time(d.empresta().toArray(String[]::new)), time(d.dele().toArray(String[]::new))) >= 0, "o lado melhor é o emprestado");
			});
	}

	@Test
	void quemPodeIrEQuemCumpriu() {
		final Pedido caipiras = N.pedidos().get("caipiras"), familia = N.pedidos().get("mesmo_elemento"), doze = N.pedidos().get("doze"), emPe = N.pedidos().get("em_pe");
		assertEquals("ninguem", caipiras.barra(List.of()));
		assertEquals("mote", caipiras.barra(time("taturico", "wukoco")));
		assertNull(caipiras.barra(time("taturico", "castoroco", "vagalo")));
		assertNull(familia.barra(time("castoroco", "taturico", "frankoco")), "todos têm Terra");
		assertEquals("elemento", familia.barra(time("castoroco", "taturico", "vagalo")));
		assertEquals(12, doze.rodadas(), "o nome dele diz doze");
		assertTrue(doze.cumpriu(fim(EventosRinha.Fim.VITORIA, 12, 0, 40)));
		assertFalse(doze.cumpriu(fim(EventosRinha.Fim.VITORIA, 13, 40, 40)));
		assertFalse(doze.cumpriu(fim(EventosRinha.Fim.DERROTA, 5, 40, 40)));
		assertTrue(emPe.cumpriu(fim(EventosRinha.Fim.VITORIA, 30, 1, 40)));
		assertFalse(emPe.cumpriu(fim(EventosRinha.Fim.VITORIA, 30, 0, 40)));
		assertEquals(1, N.nivel(N.pedidos().get("sozinho"), 1));
		assertEquals(N.nivel(), N.nivel(N.pedidos().get("emprestados"), 7), "com os dele, o nível é o dele");
	}

	private static EventosRinha.Resultado fim(EventosRinha.Fim como, int rodadas, int... vigor) {
		final Map<UUID, Integer> sobra = new java.util.HashMap<>();
		for (int v : vigor)
			sobra.put(UUID.randomUUID(), v);
		return new EventosRinha.Resultado(null, null, como, List.of(), List.of(), 50, null, rodadas, Set.of(), new EventosRinha.Sobra(sobra, Set.of()));
	}

	@Test
	void osPremiosExistemETemTexto() {
		final Set<String> coisas = new TreeSet<>(N.penas().keySet());
		N.pedidos().values().forEach(p -> {
			coisas.addAll(p.premio().keySet());
			assertFalse(p.premio().isEmpty(), p.id());
			assertTrue(Textos.tem("velho.pedido." + p.id()) && Textos.tem("velho.pedido." + p.id() + ".regra"), p.id());
			assertTrue(Files.exists(RECURSOS.resolve("textures/gui/sprites/mote/" + (p.mote() == null ? p.id() : p.mote().id()) + ".png")), p.id());
		});
		coisas.remove("prato");
		coisas.forEach(c -> assertTrue(BuiltInRegistries.ITEM.containsKey(GaletocraftMod.id(c)), c));
	}

	/** Em doze mundos ele acha chão plano na beira da ilha, sem ter de ir para os lados piores. */
	@Test
	void emTodoMundoEleTemOndeSeSentar() {
		final HolderLookup.Provider registros = VanillaRegistries.createLookup();
		final NoiseBasedChunkGenerator ilha = new NoiseBasedChunkGenerator(TheEndBiomeSource.create(registros.lookupOrThrow(Registries.BIOME)),
				registros.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.END));
		final LevelHeightAccessor altura = LevelHeightAccessor.create(0, 256);
		final List<Integer> tentativas = new ArrayList<>();
		for (long semente = 0; semente < 12; semente++) {
			final RandomState acaso = RandomState.create(registros, NoiseGeneratorSettings.END, semente * 7_919 + 11);
			final Map<Long, Integer> visto = new java.util.HashMap<>();
			final IntBinaryOperator chao = (x, z) -> visto.computeIfAbsent(BlockPos.asLong(x, 0, z), k -> ilha.getBaseHeight(x, z, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, altura, acaso));
			int n = 0;
			BlockPos onde = null;
			for (BlockPos canto : VelhoDoFim.cantos()) {
				n++;
				final BlockPos achou = Clareira.melhor(new Clareira.Terreno() {
					@Override
					public int chao(int x, int z) {
						return chao.applyAsInt(x, z);
					}

					@Override
					public boolean bom(int x, int z) {
						return chao(x, z) > 40;
					}

					@Override
					public boolean coberto(int x, int z) {
						return false;
					}

					@Override
					public boolean boca(int x, int z) {
						return false;
					}
				}, canto.getX(), canto.getZ(), VelhoDoFim.FOLGA, false);
				onde = achou == null ? null : VelhoDoFim.ajeitar(chao, b -> b.getY() > 40, achou);
				if (onde != null)
					break;
			}
			assertNotNull(onde, "semente " + semente);
			assertTrue(Math.hypot(onde.getX(), onde.getZ()) < 70, "longe demais do meio: " + onde);
			tentativas.add(n);
		}
		System.out.println("O velho achou lugar na tentativa " + tentativas);
		assertTrue(tentativas.stream().filter(n -> n <= 8).count() >= 10, "quase sempre na primeira distância: " + tentativas);
	}

	@Test
	void oQueElaFezComEleFicaGuardado() {
		final Livro l = Livro.NOVO.conversou().ouviu(VelhoDoFim.QUADRO).venceu(7).venceu(9).cumpriu(8).comPrato("edo").comPrato("edo").escolheu().comManto();
		assertEquals(new Livro(2, List.of("edo"), true, 1, 9, 8, VelhoDoFim.QUADRO, true), l);
		for (Livro x : List.of(Livro.NOVO, l))
			assertEquals(x, Livro.CODEC.parse(JsonOps.INSTANCE, Livro.CODEC.encodeStart(JsonOps.INSTANCE, x).getOrThrow()).getOrThrow());
		assertEquals(Livro.NOVO, Livro.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow());
		assertEquals(Povos.todos().size() - 1, l.faltam().size());
	}

	@Test
	void cadaGaletoTemAConstelacaoEAHistoriaDele() throws IOException {
		final JsonObject ceu = JsonParser.parseString(Files.readString(Path.of("src/main/resources/galetocraft_dados/constelacoes.json"))).getAsJsonObject().getAsJsonObject("especies");
		final List<Especie> todas = DadosGaletocraft.get().adultas(); // as primeiras formas não têm constelação
		assertEquals(todas.size(), ceu.size());
		for (Especie e : todas) {
			final JsonArray estrelas = ceu.getAsJsonObject(e.id()).getAsJsonArray("estrelas");
			assertTrue(estrelas.size() >= 12, e.id());
			estrelas.forEach(p -> p.getAsJsonArray().forEach(v -> assertTrue(Math.abs(v.getAsDouble()) <= 1.001, e.id())));
			assertTrue(Files.exists(RECURSOS.resolve("textures/ceu/" + e.id() + ".png")), e.id());
			assertTrue(Textos.tem("velho.ceu." + e.id() + ".1") && Textos.tem("velho.ceu." + e.id() + ".2"), e.id());
		}
	}

	/** Sentada, a pessoa só vira a cabeça até certo ponto: nenhuma constelação fica fora desse alcance, nem encosta na vizinha. */
	@Test
	void todasAsConstelacoesFicamAoAlcanceDosOlhos() {
		final List<double[]> l = br.galetocraft.client.chefe.CeuDoVelho.testeLugares();
		assertEquals(DadosGaletocraft.get().adultas().size(), l.size());
		for (int i = 0; i < l.size(); i++) {
			final double[] a = l.get(i);
			assertTrue(Math.abs(a[0]) <= br.galetocraft.mestre.AssentoEntity.VIRA && a[1] > a[2] && a[1] < 90, i + " fora do alcance: " + a[0] + ", " + a[1]);
			for (int j = 0; j < i; j++) {
				final double[] b = l.get(j);
				final double ha = Math.toRadians(a[1]), hb = Math.toRadians(b[1]), entre = Math.toRadians(a[0] - b[0]);
				final double graus = Math.toDegrees(Math.acos(Math.sin(ha) * Math.sin(hb) + Math.cos(ha) * Math.cos(hb) * Math.cos(entre)));
				assertTrue(graus >= a[2] + b[2], i + " encosta em " + j + ": " + graus);
			}
		}
		System.out.println("No céu do velho: " + l.size() + " constelações, a menor com " + l.getFirst()[2] + " graus para cada lado");
	}

	/** Povo novo que entra no jogo ganha o retalho dele: no manto, na tela e no enfeite (ferramentas/gerar_velho.py). */
	@Test
	void cadaPovoTemUmRetalhoNoManto() throws IOException {
		final Set<String> ossos = new HashSet<>();
		JsonParser.parseString(Files.readString(RECURSOS.resolve("gente/chefe/velho_do_fim.geo.json"))).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject()
				.getAsJsonArray("bones").forEach(b -> ossos.add(b.getAsJsonObject().get("name").getAsString()));
		for (PovoDoMundo p : Povos.todos()) {
			assertTrue(ossos.contains("retalho_" + p.id()), p.id());
			assertTrue(Files.exists(RECURSOS.resolve("textures/gui/sprites/velho/retalho_" + p.id() + ".png")), p.id());
		}
		assertEquals(Povos.todos().size(), ossos.stream().filter(o -> o.startsWith("retalho_")).count());
	}

	@Test
	void osMotesDosPedidosSaoOsDoJogo() {
		assertEquals(Mote.CAIPIRA, N.pedidos().get("caipiras").mote());
		assertEquals(Mote.SEM_TROCA, N.pedidos().get("sem_troca").mote());
		for (Textos.Lingua l : Textos.Lingua.values())
			assertEquals(Mote.SEM_TROCA.regra(l, null), Textos.em(l, "velho.pedido.sem_troca.regra"), "a mesma regra, com as mesmas palavras");
	}
}
