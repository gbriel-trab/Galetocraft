package br.galetocraft.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.Papel;
import br.galetocraft.spawn.NiveisDoMato.Faixa;
import net.minecraft.util.RandomSource;

/** O nível de quem nasce solto: em volta do mais forte do Bando, dentro da faixa da raridade, manso perto do começo, e a Lenda é sempre 50. */
class NiveisDoMatoTest {
	private static final DadosGaletocraft D = DadosGaletocraft.get();
	private static final Especie CAIPIRA = D.especie("taturico"), RACUDO = D.especie("faiscoco"), CAMPEAO = D.especie("frankoco"), ENCANTADO = D.especie("renacoco"),
			LENDA = D.especie("quetzalcoco"), PEQUENO = D.especie("cinerim"), ADULTO = D.especie("pirococo");
	private static final int LONGE = NiveisDoMato.TETO, NO_COMECO = NiveisDoMato.tetoA(0);

	private static Faixa f(int de, int ate) {
		return new Faixa(de, ate);
	}

	@Test
	void ficaACincoDoMaisForteDoBando() {
		assertEquals(f(15, 25), NiveisDoMato.para(CAIPIRA, 20, LONGE));
		assertEquals(f(25, 35), NiveisDoMato.para(RACUDO, 30, LONGE));
		assertEquals(f(38, 44), NiveisDoMato.para(CAIPIRA, 43, LONGE), "até o teto da raridade");
		assertEquals(f(1, 10), NiveisDoMato.para(CAIPIRA, 1, LONGE), "quem começa encontra até o 10");
		assertEquals(f(1, 10), NiveisDoMato.para(CAIPIRA, 5, LONGE));
		assertEquals(f(8, 10), NiveisDoMato.para(RACUDO, 5, LONGE), "o Raçudo começa no 8");
	}

	@Test
	void foraDaFaixaValeOQuartoMaisPertoDoBando() {
		assertEquals(f(16, 24), NiveisDoMato.para(CAMPEAO, 5, LONGE), "forte demais: o quarto de baixo");
		assertEquals(f(24, 30), NiveisDoMato.para(ENCANTADO, 5, LONGE));
		assertEquals(f(34, 44), NiveisDoMato.para(CAIPIRA, 90, LONGE), "fraco demais: o quarto de cima");
		assertEquals(f(44, 50), NiveisDoMato.para(ENCANTADO, 100, LONGE));
	}

	/** Perto de onde o mundo começa ninguém é mais forte que o Bando; longe, o mato é o de sempre. */
	@Test
	void pertoDoComecoNinguemEMaisForteQueOBando() {
		assertEquals(8, NO_COMECO);
		assertEquals(8, NiveisDoMato.tetoA(160));
		assertEquals(19, NiveisDoMato.tetoA(500));
		assertEquals(NiveisDoMato.TETO, NiveisDoMato.tetoA(1500));
		for (Especie e : List.of(CAIPIRA, RACUDO, CAMPEAO, ENCANTADO, PEQUENO))
			for (int bando = 1; bando <= 100; bando++)
				assertTrue(NiveisDoMato.para(e, bando, NO_COMECO).ate() <= Math.max(8, bando), e.id() + " com o Bando no " + bando);
		assertEquals(f(1, 8), NiveisDoMato.para(CAMPEAO, 5, NO_COMECO), "nem o Campeão");
		assertEquals(f(15, 20), NiveisDoMato.para(CAIPIRA, 20, NO_COMECO));
		assertEquals(f(20, 20), NiveisDoMato.para(ADULTO, 5, NO_COMECO), "quem já evoluiu não existe abaixo do 20");
	}

	@Test
	void todaEspecieCabeNaFaixaDelaEmQualquerLugar() {
		final RandomSource rnd = RandomSource.create(9);
		for (Especie e : D.especies()) {
			final Faixa faixa = NiveisDoMato.faixaDa(e);
			final boolean lenda = Regras.lendario(e.raridade()), adulta = D.primeiraFormaDe(e) != e;
			assertTrue(faixa.de() >= 1 && faixa.de() <= faixa.ate() && faixa.ate() <= 50, e.id() + " " + faixa);
			for (int bando = 1; bando <= 100; bando++)
				for (int lugar : new int[] { 8, 19, 30, 50 }) {
					final Faixa p = NiveisDoMato.para(e, bando, lugar);
					final int n = NiveisDoMato.sortear(e, rnd, bando, lugar);
					assertTrue(p.de() >= 1 && p.de() <= p.ate() && n >= p.de() && n <= p.ate() && n <= faixa.ate(), e.id() + " no " + n + ", " + p + ", Bando no " + bando);
					assertTrue(!lenda || n == 50, e.id());
					assertTrue(!adulta || n >= 20, e.id() + " não existe no " + n);
					assertTrue(!e.primeiraForma() || n < 20, e.id() + " já teria evoluído no " + n);
				}
			final int sozinho = NiveisDoMato.sortear(e, rnd);
			assertTrue(sozinho >= faixa.de() && sozinho <= faixa.ate(), e.id());
		}
		assertTrue(Regras.lendario(LENDA.raridade()));
		assertEquals(50, NiveisDoMato.TETO);
	}

	@Test
	void aFaixaSobeComARaridade() {
		Faixa antes = f(0, 0);
		for (Especie e : List.of(CAIPIRA, RACUDO, CAMPEAO, ENCANTADO)) {
			final Faixa faixa = NiveisDoMato.faixaDa(e);
			assertTrue(faixa.de() > antes.de() && faixa.ate() > antes.ate(), e.raridade() + " " + faixa);
			antes = faixa;
		}
	}

	@Test
	void oChefeDeUmaTerraEUmPoucoMaisForte() {
		assertEquals(27, NiveisDoMato.doChefe(RACUDO, 20, LONGE));
		assertEquals(10, NiveisDoMato.doChefe(RACUDO, 5, NO_COMECO), "perto do começo, também ele é manso");
		assertEquals(22, NiveisDoMato.doChefe(ADULTO, 5, NO_COMECO));
		assertEquals(47, NiveisDoMato.doChefe(RACUDO, 80, LONGE), "não passa do teto da raridade");
	}

	@Test
	void oRivalSobeUmNivelAteOTeto() {
		assertEquals(13, NiveisDoMato.depoisDeVencer(CAIPIRA, 12));
		assertEquals(44, NiveisDoMato.depoisDeVencer(CAIPIRA, 43));
		assertEquals(44, NiveisDoMato.depoisDeVencer(CAIPIRA, 44));
		assertEquals(63, NiveisDoMato.depoisDeVencer(CAIPIRA, 63), "o de um mundo antigo não desce");
		assertEquals(80, NiveisDoMato.depoisDeVencer(LENDA, 80));
	}

	@Test
	void quandoOMundoAntigoAbreTodosCabemNoTeto() {
		assertEquals(50, NiveisDoMato.noMundo(LENDA, 80, Papel.MATO));
		assertEquals(50, NiveisDoMato.noMundo(LENDA, 30, Papel.MATO));
		assertEquals(91, NiveisDoMato.noMundo(LENDA, 91, Papel.RIVAL));
		assertEquals(44, NiveisDoMato.noMundo(CAIPIRA, 70, Papel.MATO), "o Caipira forte demais desce");
		assertEquals(44, NiveisDoMato.noMundo(CAIPIRA, 63, Papel.REDUTO));
		assertEquals(12, NiveisDoMato.noMundo(CAIPIRA, 12, Papel.MATO));
		assertEquals(63, NiveisDoMato.noMundo(CAIPIRA, 63, Papel.RIVAL), "o rival antigo não desce");
		assertEquals(63, NiveisDoMato.noMundo(CAIPIRA, 63, Papel.RIVAL_VENCIDO));
		assertEquals(88, NiveisDoMato.noMundo(CAIPIRA, 88, Papel.DESPEDIDA), "nem o que o dono soltou");
	}
}
