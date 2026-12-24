package br.galetocraft.vila.passagem;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A água por onde a canoa passa: um mapa pequeno da superfície de um rio, lago ou mar em volta de um ponto. Cada coluna é olhada
 * uma vez só, e quem procura caminho é a própria água: dela o caminho mais curto até um ponto sai de uma busca só.
 */
final class Aguas {
	/** Até onde o mapa vai para cada lado. */
	static final int RAIO = 60;
	private static final int LADO = RAIO * 2 + 1;
	/** Blocos de água livre que a canoa quer em volta do meio dela: andando e onde ela encosta. */
	private static final int ANDANDO = 1, PARADA = 2;
	/** De quantos lugares sorteados ela tenta sair. */
	private static final int TENTATIVAS = 12;
	/** Ela não encosta mais perto que isto: quem espera pode estar num barco, bem no meio da água. */
	private static final double FOLGA = 3.6;
	/** Do fundo do bloco de água até a superfície. */
	private static final double SUPERFICIE = 8 / 9.0;

	private final ServerLevel mundo;
	/** O bloco de água de cima, no meio do mapa. */
	private final BlockPos meio;
	/** 0 = ainda não olhou; 1 = não passa; 2 = passa. */
	private final byte[] colunas = new byte[LADO * LADO];

	Aguas(ServerLevel mundo, BlockPos meio) {
		this.mundo = mundo;
		this.meio = meio;
	}

	// ---------------------------------------------------------------- onde há água

	/** O bloco de água de cima desta coluna, se a céu aberto há água nela; senão, null. */
	private static @Nullable BlockPos superficie(ServerLevel mundo, int x, int z) {
		if (!mundo.isLoaded(new BlockPos(x, 0, z)))
			return null;
		final BlockPos p = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
		return cheia(mundo.getFluidState(p)) ? p : null;
	}

	private static boolean cheia(FluidState f) {
		return f.is(FluidTags.WATER) && f.getAmount() >= 8;
	}

	private boolean agua(int x, int z) {
		final int cx = x - meio.getX() + RAIO, cz = z - meio.getZ() + RAIO;
		if (cx < 0 || cz < 0 || cx >= LADO || cz >= LADO)
			return false;
		final int i = cx + cz * LADO;
		if (colunas[i] == 0)
			colunas[i] = (byte) (olhar(new BlockPos(x, meio.getY(), z)) ? 2 : 1);
		return colunas[i] == 2;
	}

	/** Água por baixo e dois blocos de ar por cima: dá para passar debaixo de uma ponte. */
	private boolean olhar(BlockPos p) {
		return mundo.isLoaded(p) && cheia(mundo.getFluidState(p)) && ar(p.above()) && ar(p.above(2));
	}

	private boolean ar(BlockPos p) {
		final BlockState b = mundo.getBlockState(p);
		return b.getFluidState().isEmpty() && b.getCollisionShape(mundo, p).isEmpty();
	}

	/** Há água livre para a canoa aqui, com esta folga para cada lado? */
	private boolean passa(int x, int z, int folga) {
		for (int dx = -folga; dx <= folga; dx++)
			for (int dz = -folga; dz <= folga; dz++)
				if (!agua(x + dx, z + dz))
					return false;
		return true;
	}

	/** A superfície da água neste bloco. */
	static Vec3 emCima(BlockPos agua) {
		return new Vec3(agua.getX() + 0.5, agua.getY() + SUPERFICIE, agua.getZ() + 0.5);
	}

	// ---------------------------------------------------------------- onde encostar

	/**
	 * Onde a canoa encosta: a água livre mais perto deste ponto, de preferência com espaço para ela se virar de lado.
	 *
	 * @param raio até onde procurar; mais de 6 blocos acima ou abaixo não serve
	 */
	static @Nullable BlockPos encosto(ServerLevel mundo, Vec3 daqui, int raio) {
		BlockPos melhor = null;
		double menor = Double.POSITIVE_INFINITY;
		final int x0 = Mth.floor(daqui.x), z0 = Mth.floor(daqui.z);
		final Map<Integer, Aguas> mapas = new HashMap<>(); // um por altura: o lago de cima e o rio de baixo
		for (int dx = -raio; dx <= raio; dx++)
			for (int dz = -raio; dz <= raio; dz++) {
				final double longe = Math.sqrt(dx * dx + dz * dz);
				if (longe > raio || longe < FOLGA || longe >= menor)
					continue;
				final BlockPos p = superficie(mundo, x0 + dx, z0 + dz);
				if (p == null || Math.abs(p.getY() + 1 - daqui.y) > 6)
					continue;
				final Aguas mapa = mapas.computeIfAbsent(p.getY(), y -> new Aguas(mundo, p));
				if (!mapa.passa(p.getX(), p.getZ(), ANDANDO))
					continue;
				final double custo = longe + (mapa.passa(p.getX(), p.getZ(), PARADA) ? 0 : 2.5);
				if (custo < menor) {
					menor = custo;
					melhor = p;
				}
			}
		return melhor;
	}

	// ---------------------------------------------------------------- o caminho

	/**
	 * O caminho pela água de um lugar longe até {@code encosto}.
	 *
	 * @param longe de que lugares ela pode sair (conta barata: é feita para toda a água em volta)
	 * @param serve o que mais o lugar precisa ter (só alguns, sorteados, são olhados)
	 * @return os pontos por onde a canoa passa, já sem os cantos do quadriculado; null se a água não chega a nenhum lugar assim
	 */
	@Nullable List<Vec3> vindo(BlockPos encosto, Predicate<BlockPos> longe, Predicate<BlockPos> serve, RandomSource sorte) {
		final int[] veio = new int[LADO * LADO];
		Arrays.fill(veio, -1);
		final int inicio = indice(encosto.getX(), encosto.getZ());
		if (inicio < 0)
			return null;
		final ArrayDeque<Integer> fila = new ArrayDeque<>();
		final List<Integer> saidas = new ArrayList<>();
		fila.add(inicio);
		veio[inicio] = inicio;
		while (!fila.isEmpty()) {
			final int i = fila.poll(), x = x(i), z = z(i);
			if (longe.test(lugar(i)))
				saidas.add(i);
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					final int j = indice(x + dx, z + dz);
					// na diagonal, só com os dois lados livres
					if (j < 0 || veio[j] >= 0 || !passa(x + dx, z + dz, ANDANDO) || dx != 0 && dz != 0 && !(passa(x + dx, z, ANDANDO) && passa(x, z + dz, ANDANDO)))
						continue;
					veio[j] = i;
					fila.add(j);
				}
		}
		for (int n = 0; n < TENTATIVAS && !saidas.isEmpty(); n++) {
			final int saida = saidas.remove(sorte.nextInt(saidas.size()));
			if (!serve.test(lugar(saida)))
				continue;
			final List<BlockPos> passos = new ArrayList<>();
			for (int i = saida; i != inicio; i = veio[i])
				passos.add(lugar(i));
			passos.add(encosto);
			return alisar(passos);
		}
		return null;
	}

	private BlockPos lugar(int i) {
		return new BlockPos(x(i), meio.getY(), z(i));
	}

	/** Estica a corda: fica só com os pontos em que é preciso virar. */
	private List<Vec3> alisar(List<BlockPos> passos) {
		final List<Vec3> pontos = new ArrayList<>();
		pontos.add(emCima(passos.getFirst()));
		for (int i = 0; i < passos.size() - 1;) {
			int j = Math.min(passos.size() - 1, i + 24);
			while (j > i + 1 && !reto(passos.get(i), passos.get(j)))
				j--;
			pontos.add(emCima(passos.get(j)));
			i = j;
		}
		return pontos;
	}

	private boolean reto(BlockPos a, BlockPos b) {
		final double dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
		final int n = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dz)) * 2);
		for (int i = 1; i < n; i++)
			if (!passa(Mth.floor(a.getX() + 0.5 + dx * i / n), Mth.floor(a.getZ() + 0.5 + dz * i / n), ANDANDO))
				return false;
		return true;
	}

	private int indice(int x, int z) {
		final int cx = x - meio.getX() + RAIO, cz = z - meio.getZ() + RAIO;
		return cx < 0 || cz < 0 || cx >= LADO || cz >= LADO ? -1 : cx + cz * LADO;
	}

	private int x(int i) {
		return i % LADO + meio.getX() - RAIO;
	}

	private int z(int i) {
		return i / LADO + meio.getZ() - RAIO;
	}
}
