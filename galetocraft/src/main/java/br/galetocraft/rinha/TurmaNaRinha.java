package br.galetocraft.rinha;

import java.util.LinkedHashMap;
import java.util.Map;

import br.galetocraft.efeito.Miudos;
import br.galetocraft.entidade.GaloEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A turma do mato que topou a briga junto: um em campo e os outros esperando logo atrás dele, todos de verdade, com o corpo que já
 * tinham no mundo. Quem cai corre para o mato, e entra o seguinte. Quem sobra quando a Rinha acaba volta à vida dele.
 */
final class TurmaNaRinha {
	private final Map<Combatente, GaloEntity> corpos = new LinkedHashMap<>();

	void entra(Combatente c, GaloEntity corpo) {
		corpos.put(c, corpo);
		corpo.definirEmRinha(true);
	}

	/** Alguém que ainda está de pé sumiu do mundo no meio da luta. */
	boolean falta() {
		return corpos.entrySet().stream().anyMatch(e -> e.getKey().vivo() && !e.getValue().isAlive());
	}

	/** Este entra em campo no lugar do que estava lá, que vai esperar a vez (ou some no mato, se caiu). Null se ele não é da turma. */
	@Nullable GaloEntity trocar(GaloEntity sai, Combatente entra, Vec3 campo) {
		final GaloEntity novo = corpos.get(entra);
		if (novo == null || !novo.isAlive())
			return null;
		final Vec3 espera = novo.position();
		final boolean caiu = corpos.entrySet().stream().anyMatch(e -> e.getValue() == sai && !e.getKey().vivo());
		if (caiu)
			sai.discard();
		else
			sai.setPos(espera);
		novo.setPos(campo);
		particulas(novo);
		return novo;
	}

	/** A Rinha acabou: quem esperava a vez fica livre onde está. */
	void soltar(@Nullable GaloEntity emCampo) {
		for (GaloEntity g : corpos.values())
			if (g != emCampo && g.isAlive())
				g.definirEmRinha(false);
	}

	private static void particulas(GaloEntity g) {
		if (g.level() instanceof net.minecraft.server.level.ServerLevel mundo)
			mundo.sendParticles(Miudos.NUVEM, g.getX(), g.getY() + 0.6, g.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
	}
}
