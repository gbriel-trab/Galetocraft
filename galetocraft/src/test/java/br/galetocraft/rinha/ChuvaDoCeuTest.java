package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** A chuva de verdade entra na Rinha: quem fica de fora e o que ela muda desde a primeira rodada. (O céu é da cena ChuvaNaRinha.) */
class ChuvaDoCeuTest {
	private static EquipeTreinador.Guardado galeto(String especie) {
		SimuladorRinha.ligarRegistros();
		return new EquipeTreinador.Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(5), 10));
	}

	private static EquipeTreinador.Guardado lutou(EquipeTreinador.Guardado g, boolean venceu) {
		return g.comMemoria(g.memoria().comRinha(venceu));
	}

	@Test
	void primeiraRinhaEAQueNenhumGaletoDeleLutou() {
		final var a = galeto("taturico");
		final var b = galeto("axococo");
		assertTrue(ChuvaDoCeu.primeira(new EquipeTreinador(List.of(), List.of(), true, true)));
		assertTrue(ChuvaDoCeu.primeira(new EquipeTreinador(List.of(a, b), List.of(), true, true)));
		assertFalse(ChuvaDoCeu.primeira(new EquipeTreinador(List.of(a, lutou(b, true)), List.of(), true, true)));
		assertFalse(ChuvaDoCeu.primeira(new EquipeTreinador(List.of(a), List.of(lutou(b, false)), true, true)), "derrota conta, e o que está guardado no Plantel também");
	}

	private static Cena naChuva(String meu, String dele) {
		final Cena c = new Cena(meu, dele);
		c.rinha.campo.invocar("chuva");
		return c;
	}

	@Test
	void aguaBateMaisEFogoMenosPorCincoRodadas() {
		final int seco = new Cena("cocorrego", "espinhoco").uso("G020");
		final Cena c = naChuva("cocorrego", "espinhoco");
		assertEquals(seco * 1.25, c.uso("G020"), 1.3, "Água +25% já na primeira rodada");
		assertEquals(0.1, c.rinha.campo.bonusDano(Elemento.ELETRICO), 1e-9);
		assertEquals(-0.25, c.rinha.campo.bonusDano(Elemento.FOGO), 1e-9);
		for (int falta = 5; falta > 0; falta--) {
			assertEquals(falta, c.rinha.campo.rodadas("chuva"));
			c.descansar();
			c.fimDaRodada();
		}
		assertNull(c.rinha.campo.clima, "depois de 5 rodadas a Chuva da Rinha acaba, mesmo chovendo lá fora");
	}

	@Test
	void cocorregoEAxococoSeRecuperamDesdeAPrimeiraRodada() {
		final int[] seco = recuperam(new Cena("cocorrego", "axococo")), chuva = recuperam(naChuva("cocorrego", "axococo"));
		assertEquals(0, seco[0]);
		assertTrue(chuva[0] > 0, "Cocórrego: 5% do Vigor no fim da primeira rodada");
		assertTrue(chuva[1] > seco[1] * 1.8, "Axococó: guarda o dobro para se curar na reserva: " + seco[1] + " e " + chuva[1]);
	}

	/** {o que o Cocórrego recupera na primeira rodada, o que o Axococó guarda para se curar depois de um golpe}. */
	private static int[] recuperam(Cena c) {
		c.eu().hp /= 2;
		c.uso("G031");
		final int antes = c.eu().hp, guardou = c.ele().reservaCura;
		c.ele().hp = c.ele().hpMax;
		c.fimDaRodada();
		return new int[] { c.eu().hp - antes, guardou };
	}
}
