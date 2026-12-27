package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntBinaryOperator;
import java.util.function.IntFunction;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** As ruas de verdade, de todos os estilos, escritas em morro, barranco, grota e lago: em todas dá para ir de uma ponta à outra. */
class CalcamentoTest {
	private static final Path DADOS = Path.of("build/resources/main/data/galetocraft");
	private static final BlockPos CANTO = new BlockPos(100, 69, -300);

	private record Rua(Calcamento estrada, int comprido, List<StructureBlockInfo> planta) {}

	private static final Map<String, Rua> RUAS = new TreeMap<>();

	/** Morros: (coluna, passo) -> primeiro bloco livre. O lago tem a água em 70 e o fundo em 60. */
	private static final Map<String, IntBinaryOperator> MORROS = Map.of("plano", (x, t) -> 70, "subida", (x, t) -> 70 + t / 3, "descida", (x, t) -> 70 - t / 3, "de lado", (x, t) -> 70 + (x - 4), "íngreme", (x, t) -> 70 + t,
			"paredão", (x, t) -> t < 8 ? 70 : 92, "grota", (x, t) -> t < 5 || t > 16 ? 70 : 48, "barranco", (x, t) -> t < 10 ? 70 : 64, "torto", (x, t) -> 70 + (int) Math.round(4 * Math.sin(t / 3.0) + Math.cos(x)), "lago", (x, t) -> 70);

	@BeforeAll
	static void ler() throws IOException {
		ConferirVilasTest.ligarEtiquetas();
		try (Stream<Path> l = Files.walk(DADOS.resolve("worldgen/template_pool/vila"))) {
			for (Path a : l.filter(f -> f.toString().endsWith(".json")).toList())
				for (JsonElement e : JsonParser.parseString(Files.readString(a)).getAsJsonObject().getAsJsonArray("elements")) {
					final JsonObject peca = e.getAsJsonObject().getAsJsonObject("element");
					if (!peca.get("projection").getAsString().equals("terrain_matching"))
						continue;
					final JsonArray p = peca.getAsJsonObject("processors").getAsJsonArray("processors");
					final Calcamento estrada = Calcamento.CODEC.codec().parse(JsonOps.INSTANCE, p.get(p.size() - 1)).getOrThrow();
					final String onde = peca.get("location").getAsString().substring("galetocraft:".length());
					final CompoundTag planta = NbtIo.readCompressed(DADOS.resolve("structure/" + onde + ".nbt"), NbtAccounter.unlimitedHeap());
					final var paleta = planta.getListOrEmpty("palette").stream().map(t -> NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) t)).toList();
					final List<StructureBlockInfo> blocos = new ArrayList<>();
					for (var t : planta.getListOrEmpty("blocks")) {
						final CompoundTag b = (CompoundTag) t;
						final var q = b.getListOrEmpty("pos");
						final BlockState s = paleta.get(b.getIntOr("state", 0));
						if (!s.is(Blocks.JIGSAW))
							blocos.add(new StructureBlockInfo(new BlockPos(q.getIntOr(0, 0), q.getIntOr(1, 0), q.getIntOr(2, 0)), s, null));
					}
					RUAS.put(onde, new Rua(estrada, planta.getListOrEmpty("size").getIntOr(2, 0), blocos));
				}
		}
	}

	/** A planta de cada rua, sem os encaixes. */
	static Map<String, List<StructureBlockInfo>> plantas() throws IOException {
		if (RUAS.isEmpty())
			ler();
		final Map<String, List<StructureBlockInfo>> r = new TreeMap<>();
		RUAS.forEach((nome, rua) -> r.put(nome, rua.planta()));
		return r;
	}

	private record Mundo(IntBinaryOperator morro, boolean lago, Rotation giro, int comprido, Map<BlockPos, BlockState> escrito) implements Calcamento.Morro {
		private int[] naRua(int x, int z) {
			for (int t = 0; t < comprido; t++)
				for (int c = 0; c < Nivel.LARGURA; c++) {
					final BlockPos p = Nivel.lugar(CANTO, giro, comprido, c, t);
					if (p.getX() == x && p.getZ() == z)
						return new int[] { c, t };
				}
			throw new AssertionError("fora da rua");
		}

		@Override
		public int topo(int x, int z) {
			final int[] q = naRua(x, z);
			return morro.applyAsInt(q[0], q[1]);
		}

		/** O terreno de antes: o que já foi escrito não conta, como no jogo, onde cada coluna só olha para si. */
		@Override
		public BlockState em(BlockPos b) {
			final int topo = topo(b.getX(), b.getZ());
			return b.getY() >= topo ? Blocks.AIR.defaultBlockState() : lago && b.getY() >= 60 ? Blocks.WATER.defaultBlockState() : b.getY() == topo - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
		}

		private BlockState agora(BlockPos b) {
			return escrito.getOrDefault(b, em(b));
		}

		private boolean livre(BlockPos b) {
			return agora(b).getCollisionShape(EmptyBlockGetter.INSTANCE, b).isEmpty() && agora(b).getFluidState().isEmpty();
		}
	}

	private static int[] altura(Rua rua, IntBinaryOperator morro) {
		final int[] chao = new int[rua.comprido + Nivel.ADIANTE];
		for (int t = 0; t < chao.length; t++)
			chao[t] = morro.applyAsInt(4, t);
		return Nivel.passos(CANTO.getY() + 1, chao, rua.comprido, 63);
	}

	private static Mundo escrever(Rua rua, String morro, Rotation giro) {
		final Mundo m = new Mundo(MORROS.get(morro), morro.equals("lago"), giro, rua.comprido, new HashMap<>());
		for (StructureBlockInfo b : rua.estrada.escrever(rua.planta, altura(rua, m.morro), CANTO, giro, null, m))
			m.escrito.put(b.pos(), b.state());
		return m;
	}

	@Test
	void haRuasEmTodosOsEstilos() {
		assertTrue(RUAS.size() >= DadosDaVila.estilos().stream().filter(e -> Files.exists(DADOS.resolve("structure/vila/" + e))).count() * 11, "vieram " + RUAS.keySet());
		RUAS.forEach((nome, r) -> assertEquals(0, r.planta.stream().filter(b -> b.pos().getX() >= Nivel.LARGURA || b.pos().getZ() >= r.comprido).count(), nome));
	}

	@Test
	void deUmaPontaAOutraSemPular() {
		RUAS.forEach((nome, rua) -> MORROS.keySet().forEach(morro -> {
			final Mundo m = escrever(rua, morro, Rotation.CLOCKWISE_90);
			final int[] r = altura(rua, m.morro);
			for (int x = 3; x <= 5; x++)
				for (int t = 0; t < rua.comprido; t++) {
					final String aqui = nome + ", " + morro + ", coluna " + x + ", passo " + t;
					final BlockPos pe = Nivel.lugar(CANTO, m.giro, rua.comprido, x, t).atY(r[t]);
					assertTrue(!m.livre(pe.below()) && m.agora(pe.below()).getFluidState().isEmpty(), aqui + ": tem chão, e veio " + m.agora(pe.below()));
					final boolean degrau = m.agora(pe).getBlock() instanceof StairBlock;
					assertTrue(degrau || m.livre(pe), aqui + ": passagem livre, e veio " + m.agora(pe));
					assertTrue(m.livre(pe.above()) && (!degrau || m.livre(pe.above(2))), aqui + ": ninguém bate a cabeça");
					if (t + 1 < rua.comprido && r[t + 1] > r[t] && !(t > 0 && r[t - 1] > r[t])) {
						assertTrue(degrau, aqui + ": degrau onde sobe");
						assertEquals(Direction.NORTH, m.agora(pe).getValue(StairBlock.FACING), aqui + ": virado para cima (na planta, o norte é o fim da rua)");
					}
				}
		}));
	}

	/** O fio de lanternas: a corrente se prende nos dois lados, e a lanterna, no que estiver em cima dela. No arco, a volta se prende na pedra do lado ou de cima. */
	private static boolean pendurado(Mundo m, BlockPos onde, BlockState b) {
		if (b.getBlock() instanceof StairBlock && b.getValue(StairBlock.HALF) == Half.TOP || b.getBlock() instanceof SlabBlock && b.getValue(SlabBlock.TYPE) == SlabType.TOP)
			return !m.agora(onde.above()).isAir() || Direction.Plane.HORIZONTAL.stream().anyMatch(d -> !m.agora(onde.relative(d)).isAir());
		if (b.getBlock() instanceof ChainBlock) {
			final Direction.Axis eixo = b.getValue(ChainBlock.AXIS);
			return !m.agora(onde.relative(eixo, 1)).isAir() && !m.agora(onde.relative(eixo, -1)).isAir();
		}
		final BlockState acima = m.agora(onde.above());
		return acima.getBlock() instanceof ChainBlock || b.getBlock() instanceof LanternBlock && b.getValue(LanternBlock.HANGING) && !acima.isAir();
	}

	/** Poste, flor, corrimão e muro têm sempre alguma coisa embaixo, e nenhum fica dentro da água. */
	@Test
	void nadaFicaBoiando() {
		RUAS.forEach((nome, rua) -> MORROS.keySet().forEach(morro -> {
			final Mundo m = escrever(rua, morro, Rotation.NONE);
			m.escrito.forEach((onde, b) -> {
				if (b.isAir() || onde.getY() < m.topo(onde.getX(), onde.getZ()) && !m.lago)
					return;
				final BlockState embaixo = m.agora(onde.below());
				assertTrue(!embaixo.isAir() || pendurado(m, onde, b) || b.is(net.minecraft.tags.BlockTags.PLANKS) || b.is(net.minecraft.tags.BlockTags.LOGS), nome + ", " + morro + ": " + b + " solto em " + onde.subtract(CANTO));
			});
		}));
	}

	/** O pedaço de mundo ao lado nasce antes e semeia capim onde a rua vai passar: ele fica na terra, mas não em pé na pedra nem solto no ar do corte. */
	@Test
	void oMatoDoVizinhoSaiDaRua() {
		final BlockState pe = Blocks.TALL_GRASS.defaultBlockState(), ponta = pe.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
		RUAS.forEach((nome, rua) -> MORROS.keySet().stream().filter(morro -> !morro.equals("lago")).forEach(morro -> {
			final Mundo m = new Mundo(MORROS.get(morro), false, Rotation.NONE, rua.comprido, new HashMap<>());
			final Calcamento.Morro comMato = new Calcamento.Morro() {
				/** Como no jogo, a altura do morro não conta o que o vizinho plantou. */
				@Override
				public int topo(int x, int z) {
					return m.topo(x, z);
				}

				@Override
				public BlockState em(BlockPos b) {
					final int acima = b.getY() - topo(b.getX(), b.getZ());
					return acima == 0 ? pe : acima == 1 ? ponta : m.em(b);
				}
			};
			for (StructureBlockInfo b : rua.estrada.escrever(rua.planta, altura(rua, m.morro), CANTO, Rotation.NONE, null, comMato))
				m.escrito.put(b.pos(), b.state());
			for (int t = 0; t < rua.comprido; t++)
				for (int x = 0; x < Nivel.LARGURA; x++) {
					final BlockPos p = Nivel.lugar(CANTO, Rotation.NONE, rua.comprido, x, t), capim = p.atY(m.topo(p.getX(), p.getZ()));
					final IntFunction<BlockState> agora = y -> m.escrito.getOrDefault(capim.above(y), comMato.em(capim.above(y)));
					final String onde = nome + ", " + morro + ", coluna " + x + ", passo " + t + ": capim em cima de ";
					assertTrue(agora.apply(0) != pe || agora.apply(-1).is(net.minecraft.tags.BlockTags.DIRT), onde + agora.apply(-1));
					assertTrue(agora.apply(1) != ponta || agora.apply(0) == pe, onde + agora.apply(0));
				}
		}));
	}

	/** O jogo escreve a rua um pedaço de mundo (16 por 16) de cada vez: juntos, eles dão a rua inteira, sem nada fora do pedaço. */
	@Test
	void aosPedacosDaNoMesmo() {
		RUAS.forEach((nome, rua) -> {
			for (Rotation giro : Rotation.values()) {
				final Mundo inteira = escrever(rua, "torto", giro);
				final Map<BlockPos, BlockState> aosPedacos = new HashMap<>();
				for (int cx = 4; cx <= 9; cx++)
					for (int cz = -22; cz <= -15; cz++) {
						final BoundingBox caixa = new BoundingBox(cx * 16, -64, cz * 16, cx * 16 + 15, 319, cz * 16 + 15);
						for (StructureBlockInfo b : rua.estrada.escrever(rua.planta, altura(rua, inteira.morro), CANTO, giro, caixa, inteira)) {
							assertTrue(caixa.isInside(b.pos()), nome + ": " + b.pos() + " fora de " + caixa);
							aosPedacos.put(b.pos(), b.state());
						}
					}
				assertEquals(inteira.escrito, aosPedacos, nome + " " + giro);
			}
		});
	}

	/** Onde o passo do lado fica mais baixo, o corrimão não estica o braço para o vazio. */
	@Test
	void oCorrimaoNaoSeguraOVento() {
		final List<StructureBlockInfo> cerca = new ArrayList<>();
		for (int z = 0; z < 3; z++) {
			cerca.add(new StructureBlockInfo(new BlockPos(1, 0, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), null));
			cerca.add(new StructureBlockInfo(new BlockPos(1, 1, z), Blocks.SPRUCE_FENCE.defaultBlockState().setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true), null));
		}
		final BlockState b = Blocks.STONE.defaultBlockState();
		final Calcamento e = new Calcamento(3, Blocks.STONE_STAIRS.defaultBlockState(), b, b, b, b);
		final Mundo m = new Mundo((x, t) -> 70 - t, false, Rotation.NONE, 3, new HashMap<>());
		for (StructureBlockInfo i : e.escrever(cerca, new int[] { 70, 69, 69 }, CANTO, Rotation.NONE, null, m))
			m.escrito.put(i.pos(), i.state());
		final BlockState alto = m.agora(Nivel.lugar(CANTO, Rotation.NONE, 3, 1, 0).atY(70)), baixo = m.agora(Nivel.lugar(CANTO, Rotation.NONE, 3, 1, 1).atY(69));
		assertTrue(alto.is(Blocks.SPRUCE_FENCE) && !alto.getValue(CrossCollisionBlock.NORTH) && alto.getValue(CrossCollisionBlock.SOUTH), "" + alto);
		assertTrue(baixo.is(Blocks.SPRUCE_FENCE) && baixo.getValue(CrossCollisionBlock.NORTH) && baixo.getValue(CrossCollisionBlock.SOUTH), "" + baixo);
	}
}
