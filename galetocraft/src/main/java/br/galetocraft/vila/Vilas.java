package br.galetocraft.vila;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** As vilas do mod: onde nascem, quem mora nelas e o dia de cada um. */
public final class Vilas {
	private Vilas() {}

	public static void registrar() {
		PovoEntity.registrar();
		Estrada.registrar();
	}

	/** A vila mais perto deste lugar, até {@code raio} blocos, sem gerar terreno; null se não há nenhuma. */
	public static @Nullable Vila maisPerto(ServerLevel mundo, BlockPos daqui, int raio) {
		return null;
	}
}
