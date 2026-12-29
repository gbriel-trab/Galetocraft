package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import br.galetocraft.texto.Textos;

/** O nome que a pessoa dá mora junto com o nome de guerra, e um não apaga o outro. */
class NomeProprioTest {
	@Test
	void osDoisNomesConvivem() {
		Memoria m = Memoria.NOVA;
		assertEquals("", m.nomeProprio());
		m = m.comNome("Bolinha");
		assertEquals("Bolinha", m.nomeProprio());
		assertEquals("", m.guerra());
		m = m.comApelido("#teimoso");
		assertEquals("Bolinha", m.nomeProprio());
		assertEquals("#teimoso", m.guerra());
		assertEquals("Trovão", m.comNome("Trovão").nomeProprio());
		assertEquals("#teimoso", m.comNome("Trovão").guerra());
		assertEquals("#teimoso", m.comNome("").apelido(), "sem nome próprio, fica como sempre foi");
		assertEquals("Bolinha", m.comApelido("").nomeProprio());
		assertEquals("", Memoria.NOVA.comApelido("Rainha do Milho").nomeProprio(), "nome de guerra de antes não vira nome próprio");
		assertEquals("Rainha do Milho", Memoria.NOVA.comApelido("Rainha do Milho").guerra());
	}

	@Test
	void oJogoOChamaPeloNome() {
		assertEquals("Bolinha", Apelidos.chamado("pirococo", Memoria.NOVA.comNome("Bolinha").apelido()));
		assertEquals("Pirococó", Apelidos.chamado("pirococo", Memoria.NOVA.apelido()));
	}

	@Test
	void oNomeEscritoSaiLimpo() {
		assertEquals("Bolinha", Renomear.limpar("  Bolinha  "));
		assertEquals("Bolinha", Renomear.limpar("=Bol=inha="), "o sinal que separa os dois nomes não entra");
		assertTrue(Renomear.limpar("Um nome comprido demais para caber").length() <= Renomear.TAMANHO);
		assertEquals("", Renomear.limpar(" \n\t "));
		for (Textos.Lingua l : Textos.Lingua.values()) {
			final String[] ideias = l.textos().get("galetocraft.renomear.ideias").split(",");
			assertTrue(ideias.length >= 20);
			assertTrue(Arrays.stream(ideias).allMatch(i -> i.equals(Renomear.limpar(i))), "todo nome sorteado cabe: " + String.join(",", ideias));
		}
	}
}
