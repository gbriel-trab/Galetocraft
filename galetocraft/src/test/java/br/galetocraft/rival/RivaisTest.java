package br.galetocraft.rival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.UUID;

import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Memoria;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.rinha.Facanha;
import br.galetocraft.texto.Textos;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Rival de topete e o nome escrito à mão: o que dá para conferir sem abrir o jogo. */
class RivaisTest {
	@Test
	void vaiEmboraNoQueVierPrimeiro() {
		final Rivais.Prazo p = Rivais.Prazo.daqui(1000, 50_000, 3);
		assertFalse(p.passou(1000 + 71_999, 50_000 + 71_999));
		assertTrue(p.passou(1000 + 72_000, 50_000), "três dias de jogo, mesmo com o ciclo do dia parado");
		assertTrue(p.passou(2000, 50_000 + 72_000), "três noites dormidas");
		assertFalse(p.passou(2000, 0), "voltar o calendário não apressa nem adia");
		assertTrue(p.passou(1000 + 72_000, 0));
		assertEquals(3, Rivais.DIAS, "o cartão promete três dias");
		assertEquals(1, Rivais.DIAS_DEPOIS);
	}

	@Test
	void rixaVaiEVoltaDoArquivo() {
		final Rivais.Rixa x = new Rivais.Rixa(UUID.randomUUID(), "Zeca", "#topetudo", new BlockPos(12, -60, -3000), new Rivais.Prazo(72_000, 90_000));
		assertEquals(x, Rivais.Rixa.CODEC.parse(JsonOps.INSTANCE, Rivais.Rixa.CODEC.encodeStart(JsonOps.INSTANCE, x).getOrThrow()).getOrThrow());
	}

	@Test
	void todoApelidoDeRivalTemNomeNasDuasLinguas() {
		assertEquals("topetudo", Rivais.APELIDOS.get(0), "o do cartão é o primeiro que todo jogador encontra");
		assertEquals(Rivais.APELIDOS.size(), new HashSet<>(Rivais.APELIDOS).size());
		for (String a : Rivais.APELIDOS) {
			assertEquals(null, Facanha.de(a), a + " também é nome de façanha");
			for (Textos.Lingua l : Textos.Lingua.values())
				for (Individuo.Sexo sexo : Individuo.Sexo.values()) {
					final String nome = Apelidos.apelido(l, deSexo(sexo), "#" + a);
					assertFalse(nome.contains("apelido"), a + " sem nome em " + l);
					assertTrue(nome.length() <= Apelidos.TAMANHO, nome + " é comprido demais");
				}
		}
		assertEquals("Taturico, a Topetuda", Apelidos.nome(Textos.Lingua.PT, "taturico", deSexo(Individuo.Sexo.FEMEA), "#topetudo"));
		assertEquals("Taturico the Cocky", Apelidos.nome(Textos.Lingua.EN, "taturico", deSexo(Individuo.Sexo.FEMEA), "#topetudo"));
	}

	@Test
	void osDoisPapeisDoRival() {
		assertTrue(Papel.RIVAL.rival() && Papel.RIVAL_VENCIDO.rival());
		assertFalse(Papel.MATO.rival() || Papel.DESPEDIDA.rival() || Papel.ESTREIA.rival());
		assertTrue(Papel.RIVAL.desafiavel() && Papel.RIVAL.capturavel(), "antes da revanche dá para lutar e para tentar a Pena");
		assertTrue(!Papel.RIVAL_VENCIDO.desafiavel() && Papel.RIVAL_VENCIDO.capturavel(), "de crista baixa, só a Pena");
		assertTrue(!Papel.TONTO.desafiavel() && Papel.TONTO.capturavel(), "tonto no chão, só a última Pena");
	}

	@Test
	void capturadoComOApelidoATorcidaNaoOfereceOutro() {
		final Memoria m = Memoria.NOVA.comApelido("#topetudo");
		assertEquals("#topetudo", m.apelido());
		assertTrue(m.nomeOferecido());
	}

	@Test
	void nomeEscritoSaiLimpoESemArtigoRepetido() {
		assertEquals("Rei do Milho", Apelidos.escrito("o Rei do Milho"));
		assertEquals("Fera", Apelidos.escrito("  A   Fera "));
		assertEquals("Boss", Apelidos.escrito("the Boss"));
		assertEquals("Osvaldo", Apelidos.escrito("Osvaldo"));
		assertEquals("Atrevida", Apelidos.escrito("Atrevida"));
		assertEquals("o", Apelidos.escrito("o"), "só o artigo não some");
		assertEquals("", Apelidos.escrito("\u00a7 # \n\t \u200b"));
		assertEquals("teimoso", Apelidos.escrito("#teimoso"), "não dá para se passar por um dos prontos");
		assertEquals("Zé Bonito", Apelidos.escrito("Zé\n\nBonito"));
		assertEquals("a a " + "x".repeat(14), Apelidos.escrito("a a a " + "x".repeat(40)), "para em 20 letras e tira um artigo só");
	}

	private static Individuo deSexo(Individuo.Sexo sexo) {
		for (int i = 0; i < 200; i++) {
			final Individuo ind = Individuo.novo(DadosGaletocraft.get().especie("taturico"), RandomSource.create(i), 10);
			if (ind.sexo() == sexo)
				return ind;
		}
		throw new AssertionError("nenhum " + sexo);
	}
}
