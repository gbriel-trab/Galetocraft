package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.TrioDaEscada;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.util.RandomSource;

/**
 * Milhares de Rinhas jogadas ao acaso: cada mote com cada jeito de comandar, com qualquer golpe que a espécie aprende, trocas,
 * Embalo e pedidos que não valem. Nenhuma pode travar, passar dos limites nem deixar alguém sem o que fazer.
 */
class RinhaEmMassaTest {
	/** Lutas por mote e jeito de comandar. Com 40 eram 2.200 ao todo, e uma ou duas empacadas a mais, por sorteio, já passavam do limite. */
	private static final int POR_PAR = Integer.getInteger("emMassa", 300), RODADAS = 400, SEM_ENROLAR = 80;
	private static final List<ItemDeRinha> COMIDAS = Stream.of(ItemDeRinha.values()).filter(i -> i.uso == ItemDeRinha.Uso.COMIDA).toList();
	/** O que um galeto pode levar; null = nada. */
	private static final List<ItemDeRinha> AGRADOS = Stream.concat(Stream.of(ItemDeRinha.values()).filter(ItemDeRinha::agrado), Stream.of((ItemDeRinha) null)).toList();

	private static Combatente galeto(int numero, int nivel, RandomSource rnd) {
		final Especie e = DadosGaletocraft.get().especie(numero);
		final Individuo i = Individuo.novo(e, rnd, nivel);
		final List<String> ids = new ArrayList<>();
		for (Aprendizado.Item x : Aprendizado.get().porMestre(numero))
			if (rnd.nextInt(3) == 0)
				i.aprenderComMestre(x.id());
		for (Aprendizado.Item x : Aprendizado.get().sabe(numero, i))
			ids.add(rnd.nextInt(ids.size() + 1), x.id());
		i.escolherGolpes(ids.subList(0, Math.min(Individuo.VAGAS_GOLPES, ids.size())));
		final Combatente c = new Combatente(e, i, null);
		// só com suporte ninguém acaba uma luta: no jogo, quem comanda o outro lado sempre leva um ataque (ver o teste de baixo)
		return c.golpes.stream().anyMatch(Rinha::ofensivo) ? c : new Combatente(e, Individuo.novo(e, rnd, nivel), null);
	}

	private static List<Combatente> bando(int quantos, int nivel, RandomSource rnd) {
		final List<Combatente> l = new ArrayList<>();
		while (l.size() < quantos)
			l.add(galeto(1 + rnd.nextInt(DadosGaletocraft.get().totalEspecies()), nivel, rnd));
		return l;
	}

	@Test
	void nenhumaTravaNemPassaDosLimites() {
		todas(false);
	}

	/** O que veio depois, junto e misturado: comida na mochila, marmita ou adereço em cada um do bando e a chuva do céu. */
	@Test
	void comComidaAgradosEChuvaTambemNao() {
		todas(true);
	}

	private static void todas(boolean comItens) {
		SimuladorRinha.ligarRegistros();
		final List<Mote> motes = new ArrayList<>(List.of(Mote.values()));
		motes.add(null);
		final List<Comandante> quem = new ArrayList<>(Stream.of(1, 10, 40).map(TrioDaEscada::comandante).toList());
		quem.add(Comandante.MESTRE);
		quem.add(null);
		final List<String> empacadas = new ArrayList<>();
		int maior = 0, lutas = 0, semFim = 0;
		for (Mote m : motes)
			for (int c = 0; c < quem.size(); c++)
				for (int k = 0; k < POR_PAR; k++, lutas++) {
					// cada mote com as sementes dele: com as mesmas em todos, uma dupla que empata contava uma vez por mote
					final int rodadas = jogar(m, quem.get(c), (k * 100L + motes.indexOf(m)) * 1000L + c, comItens);
					maior = Math.max(maior, rodadas);
					semFim += rodadas >= RODADAS ? 1 : 0;
					if (rodadas >= RODADAS)
						empacadas.add(ULTIMA.get());
				}
		System.out.println("em massa" + (comItens ? " com itens: " : ": ") + lutas + " Rinhas, a maior com " + maior + " rodadas, " + semFim + " sem fim em " + RODADAS);
		// dois que se curam mais do que se machucam podem empatar (o jogador sempre pode largar); tem de ser raríssimo
		assertTrue(semFim <= lutas / 2000, semFim + " de " + lutas + " não acabaram: " + empacadas);
	}

	/** Quem ficou em campo na última luta que não acabou, para a prova contar. */
	private static final java.util.concurrent.atomic.AtomicReference<String> ULTIMA = new java.util.concurrent.atomic.AtomicReference<>("");

	private static String quem(Combatente c) {
		return c.id() + " " + c.hp + "/" + c.hpMax + " " + c.golpes.stream().map(Golpe::nome).toList();
	}

	/** Uma Rinha inteira; devolve quantas rodadas durou. */
	private static int jogar(Mote mote, Comandante quem, long semente, boolean comItens) {
		final RandomSource rnd = RandomSource.create(semente), itens = RandomSource.create(~semente);
		final int nivel = 5 + rnd.nextInt(46);
		final List<Combatente> meus = bando(Mote.quantos(mote), nivel, rnd);
		if (comItens)
			meus.forEach(c -> c.agrado = AGRADOS.get(itens.nextInt(AGRADOS.size())));
		final Rinha r = new Rinha(meus, bando(quem == null ? 1 : Mote.quantos(mote), nivel, rnd), rnd, rnd.nextInt(101), quem != null,
				rnd.nextBoolean() ? Lingua.PT : Lingua.EN, mote);
		r.comandante = quem;
		if (comItens) {
			COMIDAS.forEach(c -> r.despensa.put(c, itens.nextInt(3)));
			if (mote != Mote.CHUVA && itens.nextInt(4) == 0)
				r.campo.invocar("chuva");
		}
		final String luta = mote + ", " + quem + ", semente " + semente;
		final int mochila = tem(r);
		int pedidos = 0;
		while (r.venceu == null) {
			if (r.turno() >= RODADAS) {
				ULTIMA.set(luta + ", nível " + nivel + ": " + quem(r.meu()) + " contra " + quem(r.adv));
				return RODADAS;
			}
			assertTrue(pedidos++ < 6 * RODADAS, () -> luta + ": o pedido não anda (rodada " + r.turno() + ")");
			if (r.trocaObrigatoria()) {
				final int vai = rnd.nextInt(r.meus.size());
				r.acao(new RedeRinha.Acao(rnd.nextInt(4) == 0 ? "golpe" : "troca", vai, 0, 0, -1));
				continue;
			}
			conferir(r, luta);
			final Combatente eu = r.meu();
			final List<Golpe> pode = eu.golpes.stream().filter(g -> eu.podeUsar(g) && r.motivo(g, eu) == null).toList();
			assertFalse(pode.isEmpty(), () -> luta + ": " + eu.nome() + " sem nenhum golpe, rodada " + r.turno());
			if (comItens && itens.nextInt(4) == 0) {
				pedirComida(r, itens.nextInt(ItemDeRinha.values().length + 2) - 1, luta);
				assertTrue(mochila - tem(r) <= Numeros.COMIDAS, () -> luta + ": comida demais numa Rinha só");
				continue;
			}
			final int antes = r.turno();
			// depois de muitas rodadas o jogador para de enrolar: luta boa é a que alguém quer acabar
			if (antes > SEM_ENROLAR)
				r.acao(new RedeRinha.Acao("golpe", eu.golpes.indexOf(SimuladorRinha.melhor(r, eu, r.adv)), 1, -1, -1));
			else if (rnd.nextInt(6) == 0)
				r.acao(new RedeRinha.Acao("troca", rnd.nextInt(5) - 1, 0, 0, -1));
			else if (rnd.nextInt(12) == 0) {
				r.acao(new RedeRinha.Acao("golpe", rnd.nextInt(8) - 1, rnd.nextInt(3), rnd.nextInt(5) - 1, -1));
			} else {
				final int reserva = r.meus.stream().filter(x -> x != eu && x.vivo()).map(r.meus::indexOf).findAny().orElse(-1);
				final Golpe g = pode.get(rnd.nextInt(pode.size()));
				r.acao(new RedeRinha.Acao("golpe", eu.golpes.indexOf(g), rnd.nextInt(2), reserva, -1));
				assertTrue(r.venceu != null || r.trocaObrigatoria() || r.turno() > antes, () -> luta + ": " + g.id() + " valia e a rodada não andou");
			}
		}
		final List<Combatente> perdeu = r.venceu ? r.advs : r.meus;
		assertTrue(perdeu.stream().noneMatch(Combatente::vivo), () -> luta + ": acabou com gente de pé do lado que perdeu");
		return r.turno();
	}

	/** Um pedido de comida que vale ou não: a recusada não gasta nada, a que vale sai da mochila, e só a que gasta a vez anda a rodada. */
	private static void pedirComida(Rinha r, int qual, String luta) {
		final ItemDeRinha c = qual >= 0 && qual < ItemDeRinha.values().length ? ItemDeRinha.values()[qual] : null;
		final boolean vale = c != null && c.uso == ItemDeRinha.Uso.COMIDA && r.comidaBloqueada(c) == null;
		final int antes = r.turno(), tinha = tem(r);
		r.acao(new RedeRinha.Acao("item", qual, 0, 0, -1));
		assertEquals(vale ? tinha - 1 : tinha, tem(r), () -> luta + ": a conta da mochila com " + c + ", rodada " + antes);
		if (!vale || !c.gastaVez())
			assertTrue(r.venceu == null && !r.trocaObrigatoria() && r.turno() == antes, () -> luta + ": " + c + " não gastava a vez, rodada " + antes);
		else
			assertTrue(r.venceu != null || r.trocaObrigatoria() || r.turno() > antes, () -> luta + ": " + c + " valia e a rodada não andou");
	}

	private static int tem(Rinha r) {
		return r.despensa.values().stream().mapToInt(Integer::intValue).sum();
	}

	private static void conferir(Rinha r, String luta) {
		assertTrue(r.meu().vivo() && r.adv.vivo(), () -> luta + ": caído em campo na vez do jogador");
		for (List<Combatente> lado : List.of(r.meus, r.advs))
			for (Combatente c : lado) {
				assertTrue(c.hp >= 0 && c.hp <= c.hpMax, () -> luta + ": Vigor de " + c.nome() + " em " + c.hp + "/" + c.hpMax);
				assertTrue(c.energia >= 0 && c.energia <= Regras.ENERGIA_MAX, () -> luta + ": fôlego de " + c.nome() + " em " + c.energia);
				assertTrue(Agrados.restam(c) >= 0, () -> luta + ": " + c.nome() + " usou " + c.agrado + " vezes demais");
				assertTrue(c.golpes.containsAll(r.golpesVistos(c)), () -> luta + ": " + c.nome() + " mostrou golpe que não tem");
			}
		assertEquals(-1, r.meus.indexOf(r.adv));
	}

	/** O conjunto automático (o dos indomados, dos Mestres, do rival e da escada) sempre tem com o que atacar. */
	@Test
	void todoConjuntoAutomaticoAtaca() {
		for (int n = 1; n <= DadosGaletocraft.get().totalEspecies(); n++)
			for (int nivel = 1; nivel <= Regras.NIVEL_MAXIMO; nivel++) {
				final List<Golpe> kit = SimuladorRinha.kit(DadosGaletocraft.get().especie(n), nivel);
				assertTrue(kit.stream().anyMatch(g -> Rinha.ofensivo(g) && (g.energia() == null || g.energia() == 0)) || kit.stream().anyMatch(Rinha::ofensivo) && kit.stream().anyMatch(Combatente::concentracao),
						DadosGaletocraft.get().especie(n).id() + " no nível " + nivel);
			}
	}

	/** O que o Mestre já mostrou fica com quem mostrou: o cartão de quem entra não herda golpe do companheiro. */
	@Test
	void golpeVistoEDeQuemUsou() {
		final Cena c = new Cena("taturico", "salambrasa+cabacoco");
		final Combatente primeiro = c.ele();
		final Golpe g = primeiro.golpes.stream().filter(Rinha::ofensivo).findFirst().orElseThrow();
		c.rinha.executar(primeiro, c.eu(), g, false, false, 0);
		assertEquals(java.util.Set.of(g), c.rinha.golpesVistos(primeiro));
		primeiro.hp = 0;
		c.fimDaRodada();
		assertEquals("cabacoco", c.ele().id());
		assertTrue(c.rinha.golpesVistos(c.ele()).isEmpty(), "quem acabou de entrar ainda não mostrou nada");
		assertEquals(java.util.Set.of(g), c.rinha.golpesVistos(primeiro));
	}
}
