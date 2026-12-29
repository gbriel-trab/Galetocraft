package br.galetocraft.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.Papel;
import br.galetocraft.spawn.NiveisDoMato.Faixa;
import net.minecraft.util.RandomSource;

/** O nível de quem nasce solto: sorteado de 1 a 50, o alto é raro, e a Lenda é sempre 80. */
class NiveisDoMatoTest {
	private static final int SORTEIOS = 200_000;
	private static final Especie TATURICO = DadosGaletocraft.get().especie("taturico"), QUETZALCOCO = DadosGaletocraft.get().especie("quetzalcoco");

	@Test
	void asFaixasSaemNaProporcaoPedida() {
		final RandomSource rnd = RandomSource.create(7);
		final int[] vezes = new int[101];
		for (int i = 0; i < SORTEIOS; i++)
			vezes[NiveisDoMato.sortear(TATURICO, rnd)]++;
		final double[] quer = { 40, 30, 15, 10, 5 };
		for (int f = 0; f < quer.length; f++) {
			final int de = f * 10 + 1;
			assertEquals(quer[f], 100.0 * IntStream.rangeClosed(de, de + 9).map(n -> vezes[n]).sum() / SORTEIOS, 0.5, "do " + de + " ao " + (de + 9));
			// dentro da faixa, todos os níveis aparecem igualmente
			for (int n = de; n < de + 10; n++)
				assertEquals(quer[f] / 10, 100.0 * vezes[n] / SORTEIOS, 0.25, "nível " + n);
		}
		assertEquals(SORTEIOS, IntStream.rangeClosed(1, 50).map(n -> vezes[n]).sum(), "ninguém abaixo de 1 nem acima de 50");
	}

	@Test
	void asFaixasVaoSemBuracoEAMaisAltaNuncaEMaisComum() {
		final List<Faixa> faixas = NiveisDoMato.FAIXAS;
		assertEquals(1, faixas.getFirst().de());
		assertEquals(50, NiveisDoMato.TETO);
		for (int i = 0; i < faixas.size(); i++) {
			final Faixa f = faixas.get(i);
			assertTrue(f.ate() >= f.de() && f.chance() > 0, f.toString());
			if (i > 0) {
				final Faixa antes = faixas.get(i - 1);
				assertEquals(antes.ate() + 1, f.de(), "sem buraco nem repetição");
				assertTrue(f.chance() / (f.ate() - f.de() + 1) <= antes.chance() / (antes.ate() - antes.de() + 1), antes + " → " + f);
			}
		}
	}

	@Test
	void soALendaPassaDoTetoEELaESempre80() {
		final RandomSource rnd = RandomSource.create(9);
		for (Especie e : DadosGaletocraft.get().especies())
			for (int i = 0; i < 300; i++) {
				final int n = NiveisDoMato.sortear(e, rnd);
				assertTrue(Regras.lendario(e.raridade()) ? n == 80 : n >= 1 && n <= 50, e.id() + " no " + n);
			}
		assertTrue(Regras.lendario(QUETZALCOCO.raridade()));
	}

	@Test
	void oRivalSobeUmNivelAteOTeto() {
		assertEquals(13, NiveisDoMato.depoisDeVencer(TATURICO, 12));
		assertEquals(50, NiveisDoMato.depoisDeVencer(TATURICO, 49));
		assertEquals(50, NiveisDoMato.depoisDeVencer(TATURICO, 50));
		assertEquals(63, NiveisDoMato.depoisDeVencer(TATURICO, 63), "o de um mundo antigo não desce");
		assertEquals(80, NiveisDoMato.depoisDeVencer(QUETZALCOCO, 80));
	}

	@Test
	void quandoOMundoAntigoAbreALendaSobeEOMatoCabeNoTeto() {
		assertEquals(80, NiveisDoMato.noMundo(QUETZALCOCO, 70, Papel.MATO));
		assertEquals(80, NiveisDoMato.noMundo(QUETZALCOCO, 70, Papel.RIVAL));
		assertEquals(91, NiveisDoMato.noMundo(QUETZALCOCO, 91, Papel.RIVAL));
		assertEquals(50, NiveisDoMato.noMundo(TATURICO, 70, Papel.MATO), "só a Lenda anda solta acima de 50");
		assertEquals(50, NiveisDoMato.noMundo(TATURICO, 63, Papel.REDUTO));
		assertEquals(34, NiveisDoMato.noMundo(TATURICO, 34, Papel.MATO));
		assertEquals(63, NiveisDoMato.noMundo(TATURICO, 63, Papel.RIVAL), "o rival antigo não desce");
		assertEquals(63, NiveisDoMato.noMundo(TATURICO, 63, Papel.RIVAL_VENCIDO));
		assertEquals(88, NiveisDoMato.noMundo(TATURICO, 88, Papel.DESPEDIDA), "nem o que o dono soltou");
	}

	/** Perto de onde o mundo começa ninguém é forte demais para quem acabou de chegar; longe, o mato é o de sempre. */
	@Test
	void pertoDoComecoSoGenteMansa() {
		org.junit.jupiter.api.Assertions.assertEquals(8, NiveisDoMato.tetoA(0));
		org.junit.jupiter.api.Assertions.assertEquals(8, NiveisDoMato.tetoA(160));
		org.junit.jupiter.api.Assertions.assertEquals(25, NiveisDoMato.tetoA(500));
		org.junit.jupiter.api.Assertions.assertEquals(NiveisDoMato.TETO, NiveisDoMato.tetoA(1000));
		final net.minecraft.util.RandomSource rnd = net.minecraft.util.RandomSource.create(3);
		final var dados = br.galetocraft.dados.DadosGaletocraft.get();
		for (int i = 0; i < 2000; i++) {
			org.junit.jupiter.api.Assertions.assertTrue(NiveisDoMato.sortear(dados.especie("taturico"), rnd, 8) <= 8);
			org.junit.jupiter.api.Assertions.assertTrue(NiveisDoMato.sortear(dados.especie("cinerim"), rnd, 8) <= 8);
			org.junit.jupiter.api.Assertions.assertEquals(20, NiveisDoMato.sortear(dados.especie("pirococo"), rnd, 8));
			org.junit.jupiter.api.Assertions.assertEquals(NiveisDoMato.LENDA, NiveisDoMato.sortear(dados.especie("wukoco"), rnd, 8));
		}
	}
}
