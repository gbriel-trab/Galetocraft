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
		return rodar(palco, cena);
	}

	/** Sem limpar nada antes: a cena quer o mundo como ele abriu, com o jogador onde ficou. */
	public static List<String> comoAbriu(ClientGameTestContext contexto, TestServerContext servidor, String nome, CenaNoJogo cena) {
		return rodar(new Palco(contexto, servidor, nome), cena);
	}

	private static List<String> rodar(Palco palco, CenaNoJogo cena) {
		final String lingua = palco.noCliente(mc -> mc.options.languageCode);
		try {
			cena.rodar(palco);
		} catch (Exception | AssertionError e) {
			e.printStackTrace(System.out);
			palco.conferir(false, "a cena parou no meio: " + e);
			palco.foto("parou");
		}
		palco.lingua(lingua); // a cena que parou no meio podia estar em outra
		return palco.falhas();
	}
}
