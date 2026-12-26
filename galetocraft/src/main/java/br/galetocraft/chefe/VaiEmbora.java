package br.galetocraft.chefe;

import br.galetocraft.entidade.GaloEntity;
import org.jspecify.annotations.Nullable;

/** Um galeto que já acabou o que tinha para fazer ali: ele se levanta, canta (se tem por quê) e vai para o mato, sem pressa. */
final class VaiEmbora {
	/** Em ticks, desde que acabou. */
	private static final int LEVANTA = 20, CANTA = 50, VAI = 130;

	private @Nullable GaloEntity quem;
	private int faz;
	private boolean canta;

	/** @param g o corpo, que daqui em diante é só dele mesmo; null = não havia nenhum por perto */
	void comecar(@Nullable GaloEntity g, boolean cantando) {
		quem = g;
		faz = 0;
		canta = cantando;
	}

	/** Em cada tick. */
	void tick() {
		if (quem == null)
			return;
		faz++;
		if (quem.isRemoved())
			quem = null;
		else if (faz == LEVANTA) {
			quem.setDormindo(false);
			quem.setDeitado(false);
		} else if (faz == CANTA && canta)
			quem.cantar();
		else if (faz == VAI) {
			quem.irEmbora();
			quem.setShiftKeyDown(true); // sem pressa: ele não está com medo de ninguém
			quem = null;
		}
	}

	void esquecer() {
		quem = null;
	}
}
