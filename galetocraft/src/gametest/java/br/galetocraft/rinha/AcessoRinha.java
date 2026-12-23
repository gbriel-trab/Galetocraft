package br.galetocraft.rinha;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;

/** Abre às cenas de teste (que ficam em outro pacote) o que a Rinha guarda para si. */
public final class AcessoRinha {
	private AcessoRinha() {}

	/**
	 * Para a luta que a cena precisa vencer não depender da sorte: quando só sobrou um de pé no time do jogador, ele volta a ter
	 * o Vigor inteiro. (Contra um Mestre no nível 50, os três podiam cair antes de acertar o último golpe.)
	 */
	public static void socorrerUltimo(ServerPlayer p) {
		final Rinha r = rinha(p);
		final List<Combatente> dePe = r == null ? List.of() : r.meus.stream().filter(Combatente::vivo).toList();
		if (dePe.size() == 1 && r.meus.size() > 1)
			dePe.get(0).hp = dePe.get(0).hpMax;
	}

	/** Todos de pé com o Vigor e o fôlego cheios, para a cena mostrar um golpe atrás do outro sem ninguém cair. */
	public static void descansarTodos(ServerPlayer p) {
		final Rinha r = rinha(p);
		if (r != null)
			java.util.stream.Stream.of(r.meus, r.advs).flatMap(List::stream).filter(Combatente::vivo).forEach(c -> {
				c.hp = c.hpMax;
				c.energia = 100;
			});
	}

	/** Quanto o clima e o santuário da Rinha dão a um golpe deste elemento (0,25 = +25%). */
	public static double bonusDoCampo(ServerPlayer p, br.galetocraft.dados.Elemento golpe) {
		return rinha(p).campo.bonusDano(golpe);
	}

	@SuppressWarnings("unchecked")
	private static Rinha rinha(ServerPlayer p) {
		try {
			final var campo = GerenciadorRinhas.class.getDeclaredField("RINHAS");
			campo.setAccessible(true);
			return ((Map<UUID, Rinha>) campo.get(null)).get(p.getUUID());
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}
}
