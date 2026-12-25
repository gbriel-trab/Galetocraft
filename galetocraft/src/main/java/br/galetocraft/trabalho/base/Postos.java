package br.galetocraft.trabalho.base;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Os postos carregados agora, para a base achar os seus sem varrer o mundo. */
public final class Postos {
	/** Mexer num bloco pode carregar outro pedaço de mundo no meio de uma volta por todos: por isso a volta anda por uma cópia. */
	private static final Set<PostoMemoria> CARREGADOS = new CopyOnWriteArraySet<>();

	private Postos() {}

	public static void registrar() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((b, mundo) -> {
			if (b instanceof PostoMemoria p)
				CARREGADOS.add(p);
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((b, mundo) -> {
			if (b instanceof PostoMemoria p)
				CARREGADOS.remove(p);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> CARREGADOS.clear());
	}

	/** Os postos deste dono até {@code raio} blocos para os lados e {@code altura} para cima e para baixo, do mais perto para o mais longe. */
	public static List<PostoMemoria> perto(ServerLevel mundo, BlockPos centro, int raio, int altura, UUID dono) {
		return CARREGADOS.stream().filter(p -> !p.isRemoved() && p.getLevel() == mundo && dono.equals(p.dono())
				&& Math.abs(p.getBlockPos().getX() - centro.getX()) <= raio && Math.abs(p.getBlockPos().getZ() - centro.getZ()) <= raio
				&& Math.abs(p.getBlockPos().getY() - centro.getY()) <= altura)
				.sorted(Comparator.<PostoMemoria>comparingDouble(p -> p.getBlockPos().distSqr(centro)).thenComparing(p -> p.getBlockPos())).toList();
	}
}
