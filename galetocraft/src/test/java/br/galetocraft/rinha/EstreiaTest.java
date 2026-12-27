package br.galetocraft.rinha;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.estreia.Elenco;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;

/** A Rinha da estreia (ideia 1): curta, ganhável até por quem escolhe golpe à toa, e sem vantagem de elemento para o Caipira. */
class EstreiaTest {
	private static final int RINHAS = 300;

	@Test
	void osTresSaoCaipirasDiferentesEOAtrevidoNaoTemVantagem() {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final RandomSource rnd = RandomSource.create(3);
		assertEquals(8, EscolhaInicial.iniciais().size(), "um de cada elemento");
		for (Especie inicial : EscolhaInicial.iniciais()) {
			for (int vez = 0; vez < 30; vez++) {
				final List<Especie> tres = Elenco.get().sortear(inicial.id(), rnd);
				assertEquals(3, new HashSet<>(tres).size());
				assertTrue(tres.stream().allMatch(e -> e.raridade().equals("Comum")), "só Caipira: " + tres);
				assertEquals(Elenco.get().desafiantes().get(inicial.id()), tres.get(0).id());
			}
			final Especie atrevido = d.especie(Elenco.get().desafiantes().get(inicial.id()));
			for (Elemento e : atrevido.elementos())
				assertTrue(Regras.multiplicadorElemental(d, e, inicial) <= 1, atrevido.id() + " leva vantagem sobre " + inicial.id());
			for (Elemento e : inicial.elementos())
				assertTrue(Regras.multiplicadorElemental(d, e, atrevido) >= 1, inicial.id() + " leva desvantagem contra " + atrevido.id());
		}
		assertEquals(1, Elenco.nivel(1));
		assertEquals(4, Elenco.nivel(5));
	}

	@Test
	void quemEscolheGolpeATontasQuaseSempreVenceEmPoucasRodadas() {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final RandomSource rnd = RandomSource.create(11);
		for (Especie inicial : EscolhaInicial.iniciais()) {
			final Especie atrevido = d.especie(Elenco.get().desafiantes().get(inicial.id()));
			int venceu = 0, rodadas = 0, cansou = 0;
			for (int k = 0; k < RINHAS; k++) {
				final Combatente meu = new Combatente(inicial, Individuo.novo(inicial, rnd, 1), null), adv = new Combatente(atrevido, Individuo.novo(atrevido, rnd, 1), null);
				adv.hp = (int) Math.ceil(adv.hpMax * Elenco.get().vigor());
				final Rinha r = new Rinha(new ArrayList<>(List.of(meu)), new ArrayList<>(List.of(adv)), rnd, 0, false);
				boolean cansado = false;
				while (r.venceu == null && r.turno() < 60) {
					final List<Golpe> pode = meu.golpes.stream().filter(g -> !Combatente.concentracao(g) && meu.podeUsar(g) && r.motivo(g, meu) == null).toList();
					final int escolhido = pode.isEmpty() ? 0 : meu.golpes.indexOf(pode.get(rnd.nextInt(pode.size())));
					r.acao(new RedeRinha.Acao("golpe", escolhido, 0, 0, -1));
					cansado |= adv.vivo() && adv.hp <= adv.hpMax * Elenco.get().cansado();
				}
				venceu += Boolean.TRUE.equals(r.venceu) ? 1 : 0;
				cansou += cansado ? 1 : 0;
				rodadas += r.turno();
			}
			final String quem = inicial.id() + " x " + atrevido.id();
			assertTrue(venceu >= RINHAS * 0.93, quem + ": venceu " + venceu + " de " + RINHAS);
			assertTrue(rodadas <= RINHAS * 7, quem + ": " + rodadas / (double) RINHAS + " rodadas");
			assertTrue(cansou >= RINHAS * 0.95, quem + ": a hora da Pena só chegou " + cansou + " vezes");
		}
	}
}
