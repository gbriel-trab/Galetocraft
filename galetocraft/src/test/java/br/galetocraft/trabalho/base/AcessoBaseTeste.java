package br.galetocraft.trabalho.base;

import java.util.Map;
import java.util.UUID;

/** As provas de fora do pacote perguntam por aqui. */
public final class AcessoBaseTeste {
	private AcessoBaseTeste() {}

	public static UUID doDia(Map<UUID, Integer> suor, UUID ontem) {
		return Expediente.escolher(suor, ontem);
	}
}
