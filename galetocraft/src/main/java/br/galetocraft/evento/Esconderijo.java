package br.galetocraft.evento;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Consumer;

import br.galetocraft.chefe.Clareira;
import br.galetocraft.vila.Estrada;
import br.galetocraft.vila.Vilas;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Procura onde o Trio se escondeu: uma clareira por tick, só onde já há terreno, com um caminho até ela que dê para seguir com os olhos. */
final class Esconderijo {
	/** A quantos blocos da porteira, em linha reta, e a quantos graus para cada lado dela. */
	private static final int[] LONGE = { 88, 72, 58 }, LADO = { 0, 28, -28, 52, -52 };
	/** Uma vila no meio de morro ou de água pode não ter nada nesses cantos: a segunda volta olha entre eles, e mais para os lados. */
	private static final int[] DEPOIS = { 14, -14, 40, -40, 66, -66, 80, -80 };
	/** Até onde de cada ponto se procura a clareira, na primeira volta e na segunda. */
	private static final int CLAREIRA = 14, MAIS = 20;
	/** Quantas vezes mais custa andar no terreno da vila: eles saíram de lá depressa. */
	private static final double DA_VILA = 2.5;

	private record Canto(Vilas.Entrada porteira, BlockPos meio, int clareira) {}

	private final List<Canto> faltam = new ArrayList<>();
	private final RandomSource rnd;

	private Esconderijo(RandomSource rnd) {
		this.rnd = rnd;
	}

	/** Uma procura nova, numa ordem que só depende da vila e do dia; null se as porteiras dela não estão carregadas. */
	static @Nullable Esconderijo comecar(ServerLevel mundo, BlockPos praca, long dia) {
		final List<Vilas.Entrada> porteiras = Vilas.entradas(mundo, praca);
		if (porteiras.isEmpty())
			return null;
		final long semente = mundo.getSeed() ^ praca.asLong() * 31 ^ dia * 7919;
		final Esconderijo e = new Esconderijo(RandomSource.create(semente));
		e.volta(porteiras, LADO, CLAREIRA, semente);
		e.volta(porteiras, DEPOIS, MAIS, semente);
		return e;
	}

	/** Os cantos a estes graus das porteiras, os mais longe primeiro. */
	private void volta(List<Vilas.Entrada> porteiras, int[] lados, int clareira, long semente) {
		for (int longe : LONGE) {
			final List<Canto> estes = new ArrayList<>();
			for (Vilas.Entrada p : porteiras)
				for (int lado : lados) {
					final double giro = Math.toRadians(p.fora().toYRot() + lado);
					estes.add(new Canto(p, p.beira().offset(Mth.floor(-Math.sin(giro) * longe), 0, Mth.floor(Math.cos(giro) * longe)), clareira));
				}
			Collections.shuffle(estes, new Random(semente + longe));
			faltam.addAll(estes);
		}
	}

	/** O próximo canto cujo terreno já chegou: a trilha até ele, da porteira ao esconderijo. Null se não serve, ou se não há nenhum. */
	@Nullable List<BlockPos> passo(ServerLevel mundo) {
		final Canto c = faltam.stream().filter(k -> Clareira.chegou(mundo, k.meio(), k.clareira())).findFirst().orElse(null);
		if (c == null)
			return null;
		faltam.remove(c);
		return ate(mundo, c, s -> {});
	}

	/** A trilha até este canto; null, e o motivo, se ele não serve. */
	private @Nullable List<BlockPos> ate(ServerLevel mundo, Canto c, Consumer<String> porque) {
		final BlockPos fim = Clareira.escolher(mundo, c.meio(), c.clareira(), List.of(), false);
		if (fim == null) {
			porque.accept("sem clareira");
			return null;
		}
		final List<Vec3> l = Trilha.tracar(c.porteira().beira(), c.porteira().fora(), fim, rnd, terreno(mundo));
		final double anda = l == null ? 0 : Trilha.comprimento(l);
		if (anda < TrioRegras.N.trilha()[0] || anda > TrioRegras.N.trilha()[1]) {
			porque.accept(l == null ? "não dá para ir a pé" : anda < TrioRegras.N.trilha()[0] ? "perto demais" : "volta comprida");
			return null;
		}
		return l.stream().map(p -> Estrada.chao(mundo, Mth.floor(p.x), Mth.floor(p.z))).toList();
	}

	/** Para as provas: quantos cantos desta procura servem, e o que falta aos outros. */
	Map<String, Integer> testeConta(ServerLevel mundo) {
		final Map<String, Integer> conta = new TreeMap<>();
		for (Canto c : faltam)
			if (!Clareira.chegou(mundo, c.meio(), c.clareira()))
				conta.merge("sem terreno", 1, Integer::sum);
			else if (ate(mundo, c, s -> conta.merge(s, 1, Integer::sum)) != null)
				conta.merge("serve", 1, Integer::sum);
		return conta;
	}

	/** Por onde três pessoas com um saco andariam: chão seco, longe das casas. O que já se olhou fica guardado enquanto a procura dura. */
	private static Trilha.Terreno terreno(ServerLevel mundo) {
		final Long2IntMap ja = new Long2IntOpenHashMap();
		final Long2BooleanMap vila = new Long2BooleanOpenHashMap();
		return new Trilha.Terreno() {
			@Override
			public int chao(int x, int z) {
				return ja.computeIfAbsent(ChunkPos.asLong(x, z), k -> olhar(mundo, x, z));
			}

			@Override
			public double custa(int x, int z) {
				return vila.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), k -> Vilas.passaPor(mundo, new ChunkPos(x >> 4, z >> 4))) ? DA_VILA : 1;
			}
		};
	}

	private static int olhar(ServerLevel mundo, int x, int z) {
		if (!mundo.hasChunk(x >> 4, z >> 4))
			return Trilha.Terreno.NAO;
		final BlockPos pe = Estrada.chao(mundo, x, z);
		final BlockState b = mundo.getBlockState(pe.below());
		return !b.getFluidState().isEmpty() || b.is(BlockTags.LOGS) || b.is(BlockTags.FENCES) || b.is(BlockTags.WALLS) ? Trilha.Terreno.NAO : pe.getY();
	}
}
