package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import org.junit.jupiter.api.Test;

/** Os apelidos com a cara de cada espécie (pedido da pessoa dona, 30/12/2026). */
class ApelidosDaEspecieTest {
	@Test
	void todaEspecieTemOsSeusNasDuasLinguas() {
		for (Especie e : DadosGaletocraft.get().especies())
			for (Textos.Lingua l : Textos.Lingua.values()) {
				final List<String> nomes = Apelidos.daEspecie(l, e.id());
				assertTrue(nomes.size() >= 8, e.id() + " em " + l + ": " + nomes);
				assertEquals(nomes.size(), new HashSet<>(nomes).size(), e.id() + " repete em " + l);
				for (String n : nomes) {
					// cabe inteiro no cartão da Rinha, e é o que ficaria se a pessoa o escrevesse
					assertEquals(n, Apelidos.limpar(n, Renomear.TAMANHO), e.id());
					assertFalse(n.equalsIgnoreCase(e.nome()), n);
				}
			}
	}

	@Test
	void osDeUmaEspecieNaoSaoOsDaOutra() {
		for (Textos.Lingua l : Textos.Lingua.values()) {
			final List<String> todos = java.util.stream.StreamSupport.stream(DadosGaletocraft.get().especies().spliterator(), false).flatMap(e -> Apelidos.daEspecie(l, e.id()).stream()).toList();
			// uma ou outra palavra serve a dois (Miragem, Brasinha...), mas a lista não pode ser a mesma para todos
			assertTrue(new HashSet<>(todos).size() >= todos.size() * 0.9, l + ": " + new HashSet<>(todos).size() + " de " + todos.size());
		}
	}

	@Test
	void oMesmoGaletoOuveSempreOMesmo() {
		assertEquals(Apelidos.daEspecie(Textos.Lingua.PT, "taturico", 1234567), Apelidos.daEspecie(Textos.Lingua.PT, "taturico", 1234567));
		assertTrue(Apelidos.ehDaEspecie("taturico", Apelidos.daEspecie(Textos.Lingua.PT, "taturico", -7)));
		assertTrue(Apelidos.ehDaEspecie("taturico", Apelidos.daEspecie(Textos.Lingua.EN, "taturico", 3)));
		assertFalse(Apelidos.ehDaEspecie("taturico", "Escrito à mão"));
	}
}
