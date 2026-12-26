package br.galetocraft.chefe;

import java.util.function.Supplier;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O corpo de quem tem lugar marcado no mundo: nasce quando alguém chega perto e some quando todos se afastam. Assim não há corpo salvo, nem
 * dois do mesmo. Quem usa chama {@link #olhar} de tempos em tempos (uma vez por segundo basta).
 */
public final class Presenca {
	/** A quantos blocos de alguém ele aparece, e a quantos some: entre um e outro, fica como está. */
	public static final int PERTO = 80, LONGE = 112;

	private @Nullable GaloEntity corpo;

	/** @param nascer põe o corpo no mundo e o devolve; null = agora não dá, e ele tenta de novo na próxima vez */
	public @Nullable GaloEntity olhar(ServerLevel mundo, Vec3 onde, Supplier<@Nullable GaloEntity> nascer) {
		if (corpo != null && (corpo.isRemoved() || corpo.level() != mundo))
			corpo = null;
		final double longe = maisPerto(mundo, onde);
		if (corpo == null && longe <= PERTO && mundo.isPositionEntityTicking(BlockPos.containing(onde)))
			corpo = nascer.get();
		else if (corpo != null && longe > LONGE && !corpo.emRinha())
			tirar();
		return corpo;
	}

	/** O corpo, se ele está no mundo agora. */
	public @Nullable GaloEntity corpo() {
		return corpo == null || corpo.isRemoved() ? null : corpo;
	}

	/** O corpo segue a vida dele (vai embora andando), e daqui em diante ninguém mais manda nele. */
	public @Nullable GaloEntity largar() {
		final GaloEntity g = corpo();
		corpo = null;
		return g;
	}

	public void tirar() {
		if (corpo != null)
			corpo.discard();
		corpo = null;
	}

	/** A quantos blocos, no plano, está a pessoa viva mais perto dali. */
	private static double maisPerto(ServerLevel mundo, Vec3 onde) {
		double perto = Double.MAX_VALUE;
		for (Player p : mundo.players())
			if (p.isAlive() && !p.isSpectator())
				perto = Math.min(perto, Math.hypot(p.getX() - onde.x, p.getZ() - onde.z));
		return perto;
	}
}
