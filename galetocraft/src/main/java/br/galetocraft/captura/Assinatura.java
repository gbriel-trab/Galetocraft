package br.galetocraft.captura;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;

/**
 * Um galeto anotado numa linha só, para outro se lembrar dele mesmo depois de solto ou trocado: "espécie|sexo|nome de guerra".
 * É assim que se guarda quem ensinou um golpe e quem são os pais, os avós e o padrinho.
 */
public final class Assinatura {
	private Assinatura() {}

	public static String de(Guardado g) {
		return g.especie() + "|" + Apelidos.sexo(g.individuo()) + "|" + g.memoria().apelido();
	}

	/** O id da espécie ("" se não há ninguém anotado). */
	public static String especie(String quem) {
		return quem.split("\\|", 2)[0];
	}

	public static boolean femea(String quem) {
		final String[] p = quem.split("\\|", 3);
		return p.length > 1 && p[1].equals("f");
	}

	/** Como se lê: "Taturico, o Teimoso". "" se ninguém está anotado. */
	public static String nome(Lingua l, String assinado) {
		final String[] quem = assinado.split("\\|", 3);
		if (quem.length < 3)
			return "";
		final Especie esp = DadosGaletocraft.get().especie(quem[0]);
		final String nome = esp == null ? quem[0] : esp.nome();
		return quem[2].isEmpty() ? nome : Textos.em(l, "apelido.completo." + quem[1], nome,
				quem[2].startsWith("#") ? Textos.em(l, "apelido." + quem[2].substring(1) + "." + quem[1]) : quem[2]);
	}
}
