package br.galetocraft.meta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Proximo.Caminho;
import br.galetocraft.meta.Proximo.Extras;
import org.junit.jupiter.api.Test;

/** O próximo passo do bilhete "Agora": a ordem de quem joga do começo ao fim, e ninguém preso num passo que não pode dar. */
class ProximoTest {
	/** O caminho de uma pessoa, que os testes vão mudando. */
	private static final class Alguem {
		boolean escolheu, venceu, ajuda = true, vila, poleiro, noite, dono, lenda, visitou, povo, foto, base, casal, pronto, regiao, viagem;
		int bando, plumas, faltam = 23, recorde;

		Caminho caminho() {
			return new Caminho(escolheu, venceu, ajuda, bando, vila, poleiro, plumas, noite, dono, faltam, recorde, 30, lenda, new Extras(visitou, povo, foto, base, casal, pronto, regiao, viagem));
		}

		Proximo agora() {
			return Proximo.de(caminho());
		}

		List<Proximo> ideias(Vontade v) {
			return Proximo.ideias(caminho(), v);
		}
	}

	@Test
	void doPrimeiroGaletoAteAFesta() {
		final Alguem a = new Alguem();
		a.ajuda = false;
		a.dono = true;
		final List<Proximo> passos = new ArrayList<>(List.of(a.agora()));
		for (Runnable r : List.<Runnable>of(() -> a.escolheu = true, () -> a.venceu = true, () -> a.ajuda = true, () -> a.bando = 3, () -> a.poleiro = true, () -> a.vila = true, () -> a.bando = 5,
				() -> a.plumas = 1, () -> a.plumas = 6, () -> a.plumas = 7, () -> a.noite = true, () -> a.dono = false, () -> a.faltam = 0, () -> a.recorde = 30, () -> a.lenda = true)) {
			r.run();
			passos.add(a.agora());
		}
		assertEquals(List.of(Proximo.INICIAL, Proximo.RINHA, Proximo.AJUDA, Proximo.BANDO, Proximo.POLEIRO, Proximo.VILA, Proximo.BANDO, Proximo.MESTRE, Proximo.PLUMAS, Proximo.PLUMAS,
				Proximo.NOITE, Proximo.DONO, Proximo.GALETARIO, Proximo.ESCADA, Proximo.LENDA, Proximo.FESTA), passos);
	}

	@Test
	void quemSegueSemVilaESemPoleiroNaoFicaPreso() {
		final Alguem a = new Alguem();
		a.escolheu = a.venceu = true;
		a.bando = 5;
		a.plumas = 1;
		assertEquals(Proximo.POLEIRO, a.agora());
		a.plumas = 2;
		assertEquals(Proximo.VILA, a.agora());
		a.plumas = 3;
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
		assertEquals(Proximo.POLEIRO, a.agora());
	}

	/** Quem vem da versão de antes já tem o Bando cheio e plumas: a tecla nova aparece uma vez, e quem a usou não a vê mais. */
	@Test
	void aTeclaDaAjudaApareceParaQuemNuncaAUsou() {
		final Alguem a = new Alguem();
		a.ajuda = false;
		assertEquals(Proximo.INICIAL, a.agora(), "sem galeto não há quem ajude");
		a.escolheu = a.venceu = a.vila = a.poleiro = true;
		a.bando = 5;
		a.plumas = 6;
		assertEquals(Proximo.AJUDA, a.agora());
		a.ajuda = true;
		assertEquals(Proximo.PLUMAS, a.agora());
	}

	@Test
	void umaPlumaNaoDispensaOBando() {
		final Alguem a = new Alguem();
		a.escolheu = a.venceu = true;
		a.plumas = 7;
		a.bando = 2;
		assertEquals(Proximo.BANDO, a.agora(), "soltou todo mundo: primeiro, um Bando que um Mestre respeite");
	}

	/** Em todo estado possível de quem já tem um galeto, cada carimbo tem o que dizer, e só coisas do jeito dele. */
	@Test
	void todoCarimboTemSempreUmaIdeia() {
		int vistos = 0;
		for (int bits = 0; bits < 1 << 13; bits++)
			for (int bando : new int[] { 1, 2, 3, 5 })
				for (int plumas : new int[] { 0, 1, 6, 7 }) {
					final Alguem a = new Alguem();
					a.escolheu = true;
					a.venceu = (bits & 1) != 0;
					a.ajuda = (bits & 2) != 0;
					a.vila = (bits & 4) != 0;
					a.poleiro = (bits & 8) != 0;
					a.noite = (bits & 16) != 0 && plumas == 7;
					a.dono = (bits & 32) != 0;
					a.lenda = (bits & 64) != 0;
					a.visitou = (bits & 128) != 0 && a.vila;
					a.povo = (bits & 256) != 0 && a.visitou;
					a.foto = (bits & 512) != 0;
					a.base = (bits & 1024) != 0;
					a.regiao = (bits & 2048) != 0;
					a.viagem = (bits & 4096) != 0;
					a.faltam = (bits & 1) == 0 ? 0 : 4;
					a.recorde = (bits & 2) == 0 ? 30 : 0;
					a.bando = bando;
					a.plumas = plumas;
					for (Vontade v : Vontade.values()) {
						final List<Proximo> l = a.ideias(v);
						assertFalse(l.isEmpty(), v + " ficou sem ideia: " + a.caminho());
						assertEquals(l.size(), Set.copyOf(l).size(), "ideia repetida: " + l);
						l.forEach(p -> assertEquals(v, p.vontade(), p + " não é de " + v));
						final int hoje = Proximo.deHoje(l, bits);
						assertTrue(hoje >= 0 && hoje < l.size());
						vistos++;
					}
					// o próximo passo do jogo também está atrás do carimbo dele: é o que fica aceso
					final Proximo linha = a.agora();
					if (linha.vontade() != null)
						assertTrue(a.ideias(linha.vontade()).contains(linha), linha + " não está entre as ideias de " + linha.vontade() + ": " + a.caminho());
				}
		assertEquals(98304 * 4, vistos);
	}

	/** O que tem ordem certa no jogo não muda com o dia; o resto, sim. */
	@Test
	void cadaDiaAbreComUmaIdeiaDiferente() {
		final Alguem a = new Alguem();
		a.escolheu = a.venceu = a.vila = a.poleiro = a.visitou = a.povo = a.foto = a.base = true;
		a.bando = 5;
		a.plumas = 3;
		assertEquals(List.of(Proximo.GALETARIO, Proximo.POVO, Proximo.FOTO, Proximo.NINHO), a.ideias(Vontade.PASSEAR));
		assertEquals(List.of(0, 1, 2, 3, 0), IntStream.range(0, 5).mapToObj(dia -> Proximo.deHoje(a.ideias(Vontade.PASSEAR), dia)).toList());
		assertEquals(List.of(Proximo.BASE, Proximo.PEDIDO, Proximo.OBRA), a.ideias(Vontade.CUIDAR));
		a.casal = true;
		assertEquals(List.of(Proximo.BASE, Proximo.NINHADA, Proximo.PEDIDO, Proximo.OBRA), a.ideias(Vontade.CUIDAR));
		a.regiao = a.viagem = true;
		assertEquals(List.of(Proximo.GALETARIO, Proximo.REGIAO, Proximo.POVO, Proximo.FOTO, Proximo.NINHO), a.ideias(Vontade.PASSEAR));
		assertEquals(List.of(Proximo.BASE, Proximo.VIAGEM, Proximo.NINHADA, Proximo.PEDIDO, Proximo.OBRA), a.ideias(Vontade.CUIDAR));
		a.pronto = true;
		assertEquals(Proximo.NINHADA, a.ideias(Vontade.CUIDAR).getFirst(), "ovo pronto é a primeira coisa a cuidar");
		assertEquals(1, a.ideias(Vontade.CUIDAR).stream().filter(p -> p == Proximo.NINHADA).count());
		assertEquals(List.of(Proximo.PLUMAS, Proximo.ESCADA), a.ideias(Vontade.LUTAR));
		assertEquals(0, Proximo.deHoje(a.ideias(Vontade.LUTAR), 1));
		a.vila = false;
		assertEquals(0, Proximo.deHoje(a.ideias(Vontade.PASSEAR), 1), "a primeira vila vem antes de qualquer passeio");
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
