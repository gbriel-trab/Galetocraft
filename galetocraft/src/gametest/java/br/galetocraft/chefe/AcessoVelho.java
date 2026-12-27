package br.galetocraft.chefe;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Um velho do Fim só para a foto: sentado aqui, em qualquer mundo, sem ser o de verdade. */
public final class AcessoVelho {
	private AcessoVelho() {}

	public static VelhoEntity sentado(ServerLevel mundo, BlockPos onde, float giro) {
		final VelhoEntity v = new VelhoEntity(VelhoEntity.TIPO, mundo);
		v.morar(onde, giro);
		v.sentarSe();
		mundo.addFreshEntity(v);
		return v;
	}
}
