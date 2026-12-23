package br.galetocraft.mestre;

import net.minecraft.server.level.ServerPlayer;

/** Abre para as cenas de teste o que o Mestre só mostra ao pacote dele. */
public final class AcessoMestre {
	private AcessoMestre() {}

	/** Este jogador começou a lutar com este Mestre. */
	public static void ocupar(MestreEntity m, ServerPlayer p) {
		m.treinar(p);
	}
}
