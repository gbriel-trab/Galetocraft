package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.rinha.AcessoRinha;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * As passivas numa Rinha de verdade, do jeito que quem joga vê: o que a tela conta e como a barra de Vigor anda, tique a tique.
 * GALETO_PASSIVA=renasce… roda só estas partes; GALETO_FOTO=sim fotografa a rodada inteira.
 */
public final class PassivasCena implements CenaNoJogo {
	private static final boolean FOTOS = System.getenv("GALETO_FOTO") != null;

	@Override
	public void rodar(Palco palco) {
		final String so = System.getenv().getOrDefault("GALETO_PASSIVA", "");
		if (so.isEmpty() || so.contains("renasce"))
			renasce(palco);
	}

	/** Uma linha do que passou na tela: em que tique, o que dizia e as duas barras. */
	private record Visto(int tique, String fala, int meu, int dele) {}

	/** Usa o golpe e segue a tela até a vez voltar (ou a Rinha fechar), anotando cada mudança. */
	private static List<Visto> rodada(Palco palco, String nome, boolean atacar) {
		final List<Visto> visto = new ArrayList<>();
		LutaDeTeste.jogar(palco, atacar);
		for (int t = 0; t < 700; t++) {
			final JsonObject e = palco.noCliente(mc -> mc.screen instanceof TelaRinha r ? r.estado() : null);
			if (e == null)
				break;
			final JsonArray log = e.getAsJsonArray("log");
			final Visto v = new Visto(t, log.isEmpty() ? "" : log.get(log.size() - 1).getAsString(), e.getAsJsonObject("meu").get("hp").getAsInt(), e.getAsJsonObject("adv").get("hp").getAsInt());
			final Visto antes = visto.isEmpty() ? null : visto.getLast();
			if (antes == null || !antes.fala().equals(v.fala()) || antes.meu() != v.meu() || antes.dele() != v.dele()) {
				visto.add(v);
				palco.log(String.format(Locale.ROOT, "%s tique %3d | meu %4d | dele %4d | %s", nome, t, v.meu(), v.dele(), v.fala()));
			}
			if (FOTOS && t % 6 == 0)
				palco.foto(String.format(Locale.ROOT, "%s_%03d", nome, t));
			if (t > 3 && !e.get("reproduzindo").getAsBoolean() && !palco.noCliente(mc -> mc.screen instanceof TelaRinha r && r.aguardando()))
				break;
			palco.esperar(1);
		}
		return visto;
	}

	/** Quem luta contra quem, com o adversário fazendo só o que a prova pede. */
	private static void lutar(Palco palco, String contra, boolean eleAtaca, String... bando) {
		palco.bando(bando);
		palco.conferir(LutaDeTeste.contraIndomado(palco, contra), bando[0] + " contra " + contra + ": a Rinha abre");
		LutaDeTeste.acelerar(palco, false);
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> AcessoRinha.obrigar(p, eleAtaca));
	}

	private static void acabar(Palco palco) {
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.suaVez(palco);
		LutaDeTeste.ateOFim(palco, false);
		palco.esperar(10);
		palco.semNinguem();
	}

	private static void renasce(Palco palco) {
		lutar(palco, "cocorak:30", true, "pirococo:30");
		palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 0, 100, null));
		palco.esperar(4);
		palco.log("antes: " + palco.noServidor(p -> AcessoRinha.passiva(p, true)));
		final List<Visto> v = rodada(palco, "renasce", true);
		palco.log("depois: " + palco.noServidor(p -> AcessoRinha.passiva(p, true)));
		palco.conferir(v.stream().anyMatch(x -> x.fala().contains("renasceu")), "a tela conta que ele renasceu");
		palco.conferir(palco.tela().equals("TelaRinha"), "e a Rinha continua");
		rodada(palco, "depois1", true);
		palco.log("depois da segunda: " + palco.tela());
		acabar(palco);
	}
}
