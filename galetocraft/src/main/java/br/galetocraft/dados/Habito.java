package br.galetocraft.dados;

import java.util.List;

import com.google.gson.JsonObject;

/**
 * O hábito de uma espécie na Rinha: o jeito de brigar que o jogador aprende a ler ("abre chamando a Chuva"). Vale para os
 * indomados e para os galetos dos Mestres. Fonte: HABITOS, em ferramentas/revisao_golpes.py.
 *
 * @param texto  a frase que aparece na aba Adversário e no Galetário
 * @param regras em ordem: vale a primeira cuja condição acontece e que dá para cumprir; sem nenhuma, escolhe ao acaso
 */
public record Habito(String texto, List<Regra> regras) {
	/** O galeto já aprendeu algum golpe que o hábito pede? (Os muito novos ainda atacam ao acaso.) */
	public boolean cabeEm(List<Golpe> golpes) {
		final List<String> pedidos = regras.stream().flatMap(r -> r.golpes().stream()).filter(id -> !"concentracao".equals(id)).toList();
		return pedidos.isEmpty() || golpes.stream().anyMatch(g -> pedidos.contains(g.id()));
	}

	/**
	 * @param quando condição, nos mesmos termos dos golpes (null = sempre)
	 * @param golpes ids em ordem de preferência (vazio = usa {@code usa})
	 * @param usa    "mais_forte", "mais_caro" (junta fôlego até poder), "mais_barato", "outro_elemento" ou "repete"
	 */
	public record Regra(JsonObject quando, List<String> golpes, String usa) {}
}
