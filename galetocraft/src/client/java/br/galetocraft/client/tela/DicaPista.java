package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.Especie;
import br.galetocraft.galista.Pistas;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;

/** A pista que um galista de passagem contou, na dica do mouse do Galetário. */
final class DicaPista {
	private DicaPista() {}

	/** Onde a espécie mora e quem contou, ou nada se ninguém contou ou se o jogador já a capturou. */
	static List<FormattedCharSequence> linhas(Font font, Descobertas d, Especie e) {
		final String quem = d.pistas().get(e.id());
		if (quem == null || d.conhecimento(e.id()) == Descobertas.Conhecimento.CAPTURADA)
			return List.of();
		final List<FormattedCharSequence> l = new java.util.ArrayList<>(font.split(Pistas.texto(e).withColor(0xFFC23D), 200));
		l.addAll(font.split(Textos.t("galista.tela.quem_contou", quem).withColor(0xDCC3A0), 200));
		return l;
	}
}
