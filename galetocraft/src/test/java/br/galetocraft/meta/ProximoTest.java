package br.galetocraft.meta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Proximo.Caminho;
import org.junit.jupiter.api.Test;

/** O próximo passo do bilhete "Agora": a ordem de quem joga do começo ao fim, e ninguém preso num passo que não pode dar. */
class ProximoTest {
	/** O caminho de uma pessoa, que os testes vão mudando. */
	private static final class Alguem {
		boolean escolheu, venceu, vila, poleiro, noite, lenda;
		int bando, plumas, faltam = 23, recorde;

		Proximo agora() {
			return Proximo.de(new Caminho(escolheu, venceu, bando, vila, poleiro, plumas, noite, faltam, recorde, 30, lenda));
		}
	}

	@Test
	void doPrimeiroGaletoAteAFesta() {
		final Alguem a = new Alguem();
		final List<Proximo> passos = new ArrayList<>(List.of(a.agora()));
		for (Runnable r : List.<Runnable>of(() -> a.escolheu = true, () -> a.venceu = true, () -> a.bando = 3, () -> a.vila = true, () -> a.poleiro = true, () -> a.bando = 5,
				() -> a.plumas = 1, () -> a.plumas = 6, () -> a.plumas = 7, () -> a.noite = true, () -> a.faltam = 0, () -> a.recorde = 30, () -> a.lenda = true)) {
			r.run();
			passos.add(a.agora());
		}
		assertEquals(List.of(Proximo.INICIAL, Proximo.RINHA, Proximo.BANDO, Proximo.VILA, Proximo.POLEIRO, Proximo.BANDO, Proximo.MESTRE, Proximo.PLUMAS, Proximo.PLUMAS,
				Proximo.NOITE, Proximo.GALETARIO, Proximo.ESCADA, Proximo.LENDA, Proximo.FESTA), passos);
	}

	@Test
	void quemSegueSemVilaESemPoleiroNaoFicaPreso() {
		final Alguem a = new Alguem();
		a.escolheu = a.venceu = true;
		a.bando = 5;
		a.plumas = 2;
		assertEquals(Proximo.VILA, a.agora());
		a.plumas = 3;
		assertEquals(Proximo.PLUMAS, a.agora());
		a.vila = true;
		a.plumas = 1;
		assertEquals(Proximo.POLEIRO, a.agora());
		a.plumas = 2;
		assertEquals(Proximo.PLUMAS, a.agora());
	}

	/** A primeira lição ensina a capturar, e captura acaba a Rinha sem vitória: com três no Bando, o bilhete segue em frente. */
	@Test
	void quemSoCapturaNaoFicaPresoNaPrimeiraRinha() {
		final Alguem a = new Alguem();
		a.escolheu = true;
		a.bando = 2;
		assertEquals(Proximo.RINHA, a.agora());
		a.bando = 3;
		assertEquals(Proximo.VILA, a.agora());
	}

	@Test
	void umaPlumaNaoDispensaOBando() {
		final Alguem a = new Alguem();
		a.escolheu = a.venceu = true;
		a.plumas = 7;
		a.bando = 2;
		assertEquals(Proximo.BANDO, a.agora(), "soltou todo mundo: primeiro, um Bando que um Mestre respeite");
	}

	/** O desenho de cada meta na página da Caderneta é o mesmo que os Progressos do Minecraft mostram. */
	@Test
	void todaMetaTemDesenho() {
		final Path recursos = Path.of("src/main/resources");
		for (Meta m : Meta.values()) {
			assertTrue(Files.exists(recursos.resolve("data/galetocraft/advancement/caderneta/" + m.id() + ".json")), m.id());
			assertTrue(m == Meta.PENA || Files.exists(recursos.resolve("assets/galetocraft/textures/item/caderneta/" + m.id() + ".png")), m.id());
		}
	}
}
