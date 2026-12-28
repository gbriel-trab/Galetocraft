package br.galetocraft.dados;

import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Um vínculo de golpe de uma espécie (current_moves): 5 originais + 25 aprendíveis por espécie.
 * Efeitos especiais ainda são texto documental; o motor da Rinha só vai executar o que estiver estruturado.
 *
 * @param elemento  null para golpes sem elemento (suportes)
 * @param categoria "fisico", "magico", "suporte"... (null quando o banco não define)
 * @param poder     null para golpes sem dano
 */
public record Golpe(int especie, String grupo, int posicao, String id, String nome, Elemento elemento,
		String categoria, Integer poder, Integer energia, String efeito, String descricao, String estado,
		Double chanceEstado, com.google.gson.JsonObject efeitoNucleo) {

	/** Nome na língua de quem lê. */
	public String nome(Lingua l) {
		return Textos.dado(l, "golpe." + id, nome);
	}

	/** O que o golpe faz, na língua de quem lê ("" se ele só causa dano). */
	public String descricao(Lingua l) {
		return Textos.dado(l, "golpe." + id + ".efeito", descricao == null ? "" : Nomes.texto(descricao));
	}

	/** Número do efeito estruturado do núcleo (ex.: "cura_hp_maximo"), ou o padrão. */
	public double numero(String chave, double padrao) {
		return efeitoNucleo != null && efeitoNucleo.has(chave) && efeitoNucleo.get(chave).isJsonPrimitive()
				&& efeitoNucleo.get(chave).getAsJsonPrimitive().isNumber() ? efeitoNucleo.get(chave).getAsDouble() : padrao;
	}

	public boolean marca(String chave) {
		return efeitoNucleo != null && efeitoNucleo.has(chave) && efeitoNucleo.get(chave).isJsonPrimitive()
				&& efeitoNucleo.get(chave).getAsJsonPrimitive().isBoolean() && efeitoNucleo.get(chave).getAsBoolean();
	}

	/** O mesmo golpe saindo com outro elemento (Oitava Volta). */
	public Golpe comElemento(Elemento outro) {
		return new Golpe(especie, grupo, posicao, id, nome, outro, categoria, poder, energia, efeito, descricao, estado, chanceEstado, efeitoNucleo);
	}

	public boolean original() {
		return "original".equals(grupo);
	}

	public boolean causaDano() {
		return poder != null && poder > 0;
	}
}
