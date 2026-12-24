package br.galetocraft.mapa;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Os lugares que cada jogador conhece e que o mapa mostra: fogueira de Mestre, vila, comerciante, reduto, poleiro... Cada
 * parte do jogo registra a sua {@link Fonte}; o mapa só junta e manda. O mapa nunca mostra o que o jogador não conhece: é a
 * fonte que decide isso.
 */
public final class Lugares {
	/**
	 * @param tipo o desenho do lugar no mapa: "mestre", "cadeira", "galista", "rival", "reduto", "poleiro", "vila",
	 *             "comerciante", "mascate", "queda" (onde o jogador caiu)
	 * @param nome o que aparece com o mouse em cima
	 */
	public record Lugar(String tipo, ResourceKey<Level> mundo, BlockPos onde, Component nome) {}

	@FunctionalInterface
	public interface Fonte {
		/** Entrega os lugares deste tipo que o jogador conhece. Roda no servidor, de tempos em tempos: tem de ser rápido. */
		void juntar(ServerPlayer jogador, Consumer<Lugar> saida);
	}

	private static final List<Fonte> FONTES = new ArrayList<>();

	private Lugares() {}

	public static void fonte(Fonte f) {
		FONTES.add(f);
	}

	/** Tudo o que este jogador conhece agora. */
	public static List<Lugar> de(ServerPlayer jogador) {
		final List<Lugar> l = new ArrayList<>();
		FONTES.forEach(f -> f.juntar(jogador, l::add));
		return l;
	}

	public static void registrar() {}
}
