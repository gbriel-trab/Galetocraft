package br.galetocraft.meta;

import java.util.Locale;

/** O que a pessoa está com vontade de fazer agora. No Galetário, cada uma é um carimbo ao lado da ideia do compadre. */
public enum Vontade {
	LUTAR, PASSEAR, CUIDAR;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
