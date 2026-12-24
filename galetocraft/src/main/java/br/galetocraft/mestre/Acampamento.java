package br.galetocraft.mestre;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import br.galetocraft.vila.Vilas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O acampamento de um Mestre (ideia 20): os números da estadia ({@code galetocraft_dados/acampamento.json}), quem chega e
 * onde cabe a fogueira. O acampamento não é bloco nem entidade: é desenhado junto com o Mestre, por isso nunca fica uma
 * fogueira para trás.
 */
public final class Acampamento {
	private static final long DIA = 24000;

	/** Os números do arquivo de dados. */
	public record Regras(double chance, double chanceFaltando, int pesoDeQuemFalta, int perto, int longe, int semOutro, long estadia, int comecaA) {
		/** Quantos dias do jogo ele fica. */
		public int dias() {
			return (int) (estadia / DIA);
		}
	}

	private static Regras regras;

	private Acampamento() {}

	public static Regras regras() {
		if (regras == null)
			try (InputStream in = Acampamento.class.getResourceAsStream("/galetocraft_dados/acampamento.json")) {
				final JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				final JsonArray d = o.getAsJsonArray("distancia");
				regras = new Regras(o.get("chance_por_minuto").getAsDouble(), o.get("chance_por_minuto_faltando").getAsDouble(),
						o.get("peso_de_quem_falta").getAsInt(), d.get(0).getAsInt(), d.get(1).getAsInt(), o.get("sem_outro_a_menos_de").getAsInt(),
						(long) (o.get("dias_de_estadia").getAsDouble() * DIA), o.get("comeca_a_contar_a").getAsInt());
			} catch (Exception e) {
				throw new IllegalStateException("Erro lendo acampamento.json", e);
			}
		return regras;
	}

	// ---- quem chega e por quanto tempo fica

	/** Passou o tempo dele aqui? {@code chegada} negativa = Mestre de mundo antigo, que ainda não começou a contar. */
	public static boolean acabou(long chegada, long agora) {
		return chegada >= 0 && agora - chegada >= regras().estadia();
	}

	/** A chance de chegar alguém neste minuto. */
	public static double chance(boolean faltaPluma) {
		return faltaPluma ? regras().chanceFaltando() : regras().chance();
	}

	/** Sorteia quem chega: quem o jogador ainda não venceu pesa bem mais. */
	public static <T> T sortear(List<T> opcoes, Predicate<T> venceu, RandomSource rnd) {
		final ToIntFunction<T> peso = o -> venceu.test(o) ? 1 : regras().pesoDeQuemFalta();
		int sorte = opcoes.isEmpty() ? 0 : rnd.nextInt(opcoes.stream().mapToInt(peso).sum());
		for (T o : opcoes)
			if ((sorte -= peso.applyAsInt(o)) < 0)
				return o;
		return null;
	}

	// ---- o lugar

	/** Peças que só aparecem onde o chão deixa. */
	public static final int REDE = 1, FENO = 2;
	/** Do centro da fogueira ao banco de tronco onde ele senta. */
	public static final double AO_BANCO = 1.9;
	/** O que cada peça ocupa, em blocos a partir da fogueira: {para o lado, na direção do banco}. */
	private static final int[][] BASE = { { 0, 0 }, { 0, 1 }, { -1, 2 }, { 0, 2 }, { 1, 2 } };
	private static final int[][] DA_REDE = { { -1, -2 }, { 0, -2 }, { 1, -2 } };
	private static final int[][] DO_FENO = { { 2, 0 } };

	/**
	 * Onde está a fogueira, para que lado fica o banco (0 a 3, como o giro do jogo: sul, oeste, norte, leste) e que peças
	 * couberam. Quem desenha usa o mesmo sistema: +Z é a direção do banco.
	 */
	public record Campo(BlockPos fogueira, int lado, int pecas) {
		public boolean tem(int peca) {
			return (pecas & peca) != 0;
		}

		/** Giro do banco visto da fogueira, em graus. */
		public float giro() {
			return lado * 90f;
		}

		public Vec3 fogo() {
			return Vec3.atBottomCenterOf(fogueira);
		}

		/** O ponto do acampamento a {@code x} para o lado e {@code z} na direção do banco. */
		public Vec3 ponto(double x, double z) {
			final double a = Math.toRadians(giro());
			return fogo().add(Math.cos(a) * x - Math.sin(a) * z, 0, Math.sin(a) * x + Math.cos(a) * z);
		}

		public Vec3 assento() {
			return ponto(0, AO_BANCO);
		}

		/** Tudo o que o acampamento ocupa, para saber se está à vista. */
		public AABB caixa() {
			return new AABB(fogueira).inflate(3.2, 0, 3.2).expandTowards(0, 2, 0);
		}
	}

	private static BlockPos celula(BlockPos fogo, int lado, int[] c) {
		return switch (lado) {
			case 0 -> fogo.offset(c[0], 0, c[1]);
			case 1 -> fogo.offset(-c[1], 0, c[0]);
			case 2 -> fogo.offset(-c[0], 0, -c[1]);
			default -> fogo.offset(c[1], 0, -c[0]);
		};
	}

	/** Chão firme e seco com espaço em cima, na mesma altura da fogueira. */
	static boolean livre(ServerLevel mundo, BlockPos p) {
		return mundo.getBlockState(p.below()).isFaceSturdy(mundo, p.below(), Direction.UP) && vazio(mundo, p) && vazio(mundo, p.above());
	}

	private static boolean vazio(ServerLevel mundo, BlockPos p) {
		final BlockState b = mundo.getBlockState(p);
		return b.getFluidState().isEmpty() && b.getCollisionShape(mundo, p).isEmpty() && !b.is(BlockTags.FIRE);
	}

	private static boolean cabe(ServerLevel mundo, BlockPos fogo, int lado, int[][] celulas) {
		for (int[] c : celulas)
			if (!livre(mundo, celula(fogo, lado, c)))
				return false;
		return true;
	}

	/** O acampamento montado aqui ainda tem chão e espaço? */
	static boolean serve(ServerLevel mundo, Campo c) {
		return cabe(mundo, c.fogueira(), c.lado(), BASE);
	}

	/** Monta aqui, virado para {@code lado} ou para o primeiro que couber; nulo se não cabe. */
	static Campo montar(ServerLevel mundo, BlockPos fogo, int lado) {
		for (int i = 0; i < 4; i++) {
			final int l = (lado + i) & 3;
			if (cabe(mundo, fogo, l, BASE))
				return new Campo(fogo.immutable(), l, (cabe(mundo, fogo, l, DA_REDE) ? REDE : 0) | (cabe(mundo, fogo, l, DO_FENO) ? FENO : 0));
		}
		return null;
	}

	/**
	 * O melhor canto para acampar perto daqui: chão de terra, areia ou pedra (nunca o telhado de alguém nem perto do comércio de uma vila), de preferência sem
	 * mato alto no lugar da fogueira e com espaço para todas as peças. Só olha pedaços de mundo já carregados.
	 */
	static Campo procurar(ServerLevel mundo, int x, int z, int raio, RandomSource rnd) {
		Campo melhor = null;
		int nota = -1;
		for (int i = 0; i < 10; i++) {
			final int cx = x + (i == 0 ? 0 : rnd.nextIntBetweenInclusive(-raio, raio)), cz = z + (i == 0 ? 0 : rnd.nextIntBetweenInclusive(-raio, raio));
			if (!mundo.hasChunksAt(cx - 3, cz - 3, cx + 3, cz + 3))
				continue;
			final BlockPos fogo = new BlockPos(cx, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz), cz);
			if (!mundo.getBlockState(fogo.below()).is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || Vilas.temBancaPerto(mundo, fogo))
				continue;
			final Campo c = montar(mundo, fogo, rnd.nextInt(4));
			if (c == null)
				continue;
			final int n = Integer.bitCount(c.pecas()) + (mundo.getBlockState(fogo).isAir() ? 3 : 0)
					+ (mundo.getBlockState(BlockPos.containing(c.assento())).isAir() ? 1 : 0);
			if (n > nota) {
				melhor = c;
				nota = n;
			}
		}
		return melhor;
	}

	/** Pontos para esticar as pernas em volta da fogueira, sem pisar no fogo nem na rede. */
	static List<Vec3> passeios(Campo c) {
		final List<Vec3> l = new ArrayList<>();
		for (double[] p : new double[][] { { 2.4, 2.6 }, { -2.6, 1.4 }, { -2.8, -0.8 }, { 3.2, -1.6 }, { 0.4, 4.2 }, { -3.4, 3.4 } })
			l.add(c.ponto(p[0], p[1]));
		return l;
	}
}
