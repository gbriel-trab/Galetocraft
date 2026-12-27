package br.galetocraft.client.foto;

import java.util.List;

import br.galetocraft.foto.Foto;
import br.galetocraft.foto.Pose;

/**
 * Uma terra pintada com alguém nela, como num gibi: o fundo e as figuras são os das fotos.
 *
 * @param fundo a terra ("savana", "edo"...)
 */
public record Quadrinho(String fundo, Foto.Hora hora, List<Quem> quem) {
	/**
	 * @param grupo  a espécie, ou {@link #GENTE}
	 * @param figura a pose do galeto, ou o corpo da pessoa
	 * @param x      onde fica o meio dela, e {@code pe} o chão em que ela pisa, contados na foto inteira: quem pisa abaixo dela aparece só até onde cabe
	 * @param larg   ela diminui até caber nesta largura e em {@code alt}
	 * @param virado olha para a esquerda
	 * @param vulto  só o contorno dela, escuro
	 */
	public record Quem(String grupo, String figura, int x, int pe, int larg, int alt, boolean virado, boolean vulto) {}

	private static final String GENTE = "gente";

	public static Quem galeto(String especie, Pose pose, int x, int pe, int larg, int alt, boolean virado, boolean vulto) {
		return new Quem(especie, pose.id(), x, pe, larg, alt, virado, vulto);
	}

	public static Quem pessoa(String corpo, int x, int pe) {
		return new Quem(GENTE, corpo, x, pe, Revelar.LARG, Revelar.ALT, false, false);
	}

	static boolean gente(Quem q) {
		return q.grupo.equals(GENTE);
	}
}
