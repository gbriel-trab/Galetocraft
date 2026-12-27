package br.galetocraft.rasgado;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import br.galetocraft.rasgado.RasgadoRegras.Jeito;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/**
 * Escolhe onde fica o X e tira o retrato daquele chão. Sorteia lugares a 200 a 600 blocos da pessoa, dá nota a cada um pelo que se vê nele (beira
 * de água, troca de mata) e fica com o melhor que tenha chão firme. Nada disto carrega o mundo nem roda na linha do servidor.
 */
final class Procura {
	/** Quantos lugares se comparam, e quantos dos melhores se sondam até achar chão firme. */
	private static final int LUGARES = 24, SONDADOS = 5;
	/** De quantos em quantos blocos se olha o bioma para dar a nota. */
	private static final int PASSO = 8, GRADE = Rascunho.LADO / PASSO;
	/** O X fica a tantos blocos do meio do papel, para os lados: nunca em cima de um rasgo nem colado na beira. */
	private static final int PERTO_DO_MEIO = 12, LONGE_DO_MEIO = 44;
	/** Com nota menor que esta, o papel não tem o que reconhecer. */
	static final double LISO = 7;

	private record Lugar(ChunkPos canto, int x, int z, double nota) {}

	private final Sondagem sondagem;
	private final Function<Holder<Biome>, Jeito> jeito;
	private final BlockPos origem;
	private final List<BlockPos> vilas;
	private final int mar;
	private final long semente;
	private final RandomSource sorte;

	private Procura(Sondagem sondagem, Function<Holder<Biome>, Jeito> jeito, BlockPos origem, List<BlockPos> vilas, int mar, long semente) {
		this.sondagem = sondagem;
		this.jeito = jeito;
		this.origem = origem;
		this.vilas = vilas;
		this.mar = mar;
		this.semente = semente;
		sorte = RandomSource.create(HashCommon.murmurHash3(semente));
	}

	/**
	 * @param vilas o meio do largo das vilas dali: o X fica longe delas, e a que cair no papel é desenhada
	 * @param mar   a altura do mar
	 * @return o papel (sem tesouro escolhido), ou vazio se em volta só há água
	 */
	static CompletableFuture<Optional<Rascunho>> comecar(Sondagem sondagem, Function<Holder<Biome>, Jeito> jeito, BlockPos origem, List<BlockPos> vilas, int mar, long semente) {
		final Procura p = new Procura(sondagem, jeito, origem, vilas, mar, semente);
		return CompletableFuture.supplyAsync(p::lugares, Util.backgroundExecutor()).thenCompose(l -> p.tentar(l, 0));
	}

	private List<Lugar> lugares() {
		final int de = RasgadoRegras.N.de(), ate = RasgadoRegras.N.ate();
		final List<Lugar> l = new ArrayList<>();
		for (int i = 0; i < LUGARES; i++) {
			// a mesma chance para cada pedaço de chão do anel
			final double volta = sorte.nextDouble() * Math.PI * 2, longe = Math.sqrt(de * de + sorte.nextDouble() * (ate * ate - de * de));
			final int x = origem.getX() + (int) (Math.cos(volta) * longe), z = origem.getZ() + (int) (Math.sin(volta) * longe);
			final ChunkPos canto = new ChunkPos(canto(x, sorte.nextBoolean()), canto(z, sorte.nextBoolean()));
			l.add(new Lugar(canto, x, z, nota(canto)));
		}
		l.sort(Comparator.comparingDouble(Lugar::nota).reversed());
		return l;
	}

	/** O pedaço do mundo em que o papel começa, para este ponto cair no meio de um dos quartos dele. */
	private static int canto(int ponto, boolean depoisDoMeio) {
		return Math.floorDiv(ponto - Rascunho.LADO / 2 - (depoisDoMeio ? 1 : -1) * (PERTO_DO_MEIO + LONGE_DO_MEIO) / 2 + 8, 16);
	}

	private double nota(ChunkPos canto) {
		final Jeito[] j = new Jeito[GRADE * GRADE];
		final boolean[] agua = new boolean[GRADE * GRADE];
		int molhados = 0;
		for (int i = 0; i < j.length; i++) {
			final Holder<Biome> b = sondagem.bioma(canto.getMinBlockX() + i % GRADE * PASSO + PASSO / 2, canto.getMinBlockZ() + i / GRADE * PASSO + PASSO / 2);
			j[i] = jeito.apply(b);
			if (agua[i] = deAgua(b))
				molhados++;
		}
		int mudancas = 0;
		for (int z = 0; z < GRADE; z++)
			for (int x = 0; x < GRADE; x++)
				for (int d = 0; d < 2; d++) {
					final int i = z * GRADE + x, v = d == 0 ? i + 1 : i + GRADE;
					if ((d == 0 ? x : z) == GRADE - 1)
						continue;
					mudancas += agua[i] != agua[v] ? 3 : j[i] != j[v] ? 1 : 0;
				}
		final double terra = 1 - molhados / (double) j.length;
		return terra < 0.12 ? -1 : Math.min(60, mudancas) * (0.4 + Math.min(terra, 0.6)) + sorte.nextDouble() * 6;
	}

	private static boolean deAgua(Holder<Biome> b) {
		return b.unwrapKey().map(k -> k.identifier().getPath()).filter(n -> n.contains("ocean") || n.contains("river")).isPresent();
	}

	private CompletableFuture<Optional<Rascunho>> tentar(List<Lugar> l, int qual) {
		if (qual >= Math.min(SONDADOS, l.size()))
			return CompletableFuture.completedFuture(Optional.empty());
		final Lugar aqui = l.get(qual);
		final int n = Rascunho.LADO / 16;
		final List<CompletableFuture<Sondagem.Chao>> pedacos = new ArrayList<>();
		for (int i = 0; i < n * n; i++)
			pedacos.add(sondagem.pedaco(new ChunkPos(aqui.canto.x + i % n, aqui.canto.z + i / n)));
		return CompletableFuture.allOf(pedacos.toArray(CompletableFuture[]::new)).thenCompose(v -> {
			final Rascunho r = retratar(aqui, pedacos.stream().map(CompletableFuture::join).toList());
			return r != null ? CompletableFuture.completedFuture(Optional.of(r)) : tentar(l, qual + 1);
		});
	}

	private @Nullable Rascunho retratar(Lugar aqui, List<Sondagem.Chao> pedacos) {
		final int lado = Rascunho.LADO, n = lado / 16;
		final int[] chao = new int[lado * lado];
		final boolean[] agua = new boolean[lado * lado];
		for (int c = 0; c < pedacos.size(); c++)
			for (int i = 0; i < 256; i++) {
				final int onde = (c / n * 16 + (i >> 4)) * lado + c % n * 16 + (i & 15);
				chao[onde] = pedacos.get(c).chao()[i];
				agua[onde] = pedacos.get(c).agua()[i] > chao[onde];
			}
		final BlockPos canto = new BlockPos(aqui.canto.getMinBlockX(), 0, aqui.canto.getMinBlockZ());
		final BlockPos xis = firme(chao, agua, canto, aqui.x - canto.getX(), aqui.z - canto.getZ());
		if (xis == null)
			return null;
		final byte[] altura = new byte[Rascunho.ALTURAS * Rascunho.ALTURAS];
		for (int i = 0; i < altura.length; i++)
			altura[i] = (byte) Math.clamp(chao[i / Rascunho.ALTURAS * 2 * lado + i % Rascunho.ALTURAS * 2] - mar, -64, 127);
		final Jeito[] j = new Jeito[Rascunho.JEITOS * Rascunho.JEITOS];
		for (int i = 0; i < j.length; i++)
			j[i] = jeito.apply(sondagem.bioma(canto.getX() + i % Rascunho.JEITOS * 4 + 2, canto.getZ() + i / Rascunho.JEITOS * 4 + 2));
		final Optional<BlockPos> casa = vilas.stream().map(v -> new BlockPos(v.getX() - canto.getX(), 0, v.getZ() - canto.getZ()))
				.filter(v -> v.getX() >= 8 && v.getZ() >= 10 && v.getX() < lado - 8 && v.getZ() < lado - 4).findFirst();
		final double[] pistas = pistas(agua, j);
		return new Rascunho(semente, origem, canto, xis, casa, Rascunho.juntar(altura, agua, j), ordem(pistas), 0, Arrays.stream(pistas).sum() < LISO && casa.isEmpty());
	}

	/** O chão firme mais perto do ponto sorteado: seco em volta, sem degrau, dentro do anel, longe das vilas e no miolo de um dos quartos do papel. */
	private @Nullable BlockPos firme(int[] chao, boolean[] agua, BlockPos canto, int x0, int z0) {
		final int lado = Rascunho.LADO;
		int melhor = -1;
		double perto = Double.MAX_VALUE;
		for (int i = 0; i < chao.length; i++) {
			final int x = i % lado, z = i / lado;
			final double d = Math.hypot(x - x0, z - z0);
			if (d < perto && miolo(x) && miolo(z) && noAnel(canto.getX() + x, canto.getZ() + z) && plano(chao, agua, x, z)) {
				perto = d;
				melhor = i;
			}
		}
		return melhor < 0 ? null : new BlockPos(melhor % lado, 0, melhor / lado);
	}

	private static boolean miolo(int v) {
		final int d = Math.abs(v - Rascunho.LADO / 2);
		return d >= PERTO_DO_MEIO && d <= LONGE_DO_MEIO;
	}

	private boolean noAnel(int x, int z) {
		final double d = Math.hypot(x - origem.getX(), z - origem.getZ());
		return d >= RasgadoRegras.N.de() && d <= RasgadoRegras.N.ate() && vilas.stream().allMatch(v -> Math.hypot(v.getX() - x, v.getZ() - z) >= RasgadoRegras.N.longeDeVila());
	}

	private static boolean plano(int[] chao, boolean[] agua, int x, int z) {
		final int aqui = chao[z * Rascunho.LADO + x];
		for (int dz = -2; dz <= 2; dz++)
			for (int dx = -2; dx <= 2; dx++) {
				final int i = (z + dz) * Rascunho.LADO + x + dx;
				if (agua[i] || Math.abs(chao[i] - aqui) > 2)
					return false;
			}
		return true;
	}

	/** Quanto se reconhece em cada quarto do papel: cada trecho de beira de água vale três, e cada divisa de mata, um. */
	private static double[] pistas(boolean[] agua, Jeito[] jeito) {
		final double[] p = new double[Mesa.PEDACOS];
		final int g = Rascunho.JEITOS, k = Rascunho.LADO / g;
		for (int z = 0; z < g - 1; z++)
			for (int x = 0; x < g - 1; x++) {
				final int i = z * g + x, qual = (z >= g / 2 ? 2 : 0) + (x >= g / 2 ? 1 : 0);
				final boolean molhado = agua[z * k * Rascunho.LADO + x * k];
				if (molhado != agua[z * k * Rascunho.LADO + (x + 1) * k] || molhado != agua[(z + 1) * k * Rascunho.LADO + x * k])
					p[qual] += 1.5;
				else if (jeito[i] != jeito[i + 1] || jeito[i] != jeito[i + g])
					p[qual] += 0.5;
			}
		return p;
	}

	/** Primeiro o pedaço em que mais se reconhece; os outros, na sorte. Dois bits para cada um. */
	private int ordem(double[] pistas) {
		final List<Integer> l = new ArrayList<>(List.of(0, 1, 2, 3));
		Util.shuffle(l, sorte);
		final int primeiro = l.stream().max(Comparator.comparingDouble(q -> pistas[q])).orElseThrow();
		l.remove((Integer) primeiro);
		l.addFirst(primeiro);
		int r = 0;
		for (int i = 0; i < l.size(); i++)
			r |= l.get(i) << 2 * i;
		return r;
	}
}
