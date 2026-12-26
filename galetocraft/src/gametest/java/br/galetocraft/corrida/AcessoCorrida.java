package br.galetocraft.corrida;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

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
