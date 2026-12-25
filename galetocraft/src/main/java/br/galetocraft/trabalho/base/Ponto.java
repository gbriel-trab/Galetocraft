package br.galetocraft.trabalho.base;

import br.galetocraft.trabalho.Talento;
import net.minecraft.world.phys.Vec3;

/** Um lugar em que um galeto trabalha à vista de todos: um posto da base, ou qualquer outro (a banca da vila, o forno do padeiro). */
public interface Ponto {
	Talento talento();

	/** Para onde quem trabalha aqui olha. */
	Vec3 foco();

	/** Perto de onde ele fica. */
	default Vec3 perto() {
		return foco();
	}

	/** Há o que fazer agora? Senão ele espera ao lado. */
	default boolean trabalhando() {
		return true;
	}

	/** É neste tick que sai um golpe? */
	default boolean golpe(long agora) {
		return agora % 40 == 0;
	}
}
