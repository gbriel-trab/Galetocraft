package br.galetocraft.teste.cena;

/**
 * Teste no jogo de verdade de uma parte do mod. Rodar com GALETO_MODULO=Nome (a classe é
 * br.galetocraft.teste.cena.&lt;Nome&gt;Cena; vários nomes separados por vírgula rodam no mesmo mundo, um depois do outro).
 */
@FunctionalInterface
public interface CenaNoJogo {
	void rodar(Palco palco) throws Exception;
}
