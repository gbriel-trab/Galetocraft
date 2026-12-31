package br.galetocraft.terra;

import java.util.List;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** O que as cenas olham por dentro das terras. */
public final class AcessoTerras {
	private AcessoTerras() {}

	public static List<Terras.Terra> emVolta(ServerLevel mundo, BlockPos onde, int quadrados) {
		return Terras.emVolta(mundo, onde, quadrados);
	}

	public static GaloEntity chefe(ServerLevel mundo, Terras.Terra t) {
		return Terras.chefeDaqui(mundo, t);
	}

	public static boolean amigo(ServerPlayer p, Terras.Terra t) {
		return Terras.amigo(p, t);
	}

	/** Passa os dias até um de invasão nesta terra. */
	public static boolean invadir(ServerLevel mundo, Terras.Terra t) {
		return Terras.testeInvadir(mundo, t);
	}

	public static void outraInvasao(ServerLevel mundo, Terras.Terra t) {
		Terras.testeOutraInvasao(mundo, t);
	}

	public static GaloEntity invasor(ServerLevel mundo, Terras.Terra t) {
		return Terras.invasorDaqui(mundo, t);
	}
}
