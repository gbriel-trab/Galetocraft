package br.galetocraft.chefe;

import java.util.Map;
import java.util.Optional;

import br.galetocraft.entidade.GaloEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** O que as cenas precisam ver das casas que moram nas vilas. */
public final class AcessoCasa {
	private AcessoCasa() {}

	/** Praça da vila → onde a casa dela mora (vazio = ainda não escolheu). */
	public static Map<BlockPos, Optional<BlockPos>> nasVilas(ServerLevel mundo) {
		return CasasNasVilas.testeTodas(mundo);
	}

	public static @Nullable GaloEntity daVila(BlockPos praca) {
		return CasasNasVilas.testeCorpo(praca);
	}
}
