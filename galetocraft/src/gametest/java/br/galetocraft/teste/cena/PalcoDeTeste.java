package br.galetocraft.teste.cena;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;

/** Arma o palco de uma cena, roda e devolve o que deu errado. */
@SuppressWarnings("UnstableApiUsage")
public final class PalcoDeTeste {
	private PalcoDeTeste() {}

	public static List<String> rodar(ClientGameTestContext contexto, TestServerContext servidor, String nome, CenaNoJogo cena) {
		final Palco palco = new Palco(contexto, servidor, nome);
		palco.limpar();
		try {
			cena.rodar(palco);
		} catch (Exception | AssertionError e) {
			e.printStackTrace(System.out);
			palco.conferir(false, "a cena parou no meio: " + e);
			palco.foto("parou");
		}
		return palco.falhas();
	}
}
