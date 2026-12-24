package br.galetocraft.client.tela;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** O bilhete "Agora": a que fogueira de Mestre ele manda ir. */
class AgoraTest {
	private static Lugar lugar(String tipo, Component nome) {
		return new Lugar(tipo, Level.OVERWORLD, BlockPos.ZERO, nome);
	}

	/** O Mestre fica acampado mais uns dias depois de perder: o bilhete não manda voltar a ele atrás da pluma que falta. */
	@Test
	void aFogueiraDeQuemJaDeuPlumaNaoServe() {
		final Lugar braseiro = lugar("mestre", Textos.t("mapa.lugar.mestre", Mestres.nome("braseiro"))), mare = lugar("mestre", Textos.t("mapa.lugar.mestre", Mestres.nome("mare")));
		assertTrue(Agora.fogueiraQueServe(braseiro, List.of()));
		assertFalse(Agora.fogueiraQueServe(braseiro, List.of("mare", "braseiro")));
		assertTrue(Agora.fogueiraQueServe(mare, List.of("braseiro")));
		assertTrue(Agora.fogueiraQueServe(lugar("mestre", Textos.t("mapa.lugar.mestre.quem")), List.of("braseiro", "mare")), "de longe não se sabe de quem é: vale ir ver");
		assertFalse(Agora.fogueiraQueServe(lugar("vila", Textos.t("mapa.lugar.mestre.quem")), List.of()));
	}
}
