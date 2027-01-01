package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Nomes;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A dica de um golpe: nome na cor do elemento, "Fogo · Mágico · poder 40 · 20 Fôl" e o que ele faz. */
final class DicaGolpe {
	private DicaGolpe() {}

	static List<FormattedCharSequence> linhas(Font font, Aprendizado.Item i) {
		final Lingua l = Lingua.daTela();
		final List<FormattedCharSequence> d = new ArrayList<>(Galinheiro.frase(font, i.elemento() == null || i.elemento() == Elemento.NEUTRO
				? 0xFFF4E0 : i.elemento().cor, Component.literal(i.nome(l))));
		d.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Component.literal(TelaBase.fatos(i.elemento() == null ? "" : i.elemento().nome(l),
				Simples.ligado() && i.poder() != null && i.poder() > 0 ? "" : Nomes.categoria(l, i.categoria()), TelaBase.poder(i.id(), i.poder()), TelaBase.custo(i.energia(), "")))));
		d.addAll(Galinheiro.frase(font, 0xFFF4E0, Component.literal(i.descricao(l))));
		return d;
	}
}
