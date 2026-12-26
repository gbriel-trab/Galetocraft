package br.galetocraft.corrida;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Abre às cenas o livro das pistas. */
public final class AcessoCorrida {
	private AcessoCorrida() {}

	/** Põe uma porteira desta pessoa aqui, com as regras de sempre. */
	public static boolean por(ServerPlayer p, BlockPos onde, int giro) {
		if (!Corrida.podePor(p, onde))
			return false;
		p.level().setBlockAndUpdate(onde, PorteiraBlock.PORTEIRA.defaultBlockState().setValue(PorteiraBlock.GIRO, giro));
		Corrida.posta(p, onde, giro);
		return true;
	}

	/** Uma pista em roda: n porteiras a tantos blocos do meio, cada uma virada para onde se corre, em cima do chão que houver. */
	public static List<BlockPos> roda(ServerPlayer p, int x, int z, int n, double raio) {
		final List<BlockPos> postas = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			final float a = i * 360f / n;
			final int qx = x + Math.round((float) raio * Mth.cos(a * Mth.DEG_TO_RAD)), qz = z + Math.round((float) raio * Mth.sin(a * Mth.DEG_TO_RAD));
			final BlockPos onde = new BlockPos(qx, p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, qx, qz), qz);
			if (por(p, onde, Math.floorMod(Math.round(a / 22.5f), Porteira.RUMOS)))
				postas.add(onde);
		}
		return postas;
	}

	/** Um lugar plano ao lado desta porteira, de onde se clica nela: num morro, o bloco vizinho pode estar no alto ou no buraco. */
	public static Vec3 aoLado(ServerLevel mundo, BlockPos porteira) {
		for (int longe = 0; longe < 3; longe++)
			for (Direction d : Direction.Plane.HORIZONTAL) {
				final BlockPos q = porteira.relative(d, 1).relative(d.getClockWise());
				if (Math.abs(mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ()) - porteira.getY()) <= longe)
					return new Vec3(q.getX() + 0.5, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ()) + 0.1, q.getZ() + 0.5);
			}
		return Vec3.atBottomCenterOf(porteira.above());
	}

	/** Perto daqui, o meio da roda em que se corre melhor: sem paredão, água nem tronco no caminho de uma porteira à outra, como quem escolhe onde montar a pista. */
	public static BlockPos melhorLugar(ServerLevel mundo, BlockPos perto, int n, double raio, int longe) {
		BlockPos melhor = perto;
		int menos = Integer.MAX_VALUE;
		for (int dx = -longe; dx <= longe; dx += 8)
			for (int dz = -longe; dz <= longe; dz += 8) {
				int ruim = 0;
				for (int i = 0; i < n && ruim < menos; i++) {
					final double a = i * Mth.TWO_PI / n, b = (i + 1) * Mth.TWO_PI / n;
					final int gx = Mth.floor(perto.getX() + dx + raio * Math.cos(a)), gz = Mth.floor(perto.getZ() + dz + raio * Math.sin(a));
					final int daPorteira = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
					for (Direction d : Direction.Plane.HORIZONTAL) // na beira de um penhasco quem passa do ponto cai
						for (int passos = 4; passos <= 8; passos += 4)
							if (Math.abs(mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx + passos * d.getStepX(), gz + passos * d.getStepZ()) - daPorteira) > passos / 2 + 1)
								ruim += 8;
					int antes = Integer.MIN_VALUE;
					for (double t = 0; t <= 1; t += 1 / raio) {
						final int x = Mth.floor(perto.getX() + dx + raio * Mth.lerp(t, Math.cos(a), Math.cos(b))), z = Mth.floor(perto.getZ() + dz + raio * Mth.lerp(t, Math.sin(a), Math.sin(b)));
						final int y = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
						if (antes != Integer.MIN_VALUE && Math.abs(y - antes) > 1)
							ruim += 2;
						if (!mundo.getFluidState(new BlockPos(x, y - 1, z)).isEmpty())
							ruim += 2;
						if (mundo.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - y > 0) // debaixo de uma copa a vista é pior
							ruim++;
						antes = y;
					}
				}
				if (ruim < menos) {
					menos = ruim;
					melhor = new BlockPos(perto.getX() + dx, 0, perto.getZ() + dz);
				}
			}
		return melhor;
	}

	public static Pista.Conferida conferir(Pista pista) {
		return pista.conferir();
	}

	public static List<Volta> marcas(Pista pista, String especie) {
		return pista.marcas(especie);
	}

	/** Uma volta igual à de alguém, no nome de outra pessoa e com tantos centésimos a mais. */
	public static int emprestar(Pista pista, String especie, Volta de, UUID quem, String nome, String galeto, int mais) {
		return pista.correu(especie, new Volta(quem, nome, galeto, de.tempo() + mais, de.passagens().stream().map(t -> t + mais).toList(), pista.desenho(), de.rastro()));
	}

	/** Tira do mundo as porteiras de todas as pistas. */
	public static void tirarTodas(ServerLevel mundo) {
		for (Pista pista : List.copyOf(Pistas.de(mundo.getServer()).todas()))
			for (Porteira q : pista.porteiras())
				if (pista.mundo.equals(mundo.dimension()))
					mundo.setBlockAndUpdate(q.onde(), Blocks.AIR.defaultBlockState());
		Corrida.testeEsquecer(mundo.getServer());
	}
}
