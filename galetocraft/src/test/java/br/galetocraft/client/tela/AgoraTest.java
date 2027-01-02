package br.galetocraft.client.tela;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** O bilhete "Agora": a que fogueira de Mestre ele manda ir, e quando ele diz que a pessoa fez de tudo. */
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
		for (String longe : List.of("granizo", "penumbra")) {
			final Lugar dele = lugar("mestre", Textos.t("mapa.lugar.mestre", Mestres.nome(longe)));
			assertTrue(Agora.fogueiraQueServe(dele, List.of("braseiro", "mare")), longe + " também pinta pluma: são nove");
			assertFalse(Agora.fogueiraQueServe(dele, List.of("braseiro", longe)), longe + " já deu a dele");
		}
		assertFalse(Agora.fogueiraQueServe(lugar("vila", Textos.t("mapa.lugar.mestre.quem")), List.of()));
	}

	/** "Você fez de tudo" ao lado de uma Caderneta com 17 de 20 seria mentira. */
	@Test
	void soEhFestaComACadernetaCompleta() {
		assertEquals(Textos.t("agora.festa"), Agora.festa(0).frase());
		assertEquals(Textos.t("agora.festa.metas.um"), Agora.festa(1).frase());
		assertEquals(Textos.t("agora.festa.metas", 3), Agora.festa(3).frase());
		assertNull(Agora.festa(3).abre(), "as metas já estão na página do bilhete");
	}
}
