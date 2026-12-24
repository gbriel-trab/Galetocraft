package br.galetocraft.client.mapa;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.galetocraft.mapa.Lugares.Lugar;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

class MarcoTest {
	private static Marco em(String tipo, int x, String nome) {
		return Marco.de(new Lugar(tipo, Level.OVERWORLD, new BlockPos(x, 64, 0), Component.literal(nome)));
	}

	/** O lugar deles vem de novo a cada dois segundos, uns passos adiante: quem os segue no mapa não pode perdê-los por isso. */
	@Test
	void quemAndaContinuaOMesmo() {
		for (String tipo : new String[] { "galista", "mascate" }) {
			assertTrue(em(tipo, 40, "Seu Zuza").mesmo(em(tipo, 36, "Seu Zuza")), tipo + " que andou");
			assertFalse(em(tipo, 40, "Seu Zuza").mesmo(em(tipo, 36, "Dona Nenê")), tipo + " que é outra pessoa");
		}
	}

	@Test
	void oQueFicaParadoValePeloLugar() {
		assertTrue(em("vila", 40, "Uma vila").mesmo(em("vila", 40, "Curral da Lua")), "mudou só o nome");
		assertFalse(em("poleiro", 40, "Seu poleiro").mesmo(em("poleiro", 41, "Seu poleiro")), "dois poleiros têm o mesmo nome");
		assertFalse(em("vila", 40, "Curral da Lua").mesmo(em("mestre", 40, "Curral da Lua")));
		assertFalse(em("vila", 40, "Curral da Lua").mesmo(null));
		final Marco noNether = Marco.de(new Lugar("poleiro", Level.NETHER, new BlockPos(40, 64, 0), Component.literal("Seu poleiro")));
		assertFalse(em("poleiro", 40, "Seu poleiro").mesmo(noNether), "o mesmo ponto em outra dimensão é outro lugar");
	}
}
