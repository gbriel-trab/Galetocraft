package br.galetocraft.dados;

/**
 * Um vínculo de golpe de uma espécie (current_moves): 5 originais + 25 aprendíveis por espécie.
 * Efeitos especiais ainda são texto documental; o motor da Rinha só vai executar o que estiver estruturado.
 *
 * @param elemento  null para golpes sem elemento (suportes)
 * @param categoria "fisico", "magico", "suporte"... (null quando o banco não define)
 * @param poder     null para golpes sem dano
 */
public record Golpe(int especie, String grupo, int posicao, String id, String nome, Elemento elemento,
		String categoria, Integer poder, Integer energia, String efeito) {

	public boolean original() {
		return "original".equals(grupo);
	}

	public boolean causaDano() {
		return poder != null && poder > 0;
	}
}
