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
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Procura onde o Trio se escondeu: uma clareira por tick, só onde já há terreno, com um caminho até ela que dê para seguir com os olhos. */
final class Esconderijo {
	/** A quantos blocos da porteira, em linha reta, e a quantos graus para cada lado dela. */
	private static final int[] LONGE = { 88, 72, 58 }, LADO = { 0, 28, -28, 52, -52 };
	/** Até onde de cada ponto se procura a clareira. */
	private static final int CLAREIRA = 14;
	/** Mais do que isto de água e barranco, por ponto, não dá para seguir. */
	private static final double RUIM = 0.3;

	private record Canto(Vilas.Entrada porteira, BlockPos meio) {}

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
		for (int longe : LONGE) {
			final List<Canto> estes = new ArrayList<>();
			for (Vilas.Entrada p : porteiras)
				for (int lado : LADO) {
					final double giro = Math.toRadians(p.fora().toYRot() + lado);
					estes.add(new Canto(p, p.beira().offset(Mth.floor(-Math.sin(giro) * longe), 0, Mth.floor(Math.cos(giro) * longe))));
				}
			Collections.shuffle(estes, new Random(semente + longe));
			e.faltam.addAll(estes);
		}
		return e;
	}

	/** O próximo canto cujo terreno já chegou: a trilha até ele, da porteira ao esconderijo. Null se não serve, ou se não há nenhum. */
	@Nullable List<BlockPos> passo(ServerLevel mundo) {
		final Canto c = faltam.stream().filter(k -> Clareira.chegou(mundo, k.meio(), CLAREIRA)).findFirst().orElse(null);
		if (c == null)
			return null;
		faltam.remove(c);
		return ate(mundo, c, s -> {});
	}

	/** A trilha até este canto; null, e o motivo, se ele não serve. */
	private @Nullable List<BlockPos> ate(ServerLevel mundo, Canto c, Consumer<String> porque) {
		final BlockPos fim = Clareira.escolher(mundo, c.meio(), CLAREIRA, List.of(), false);
		if (fim == null) {
			porque.accept("sem clareira");
			return null;
		}
		final List<Vec3> l = Trilha.tracar(c.porteira().beira(), c.porteira().fora(), fim, rnd, (x, z) -> ruim(mundo, x, z));
		final double anda = Trilha.comprimento(l), custa = Trilha.custo(l, (x, z) -> ruim(mundo, x, z));
		if (anda < TrioRegras.N.trilha()[0] || anda > TrioRegras.N.trilha()[1] || custa > RUIM) {
			porque.accept(custa > RUIM ? "caminho ruim" : anda < TrioRegras.N.trilha()[0] ? "perto demais" : "longe demais");
			return null;
		}
		return l.stream().map(p -> Estrada.chao(mundo, Mth.floor(p.x), Mth.floor(p.z))).toList();
	}

	/** Para as provas: quantos cantos desta procura servem, e o que falta aos outros. */
	Map<String, Integer> testeConta(ServerLevel mundo) {
		final Map<String, Integer> conta = new TreeMap<>();
		for (Canto c : faltam)
			if (!Clareira.chegou(mundo, c.meio(), CLAREIRA))
				conta.merge("sem terreno", 1, Integer::sum);
			else if (ate(mundo, c, s -> conta.merge(s, 1, Integer::sum)) != null)
				conta.merge("serve", 1, Integer::sum);
		return conta;
	}

	/** Água, barranco e terreno de vila não deixam rastro. Onde ainda não há terreno, não se sabe. */
	private static double ruim(ServerLevel mundo, double x, double z) {
		final BlockPos aqui = new BlockPos(Mth.floor(x), 0, Mth.floor(z));
		if (!mundo.isLoaded(aqui) || !mundo.isLoaded(aqui.offset(2, 0, 2)))
			return 1;
		final BlockPos chao = Estrada.chao(mundo, aqui.getX(), aqui.getZ());
		if (!mundo.getFluidState(chao.below()).isEmpty())
			return 1;
		final int degrau = Math.max(Math.abs(Estrada.chao(mundo, aqui.getX() + 2, aqui.getZ()).getY() - chao.getY()), Math.abs(Estrada.chao(mundo, aqui.getX(), aqui.getZ() + 2).getY() - chao.getY()));
		return (degrau > 3 ? 0.6 : 0) + (Vilas.passaPor(mundo, new ChunkPos(chao)) ? 0.1 : 0);
	}
}
