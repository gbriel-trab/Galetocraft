package br.galetocraft.captura;

import java.util.regex.Pattern;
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
	private static final Pattern ID = Pattern.compile("\\|[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$");

	private Assinatura() {}

	public static String de(Guardado g) {
		return g.especie() + "|" + Apelidos.sexo(g.individuo()) + "|" + g.memoria().apelido();
	}

	/** O mesmo, com quem ele é no fim: continua sendo ele depois de mudar de nome ou de evoluir. */
	public static String comId(Guardado g) {
		return de(g) + "|" + g.id();
	}

	/** Esta anotação é deste galeto? As antigas não têm o id, e valem pelo que está escrito. */
	public static boolean eh(Guardado g, String assinado) {
		return ID.matcher(assinado).find() ? assinado.endsWith("|" + g.id()) : assinado.equals(de(g));
	}

	/** Sem o id do fim, se ela tem um. */
	public static String semId(String assinado) {
		return ID.matcher(assinado).replaceFirst("");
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
		final String apelido = semId(quem[2]), proprio = Apelidos.proprio(apelido), guerra = Apelidos.guerra(apelido);
		final String nome = !proprio.isEmpty() ? proprio : esp == null ? quem[0] : esp.nome();
		return guerra.isEmpty() ? nome : Textos.em(l, "apelido.completo." + quem[1], nome,
				guerra.startsWith("#") ? Textos.em(l, "apelido." + guerra.substring(1) + "." + quem[1]) : guerra);
	}
}
