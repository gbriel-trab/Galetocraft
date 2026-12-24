package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteDosSete;
import br.galetocraft.mestre.Plumas;
import net.minecraft.world.item.Items;

/** A Noite dos sete quando não corre bem: sem as plumas, sem lugar, derrota, sair no meio, morrer, ir longe e perder a hora. */
@SuppressWarnings("UnstableApiUsage")
public final class SeteCasosCena implements CenaNoJogo {
	@Override
	public void rodar(Palco palco) {
		pedidosQueNaoValem(palco);
		perdeuAHora(palco);
		derrota(palco);
		longe(palco);
		morte(palco);
		fugaEQueda(palco);
	}

	private static void pedidosQueNaoValem(Palco palco) {
		NoiteCena.comAsSete(palco);
		palco.bando(NoiteCena.BANDO);
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, List.of("mare", "braseiro")));
		palco.conferir(!palco.noServidor(NoiteDosSete::chamar), "sem as sete plumas não dá para chamar");
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, List.copyOf(Plumas.MESTRES)));
		palco.comando("fill -40 -60 -40 40 -60 40 minecraft:water");
		palco.esperar(3);
		palco.conferir(!palco.noServidor(NoiteDosSete::chamar), "no meio da água não cabe a roda");
		palco.comando("fill -40 -60 -40 40 -60 40 minecraft:air");
		palco.esperar(3);
		palco.conferir(palco.noServidor(NoiteDosSete::chamar), "no chão aberto cabe");
		palco.conferir(!palco.noServidor(NoiteDosSete::chamar), "chamar duas vezes não vale");
	}

	/** Marcou e foi para longe a noite toda: o combinado cai, com aviso, e dá para chamar de novo. */
	private static void perdeuAHora(Palco palco) {
		PlumasCena.ouvir();
		palco.comando("tp @p 300 -60 300");
		palco.comando("time set midnight");
		palco.esperar(60);
		palco.conferirIgual("", NoiteCena.fase(palco), "longe do lugar combinado, ninguém chega");
		palco.comando("time set 23900");
		palco.esperar(30);
		palco.conferirIgual(1L, PlumasCena.leu(palco, "noite.desencontro"), "e ele fica sabendo do desencontro");
		palco.conferirIgual(NoiteDosSete.Situacao.LIVRE, palco.noServidor(NoiteDosSete::situacao), "a noite perdida não gasta a vez");
	}

	/** Chama já de noite e espera a tela da primeira luta. */
	private static List<UUID> ateAEscolha(Palco palco) {
		NoiteCena.comAsSete(palco);
		final List<UUID> ids = palco.bando(NoiteCena.BANDO);
		palco.comando("time set midnight");
		palco.esperar(3);
		palco.conferir(palco.noServidor(NoiteDosSete::chamar), "de noite também dá para chamar");
		palco.conferir(NoiteCena.ateAFase(palco, "RODA", 400), "eles chegam em seguida");
		palco.conferir(NoiteCena.ateAFase(palco, "ESPERA", 900), "e vem o desafio");
		palco.esperar(3);
		return ids;
	}

	private static void derrota(Palco palco) {
		final List<UUID> ids = ateAEscolha(palco);
		palco.fazerNoCliente(mc -> mc.screen.onClose());
		palco.fazerNoServidor(p -> {
			NoiteDosSete.testeLutar(p, List.of());
			NoiteDosSete.testeLutar(p, List.of(UUID.randomUUID()));
			NoiteDosSete.testeLutar(p, List.of(ids.get(0), ids.get(0)));
		});
		palco.conferirIgual("ESPERA", NoiteCena.fase(palco), "time vazio, de outro ou repetido não vale");
		palco.fazerNoServidor(p -> NoiteDosSete.testeLutar(p, List.of(ids.get(0))));
		NoiteCena.lutar(palco, 0, false, 1);
		palco.conferir(NoiteCena.ateAFase(palco, "ADEUS", 200), "perdeu uma, eles se despedem");
		palco.foto("respeito");
		palco.conferir(palco.noServidor(p -> !p.getInventory().contains(s -> s.is(Items.WRITTEN_BOOK))), "sem cordel desta vez");
		palco.conferir(palco.esperarAte(500, () -> "".equals(NoiteCena.fase(palco))), "e vão embora");
		NoiteCena.limpo(palco, "depois da derrota");
	}

	private static void longe(Palco palco) {
		ateAEscolha(palco);
		PlumasCena.ouvir();
		palco.comando("tp @p 100 -60 0.5");
		palco.esperar(5);
		palco.conferirIgual(1L, PlumasCena.leu(palco, "noite.desfeita"), "ir longe avisa que a noite acabou");
		palco.comando("tp @p 0.5 -60 0.5");
		palco.esperar(5);
		palco.conferir(!"TelaNoite".equals(palco.tela()), "a tela da escolha fecha sozinha");
		NoiteCena.limpo(palco, "longe");
	}

	private static void morte(Palco palco) {
		ateAEscolha(palco);
		palco.comando("kill @p");
		palco.esperar(25);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(25);
		NoiteCena.limpo(palco, "morte");
	}

	/** Fugir no meio da luta conta como perder; e um Mestre que some (outro mod, um comando) não prende ninguém. */
	private static void fugaEQueda(Palco palco) {
		final List<UUID> ids = ateAEscolha(palco);
		palco.fazerNoServidor(p -> NoiteDosSete.testeLutar(p, ids.subList(0, 3)));
		palco.conferir(palco.esperarAte(200, () -> "TelaRinha".equals(palco.tela())), "a luta começa");
		palco.esperar(40);
		palco.fazerNoServidor(p -> NoiteCena.mestres(p).stream().filter(MestreEntity::sentado).findFirst().ifPresent(MestreEntity::discard));
		palco.esperar(5);
		palco.conferirIgual("", NoiteCena.fase(palco), "sumiu um Mestre: a noite se desfaz");
		PlumasCena.fugir(palco);
		palco.esperar(160);
		NoiteCena.limpo(palco, "Mestre que some no meio da luta");
		palco.conferir(palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emRinha(p)), "e o jogador está livre");
	}
}
