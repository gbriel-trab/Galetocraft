package br.galetocraft.vila.passagem;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

import br.galetocraft.vila.Estrada;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Um canto plano onde cabe uma barraca ou a toalha do mascate: três blocos por três, no mesmo nível e sem nada em cima. Quem vende
 * fica no bloco de trás.
 *
 * @param balcao o meio dela
 * @param frente para onde o balcão olha
 */
record Canto(BlockPos balcao, Direction frente) {
	/** Até esta altura é tapete (neve, musgo): ela fica por cima. Mais alto é planta. */
	private static final double TAPETE = 0.15;
	/** Quanto o chão pode subir ou descer dali até o meio da procura. */
	private static final int DESNIVEL = 4;

	/** Onde fica quem vende. */
	BlockPos posto() {
		return balcao.relative(frente.getOpposite());
	}

	/** O chão do meio dela, já por cima da neve. */
	Vec3 chao(ServerLevel mundo) {
		return Vec3.atBottomCenterOf(balcao).add(0, Math.max(tapete(mundo, balcao), tapete(mundo, posto())), 0);
	}

	private static double tapete(ServerLevel mundo, BlockPos p) {
		final VoxelShape forma = mundo.getBlockState(p).getShape(mundo, p);
		final double alto = forma.isEmpty() ? 0 : forma.max(Direction.Axis.Y);
		return alto <= TAPETE ? alto : 0;
	}

	/** Dá para pisar aqui: chão inteiro embaixo e nada na altura de uma pessoa. */
	static boolean piso(ServerLevel mundo, BlockPos p) {
		return mundo.isLoaded(p) && (Estrada.chaoFirme(mundo, p) || mundo.getBlockState(p.below()).is(Blocks.DIRT_PATH) && mundo.getFluidState(p).isEmpty())
				&& vao(mundo, p) && vao(mundo, p.above());
	}

	/** Nada que barre quem passa por este bloco. */
	static boolean vao(ServerLevel mundo, BlockPos p) {
		final BlockState b = mundo.getBlockState(p);
		return b.getCollisionShape(mundo, p).isEmpty() && b.getFluidState().isEmpty();
	}

	/** Quantas plantas ela cobriria, ou -1 se não cabe. */
	int mato(ServerLevel mundo) {
		int mato = 0;
		if (!piso(mundo, balcao))
			return -1;
		for (int atras = -1; atras <= 1; atras++)
			for (int lado = -1; lado <= 1; lado++) {
				final BlockPos p = balcao.relative(frente, -atras).relative(frente.getClockWise(), lado);
				if (!piso(mundo, p) || atras >= 0 && !vao(mundo, p.above(2)))
					return -1;
				if (atras >= 0 && !mundo.getBlockState(p).isAir() && tapete(mundo, p) == 0)
					mato++;
			}
		return mato;
	}

	/**
	 * O chão em volta de um lugar, só até onde se vai a pé dele: passa por porta e porteira, mas não pula muro, não nada e não sobe
	 * em telhado. Assim ninguém arma em cima da casa de quem joga nem do outro lado de um barranco.
	 */
	static final class Redondeza {
		private static final int FORA = Integer.MIN_VALUE;
		private static final int[] DEGRAUS = { 0, 1, -1 };

		private final ServerLevel mundo;
		private final BlockPos meio;
		private final int raio;
		/** A altura em que se pisa em cada coluna, ou {@link #FORA}. */
		private final int[] alturas;

		/** @param meio vale mesmo se há alguma coisa nele, como o sino */
		Redondeza(ServerLevel mundo, BlockPos meio, int raio) {
			this.mundo = mundo;
			this.meio = meio;
			this.raio = raio;
			this.alturas = new int[(raio * 2 + 1) * (raio * 2 + 1)];
			Arrays.fill(alturas, FORA);
			final ArrayDeque<BlockPos> fila = new ArrayDeque<>();
			fila.add(meio);
			alturas[indice(meio.getX(), meio.getZ())] = meio.getY();
			while (!fila.isEmpty()) {
				final BlockPos p = fila.poll();
				for (Direction d : Direction.Plane.HORIZONTAL) {
					final BlockPos lado = p.relative(d);
					final int i = indice(lado.getX(), lado.getZ());
					if (i < 0 || alturas[i] != FORA || !mundo.isLoaded(lado))
						continue;
					for (int sobe : DEGRAUS) {
						final BlockPos q = lado.above(sobe);
						if (Math.abs(q.getY() - meio.getY()) <= DESNIVEL && passagem(q) && passagem(q.above()) && pisa(q.below())) {
							alturas[i] = q.getY();
							fila.add(q);
							break;
						}
					}
				}
			}
		}

		private int indice(int x, int z) {
			final int cx = x - meio.getX() + raio, cz = z - meio.getZ() + raio;
			return cx < 0 || cz < 0 || cx > raio * 2 || cz > raio * 2 ? -1 : cx + cz * (raio * 2 + 1);
		}

		private boolean passagem(BlockPos p) {
			final BlockState b = mundo.getBlockState(p);
			return vao(mundo, p) || b.is(BlockTags.DOORS) || b.is(BlockTags.FENCE_GATES) || tapete(mundo, p) > 0;
		}

		/** Degrau, laje ou bloco inteiro; cerca não. */
		private boolean pisa(BlockPos p) {
			final BlockState b = mundo.getBlockState(p);
			final VoxelShape forma = b.getCollisionShape(mundo, p);
			return !forma.isEmpty() && forma.max(Direction.Axis.Y) <= 1 && !b.is(BlockTags.LEAVES);
		}

		private BlockPos lugar(int i) {
			return new BlockPos(i % (raio * 2 + 1) + meio.getX() - raio, alturas[i], i / (raio * 2 + 1) + meio.getZ() - raio);
		}

		/** Onde alguém fica de pé o mais perto possível desta coluna. */
		BlockPos juntoDe(BlockPos alvo) {
			BlockPos melhor = meio;
			double menor = Double.POSITIVE_INFINITY;
			for (int i = 0; i < alturas.length; i++) {
				if (alturas[i] == FORA)
					continue;
				final BlockPos p = lugar(i);
				final double longe = Vec3.atBottomCenterOf(p).subtract(Vec3.atBottomCenterOf(alvo)).horizontalDistance();
				if (longe < menor && piso(mundo, p)) {
					menor = longe;
					melhor = p;
				}
			}
			return melhor;
		}

		/**
		 * O melhor canto daqui, a céu aberto e virado para {@code olha}.
		 *
		 * @param nota  quanto custa ficar ali (menos é melhor); infinito = ali não
		 * @param serve o que mais o canto precisa ter: conta cara, feita só para quem já é o melhor até agora
		 */
		@Nullable Canto achar(Vec3 olha, ToDoubleFunction<Canto> nota, Predicate<Canto> serve) {
			Canto melhor = null;
			double menor = Double.POSITIVE_INFINITY;
			for (int i = 0; i < alturas.length; i++) {
				if (alturas[i] == FORA)
					continue;
				final BlockPos p = lugar(i);
				if (Estrada.chao(mundo, p.getX(), p.getZ()).getY() > p.getY()) // há um telhado em cima
					continue;
				final Canto c = new Canto(p, Direction.getApproximateNearest(olha.x - p.getX() - 0.5, 0, olha.z - p.getZ() - 0.5));
				final double custo = nota.applyAsDouble(c);
				if (custo >= menor)
					continue;
				final int mato = c.mato(mundo);
				if (mato < 0 || custo + mato >= menor || !serve.test(c))
					continue;
				menor = custo + mato;
				melhor = c;
			}
			return melhor;
		}
	}
}
