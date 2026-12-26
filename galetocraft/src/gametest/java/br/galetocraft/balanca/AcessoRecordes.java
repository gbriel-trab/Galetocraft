package br.galetocraft.balanca;

import java.util.List;

import br.galetocraft.balanca.Recordes.Linha;
import br.galetocraft.dados.DadosGaletocraft;
import net.minecraft.server.level.ServerLevel;

/** Abre às cenas o livro da balança. */
public final class AcessoRecordes {
	private AcessoRecordes() {}

	public static Linha linha(ServerLevel mundo, String especie) {
		return Recordes.de(mundo).linha(DadosGaletocraft.get().especie(especie), mundo.getSeed());
	}

	public static List<Linha> todas(ServerLevel mundo) {
		return Recordes.de(mundo).todas(mundo.getSeed());
	}

	/** O mundo volta a ter só as marcas da gente das vilas. */
	public static void esquecer(ServerLevel mundo) {
		Recordes.de(mundo).esquecer();
	}
}
