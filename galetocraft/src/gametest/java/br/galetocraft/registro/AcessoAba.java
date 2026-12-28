package br.galetocraft.registro;

import java.util.List;

import net.minecraft.resources.Identifier;

/** Abre às cenas de teste a lista da aba do criativo. */
public final class AcessoAba {
	private AcessoAba() {}

	public static List<Identifier> quemSumiu() {
		return AbaDoMod.quemSumiu();
	}
}
