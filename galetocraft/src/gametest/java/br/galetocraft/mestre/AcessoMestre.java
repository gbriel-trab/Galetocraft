package br.galetocraft.mestre;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Abre para as cenas de teste o que o Mestre só mostra ao pacote dele. */
public final class AcessoMestre {
	private AcessoMestre() {}

	/** Este jogador começou a lutar com este Mestre. */
	public static void ocupar(MestreEntity m, ServerPlayer p) {
		m.treinar(p);
	}

	/** Onde um Mestre de passagem acamparia por volta deste ponto (null = nenhum lugar serve). */
	public static @Nullable BlockPos acamparia(ServerLevel mundo, int x, int z) {
		final Acampamento.Campo c = Acampamento.procurar(mundo, x, z, 4, mundo.getRandom());
		return c == null ? null : c.fogueira();
	}
}
