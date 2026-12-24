package br.galetocraft.teste.cena;

import java.util.UUID;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.ContaDaPena;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/** A Pena de Captura nas cenas: quem decide se ela pega é a cena, e não a sorte. O que é certo ou impossível continua sendo. */
final class PenaNoPalco {
	private PenaNoPalco() {}

	/** De agora em diante, toda tentativa que tem alguma chance dá nisto (null = a sorte volta a valer). */
	static void sorte(Palco palco, Boolean pega) {
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = pega == null ? null : chance -> pega);
	}

	/** Usa neste galeto a Pena que está na mão, com o resultado combinado, e espera ele sair. Devolve se a tentativa começou. */
	static boolean usar(Palco palco, UUID alvo, boolean pega) {
		sorte(palco, pega);
		final boolean comecou = palco.noServidor(p -> tentar(p, RinhaNoPalco.achar(p, alvo)));
		if (comecou)
			resultado(palco);
		sorte(palco, null);
		return comecou;
	}

	/** Uma tentativa com a Pena da mão, na hora, sem esperar o resultado. */
	static boolean tentar(ServerPlayer p, GaloEntity alvo) {
		p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(p.getItemInHand(InteractionHand.MAIN_HAND)));
		return CapturaPena.tentar(p, p.getItemInHand(InteractionHand.MAIN_HAND), alvo);
	}

	/** O tempo do rubi pulsar e, se ele escapou, de se sacudir e sair correndo. */
	static void resultado(Palco palco) {
		palco.esperar(ContaDaPena.SUSPENSE + 24);
	}

	/** Na vez do jogador: cansa o adversário e usa a Pena de Captura, que pega. Devolve se a Rinha acabou. */
	static boolean pegarNaRinha(Palco palco) {
		if (!LutaDeTeste.suaVez(palco))
			return false;
		sorte(palco, true);
		palco.fazerNoServidor(GerenciadorRinhas::testeEnfraquecerAdversario);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", 0));
		final boolean acabou = palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p)));
		sorte(palco, null);
		return acabou;
	}
}
