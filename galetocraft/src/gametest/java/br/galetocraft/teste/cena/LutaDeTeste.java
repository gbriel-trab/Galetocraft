package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;

import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;

/** Jogar uma Rinha inteira numa cena de teste: pela tecla R e pela tela, como o jogador faz. */
final class LutaDeTeste {
	private LutaDeTeste() {}

	/** Põe um indomado ("taturico:12") na frente do jogador e lança o primeiro do bando com a tecla R. Devolve se a tela abriu. */
	static boolean contraIndomado(Palco palco, String especieENivel) {
		final String[] g = especieENivel.split(":");
		palco.comando("tp @p 0.5 -60 -4 0 10");
		palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s 0.5 -60 4 {Rotation:[180f,0f],NoAI:1b}", g[0]));
		palco.esperar(10);
		palco.fazerNoServidor(p -> indomados(p).forEach(e -> e.definirIndividuo(Individuo.novo(DadosGaletocraft.get().especie(g[0]), p.getRandom(), Integer.parseInt(g[1])))));
		descansados(palco);
		return lancar(palco);
	}

	/** O Bando inteiro (o Vigor fica de uma luta do mato para a outra) e sem o convite de evoluir na frente da tela. */
	private static void descansados(Palco palco) {
		palco.fazerNoServidor(br.galetocraft.cura.Saude::curar);
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof br.galetocraft.client.tela.TelaEvolucao)
				mc.setScreen(null);
		});
	}

	/** Põe o indomado na mira de quem já está no lugar (montado, por exemplo) e lança, sem mover o jogador. */
	static boolean lancarNoIndomado(Palco palco, String especieENivel) {
		final String[] g = especieENivel.split(":");
		palco.comando(String.format(Locale.ROOT, "execute at @p rotated ~ 0 positioned ^ ^ ^7 run summon galetocraft:%s ~ -60 ~ {NoAI:1b}", g[0]));
		palco.esperar(8);
		palco.fazerNoServidor(p -> {
			final GaloEntity e = indomados(p).getFirst();
			e.definirIndividuo(Individuo.novo(DadosGaletocraft.get().especie(g[0]), p.getRandom(), Integer.parseInt(g[1])));
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getEyePosition());
		});
		palco.esperar(4);
		descansados(palco);
		return lancar(palco);
	}

	/**
	 * Tecla R no galeto da mira. A luta de antes pode ter rendido um nome de guerra: a tábua dele sobe quando o jogador sossega, às
	 * vezes bem na hora da tecla. Aí ela sai da frente, como quem responde depois, e a tecla vai de novo.
	 */
	static boolean lancar(Palco palco) {
		pularFesta(palco);
		for (int vez = 0; vez < 3; vez++) {
			palco.fazerNoCliente(mc -> {
				TelaNome.ouvir(null);
				if (mc.screen instanceof TelaNome t)
					t.onClose();
			});
			palco.esperar(2); // no tique em que uma tela fecha (esta ou a de evoluir), a tecla de lançar ainda não vale
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
			if (!palco.esperarAte(60, () -> List.of("TelaRinha", "TelaNome").contains(palco.tela())))
				break;
			if (palco.tela().equals("TelaRinha")) {
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
				return true;
			}
		}
		palco.log("a Rinha não abriu: na tela, " + palco.tela() + "; indomados " + palco.noServidor(p -> indomados(p).stream().map(GaloEntity::especie).toList()));
		return false;
	}

	/** Se a festa de uma Rinha ainda corre, a tecla R a pula (com uma Lenda tonta e uma Pena na mochila, é preciso repetir). Devolve se acabou. */
	static boolean pularFesta(Palco palco) {
		for (int vez = 0; vez < 4 && palco.noServidor(GerenciadorRinhas::emCena); vez++) {
			palco.fazerNoCliente(mc -> {
				TelaNome.ouvir(null);
				if (mc.screen instanceof TelaNome t)
					t.onClose();
			});
			palco.esperar(2);
			palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
			palco.esperarAte(14, () -> !palco.noServidor(GerenciadorRinhas::emCena));
		}
		return !palco.noServidor(GerenciadorRinhas::emCena);
	}

	static List<GaloEntity> indomados(ServerPlayer p) {
		return Palco.galetos(p).stream().filter(GaloEntity::selvagem).toList();
	}

	/** Liga ou desliga a Rinha acelerada (as mensagens passam rápido). */
	static void acelerar(Palco palco, boolean liga) {
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.acelerarSempre(liga);
		});
	}

	/** Espera a vez do jogador. Devolve false se a tela da Rinha fechou. */
	static boolean suaVez(Palco palco) {
		palco.esperarAte(900, () -> palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()));
		if (!palco.tela().equals("TelaRinha"))
			return false;
		final TelaRinha tela = palco.noCliente(mc -> (TelaRinha) mc.screen);
		if (tela != CONFERIDA.get()) {
			CONFERIDA = new java.lang.ref.WeakReference<>(tela);
			doLadoDele(palco);
		}
		return true;
	}

	/** A última Rinha em que o lado foi conferido. */
	private static java.lang.ref.WeakReference<TelaRinha> CONFERIDA = new java.lang.ref.WeakReference<>(null);

	/** Em toda Rinha o seu galeto aparece à esquerda do outro, do lado do cartão dele, e os dois cabem na tela. */
	private static void doLadoDele(Palco palco) {
		final double[] g = palco.noServidor(AcessoRinha::naTela);
		if (g[0] >= g[1] || g[0] < -45 || g[1] > 45)
			palco.conferir(false, "o seu galeto à esquerda e o outro à direita, os dois na tela: " + Math.round(g[0]) + "° e " + Math.round(g[1]) + "°");
	}

	/** Joga até a tela fechar. Para vencer, o adversário fica com 1 de Vigor a cada rodada; para perder, os seus. */
	static void ateOFim(Palco palco, boolean vencer) {
		for (int rodada = 0; rodada < 60 && suaVez(palco); rodada++) {
			palco.fazerNoServidor(p -> {
				if (vencer) {
					GerenciadorRinhas.testeEnfraquecerAdversario(p);
					AcessoRinha.socorrerUltimo(p);
				} else
					GerenciadorRinhas.testeEnfraquecerSeus(p);
			});
			jogar(palco, vencer);
			palco.esperar(2);
		}
	}

	/** Vence e para no instante em que o último cai, com as mensagens da vitória ainda na tela. */
	static boolean ateDecidir(Palco palco) {
		for (int rodada = 0; rodada < 60 && suaVez(palco); rodada++) {
			palco.fazerNoServidor(p -> {
				GerenciadorRinhas.testeEnfraquecerAdversario(p);
				AcessoRinha.socorrerUltimo(p);
			});
			jogar(palco, true);
			palco.esperarAte(900, () -> palco.noServidor(AcessoRinha::decidida) || palco.noCliente(mc -> !(mc.screen instanceof TelaRinha t) || !t.aguardando()));
			if (palco.noServidor(AcessoRinha::decidida))
				return true;
		}
		return false;
	}

	/** Uma rodada: a troca, se alguém caiu; senão o golpe mais forte (ou, sem atacar, a Concentração). */
	static void jogar(Palco palco, boolean atacar) {
		palco.fazerNoCliente(mc -> {
			if (!(mc.screen instanceof TelaRinha t))
				return;
			final JsonObject e = t.estado();
			if (e.get("trocaObrigatoria").getAsBoolean()) {
				final JsonArray eq = e.getAsJsonArray("equipe");
				for (int i = 0; i < eq.size(); i++)
					if (eq.get(i).getAsJsonObject().get("hp").getAsInt() > 0) {
						t.enviar("troca", i);
						return;
					}
			}
			final JsonArray gs = e.getAsJsonArray("golpes");
			int melhor = 0, poder = -1;
			for (int i = 0; i < gs.size(); i++) {
				final JsonObject g = gs.get(i).getAsJsonObject();
				final int p = atacar ? g.get("poder").getAsInt() : -g.get("poder").getAsInt() - 1 + (g.get("energia").getAsInt() == 0 ? 1000 : 0);
				if (g.get("pode").getAsBoolean() && p > poder) {
					poder = p;
					melhor = i;
				}
			}
			t.enviar("golpe", melhor);
		});
	}
}
