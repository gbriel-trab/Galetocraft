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

/** O nível de quem nasce solto: o Caipira vai até o 19, o teto sobe com a raridade até o 50, o alto é raro, e a Lenda é sempre 50. */
class NiveisDoMatoTest {
	private static final int SORTEIOS = 200_000;
	private static final Especie TATURICO = DadosGaletocraft.get().especie("taturico"), QUETZALCOCO = DadosGaletocraft.get().especie("quetzalcoco");

	/** Quantos por cento saíram de um nível a outro, num monte de sorteios desta espécie. */
	private static double porcento(int[] vezes, int de, int ate) {
		return 100.0 * IntStream.rangeClosed(de, ate).map(n -> vezes[n]).sum() / SORTEIOS;
	}

	private static int[] sorteios(Especie e) {
		final RandomSource rnd = RandomSource.create(7);
		final int[] vezes = new int[101];
		for (int i = 0; i < SORTEIOS; i++)
			vezes[NiveisDoMato.sortear(e, rnd)]++;
		return vezes;
	}

	@Test
	void asFaixasSaemNaProporcaoPedidaAteOTetoDaRaridade() {
		final int[] caipira = sorteios(TATURICO);
		assertEquals(100.0 * 40 / 67, porcento(caipira, 1, 10), 0.5);
		assertEquals(100.0 * 27 / 67, porcento(caipira, 11, 19), 0.5);
		assertEquals(100, porcento(caipira, 1, 19), "Caipira nunca passa do 19");
		for (int n = 1; n < 20; n++)
			assertEquals(100.0 * (n > 10 ? 3 : 4) / 67, 100.0 * caipira[n] / SORTEIOS, 0.25, "nível " + n);
		final int[] encantado = sorteios(DadosGaletocraft.get().especie("renacoco"));
		final double[] quer = { 40, 30, 15, 10, 5 };
		for (int f = 0; f < quer.length; f++)
			assertEquals(quer[f], porcento(encantado, f * 10 + 1, f * 10 + 10), 0.5, "do " + (f * 10 + 1) + " em diante");
	}

	@Test
	void oTetoSobeComARaridade() {
		int antes = 0;
		for (String quem : List.of("taturico", "faiscoco", "frankoco", "renacoco")) {
			final Especie e = DadosGaletocraft.get().especie(quem);
			final int[] vezes = sorteios(e);
			final int teto = NiveisDoMato.tetoDa(e);
			assertTrue(teto > antes && teto <= 50, e.raridade() + " até o " + teto);
			assertTrue(vezes[teto] > 0 && porcento(vezes, 1, teto) == 100, quem + " chega ao " + teto + " e não passa");
			antes = teto;
		}
		assertEquals(19, NiveisDoMato.tetoDa(TATURICO));
		assertEquals(50, antes);
		for (Especie e : DadosGaletocraft.get().especies())
			if (Regras.caipira(e.raridade()))
				assertEquals(19, NiveisDoMato.tetoDa(e), e.id());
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
	void ninguemPassaDoTetoEALendaESempre50() {
		final RandomSource rnd = RandomSource.create(9);
		for (Especie e : DadosGaletocraft.get().especies())
			for (int i = 0; i < 300; i++) {
				final int n = NiveisDoMato.sortear(e, rnd);
				assertTrue(Regras.lendario(e.raridade()) ? n == 50 : n >= 1 && n <= NiveisDoMato.tetoDa(e), e.id() + " no " + n);
			}
		assertTrue(Regras.lendario(QUETZALCOCO.raridade()));
	}

	@Test
	void oRivalSobeUmNivelAteOTeto() {
		assertEquals(13, NiveisDoMato.depoisDeVencer(TATURICO, 12));
		assertEquals(19, NiveisDoMato.depoisDeVencer(TATURICO, 18));
		assertEquals(19, NiveisDoMato.depoisDeVencer(TATURICO, 19));
		assertEquals(63, NiveisDoMato.depoisDeVencer(TATURICO, 63), "o de um mundo antigo não desce");
		assertEquals(80, NiveisDoMato.depoisDeVencer(QUETZALCOCO, 80));
	}

	@Test
	void quandoOMundoAntigoAbreTodosCabemNoTeto() {
		assertEquals(50, NiveisDoMato.noMundo(QUETZALCOCO, 80, Papel.MATO));
		assertEquals(50, NiveisDoMato.noMundo(QUETZALCOCO, 30, Papel.MATO));
		assertEquals(91, NiveisDoMato.noMundo(QUETZALCOCO, 91, Papel.RIVAL));
		assertEquals(19, NiveisDoMato.noMundo(TATURICO, 70, Papel.MATO), "o Caipira forte demais desce");
		assertEquals(19, NiveisDoMato.noMundo(TATURICO, 63, Papel.REDUTO));
		assertEquals(12, NiveisDoMato.noMundo(TATURICO, 12, Papel.MATO));
		assertEquals(63, NiveisDoMato.noMundo(TATURICO, 63, Papel.RIVAL), "o rival antigo não desce");
		assertEquals(63, NiveisDoMato.noMundo(TATURICO, 63, Papel.RIVAL_VENCIDO));
		assertEquals(88, NiveisDoMato.noMundo(TATURICO, 88, Papel.DESPEDIDA), "nem o que o dono soltou");
	}

	/** Perto de onde o mundo começa ninguém é forte demais para quem acabou de chegar; longe, o mato é o de sempre. */
	@Test
	void pertoDoComecoSoGenteMansa() {
		org.junit.jupiter.api.Assertions.assertEquals(8, NiveisDoMato.tetoA(0));
		org.junit.jupiter.api.Assertions.assertEquals(8, NiveisDoMato.tetoA(160));
		org.junit.jupiter.api.Assertions.assertEquals(19, NiveisDoMato.tetoA(500));
		org.junit.jupiter.api.Assertions.assertEquals(NiveisDoMato.TETO, NiveisDoMato.tetoA(1500));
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
