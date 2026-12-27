package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Quanto uma construção custa ao mundo que está nascendo: escolher as peças, ajeitar o terreno em volta delas e pôr os blocos. É o mesmo
 * trabalho que o jogo faz ao gerar, em pedaços de mundo iguais aos dele, que aqui se jogam fora: nada aparece no mundo da cena.
 */
final class CustoDeGerar {
	private final List<double[]> vezes = new ArrayList<>();
	/** Por tipo de peça: quantas por construção e quantos milissegundos cada uma leva para ser posta. */
	private final Map<String, double[]> porPeca = new HashMap<>();
	/** O resultado das contas do terreno: se ninguém o usasse, a máquina pularia as contas. */
	private double terreno;

	/** Um pedaço de mundo em geração e os vizinhos dele. */
	private static final class Regiao extends WorldGenRegion {
		private final Long2ObjectMap<ProtoChunk> pedacos;

		private Regiao(ServerLevel m, ProtoChunk meio, Long2ObjectMap<ProtoChunk> pedacos) {
			super(m, StaticCache2D.create(0, 0, 0, (x, z) -> null), ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES), meio);
			this.pedacos = pedacos;
		}

		@Override
		public ChunkAccess getChunk(int x, int z, ChunkStatus passo, boolean obrigado) {
			return pedacos.get(ChunkPos.asLong(x, z));
		}
	}

	private static final class Ponto implements DensityFunction.FunctionContext {
		private int x, y, z;

		@Override
		public int blockX() {
			return x;
		}

		@Override
		public int blockY() {
			return y;
		}

		@Override
		public int blockZ() {
			return z;
		}
	}

	/** Gera esta construção uma vez aqui, com o chão deste mundo. */
	void gerar(ServerLevel m, Holder.Reference<Structure> qual, ChunkPos onde) {
		final LevelChunkSection[] chao = m.getChunk(onde.x, onde.z).getSections();
		final long inicio = System.nanoTime();
		final StructureStart s = EstruturasCena.comeco(m, qual, onde);
		final double escolher = desde(inicio);
		final BoundingBox caixa = s.getBoundingBox(), primeira = s.getPieces().getFirst().getBoundingBox();
		final BlockPos meio = new BlockPos(primeira.getCenter().getX(), primeira.minY(), primeira.getCenter().getZ());
		final ChunkPos de = new ChunkPos(caixa.minX() >> 4, caixa.minZ() >> 4), ate = new ChunkPos(caixa.maxX() >> 4, caixa.maxZ() >> 4);
		final Long2ObjectMap<ProtoChunk> pedacos = new Long2ObjectOpenHashMap<>();
		ChunkPos.rangeClosed(new ChunkPos(de.x - 1, de.z - 1), new ChunkPos(ate.x + 1, ate.z + 1)).forEach(k -> pedacos.put(k.toLong(), pedaco(m, k, chao)));
		pedacos.get(onde.toLong()).setStartForStructure(qual.value(), s);
		pedacos.values().forEach(k -> k.addReferenceForStructure(qual.value(), onde.toLong()));
		final double[] n = { escolher, 0, 0, s.getPieces().size() };
		final RandomSource sorte = RandomSource.create(onde.toLong());
		ChunkPos.rangeClosed(de, ate).forEach(k -> {
			final Regiao regiao = new Regiao(m, pedacos.get(k.toLong()), pedacos);
			final StructureManager gerente = m.structureManager().forWorldGenRegion(regiao);
			n[1] += ajeitar(m, gerente, k);
			final BoundingBox aqui = new BoundingBox(k.getMinBlockX(), m.getMinY(), k.getMinBlockZ(), k.getMaxBlockX(), m.getMaxY(), k.getMaxBlockZ());
			for (StructurePiece q : s.getPieces())
				if (q.getBoundingBox().intersects(aqui)) {
					final long antes = System.nanoTime();
					q.postProcess(regiao, gerente, m.getChunkSource().getGenerator(), sorte, aqui, k, meio);
					final double ms = desde(antes);
					n[2] += ms;
					porPeca.computeIfAbsent(nome(q), x -> new double[2])[1] += ms;
				}
		});
		s.getPieces().forEach(q -> porPeca.computeIfAbsent(nome(q), x -> new double[2])[0]++);
		vezes.add(n);
	}

	private static ProtoChunk pedaco(ServerLevel m, ChunkPos k, LevelChunkSection[] chao) {
		final ProtoChunk p = new ProtoChunk(k, UpgradeData.EMPTY, m, m.palettedContainerFactory(), null);
		for (int i = 0; i < chao.length; i++)
			p.getSections()[i] = chao[i].copy();
		p.setPersistedStatus(ChunkStatus.CARVERS);
		return p;
	}

	/** A conta que o jogo faz em cada bloco para o terreno encostar nas peças. Devolve os milissegundos. */
	private double ajeitar(ServerLevel m, StructureManager gerente, ChunkPos k) {
		final Ponto p = new Ponto();
		final long antes = System.nanoTime();
		final Beardifier barba = Beardifier.forStructuresInChunk(gerente, k);
		for (p.y = m.getMinY(); p.y <= m.getMaxY(); p.y++)
			for (p.x = k.getMinBlockX(); p.x <= k.getMaxBlockX(); p.x++)
				for (p.z = k.getMinBlockZ(); p.z <= k.getMaxBlockZ(); p.z++)
					terreno += barba.compute(p);
		return desde(antes);
	}

	private static double desde(long antes) {
		return (System.nanoTime() - antes) / 1e6;
	}

	/** O nome da peça, sem o endereço, a cor e o número. */
	private static String nome(StructurePiece q) {
		return q instanceof PoolElementStructurePiece j ? j.getElement().toString().replaceAll(".*[:/]([a-z_]+)[0-9_]*[de]?\\].*", "$1") : "outra";
	}

	/** O tempo do meio, de todas as vezes: uma parada da máquina não conta. */
	double total() {
		return meio(n -> n[0] + n[1] + n[2]);
	}

	private double meio(ToDoubleFunction<double[]> de) {
		final double[] t = vezes.stream().mapToDouble(de).sorted().toArray();
		return (t[(t.length - 1) / 2] + t[t.length / 2]) / 2;
	}

	@Override
	public String toString() {
		final double[] t = vezes.stream().mapToDouble(n -> n[0] + n[1] + n[2]).sorted().toArray();
		return String.format(Locale.ROOT, "%.0f ms (de %.0f a %.0f): escolher %.1f, ajeitar o terreno %.1f, pôr %.1f; %.0f peças; ", total(), t[0], t[t.length - 1], meio(n -> n[0]), meio(n -> n[1]), meio(n -> n[2]), meio(n -> n[3]))
				+ porPeca.entrySet().stream().sorted(Comparator.comparingDouble(q -> -q.getValue()[1])).limit(14)
						.map(q -> String.format(Locale.ROOT, "%s %.1f x %.2f", q.getKey(), q.getValue()[0] / vezes.size(), q.getValue()[1] / q.getValue()[0])).toList()
				+ (Double.isNaN(terreno) ? " terreno sem conta" : "") + (vezes.size() < 20 ? " " + Arrays.toString(t) : "");
	}
}
