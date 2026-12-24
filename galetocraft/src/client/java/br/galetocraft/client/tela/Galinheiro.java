package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** O que o Bando e o Plantel desenham igual: peças do galinheiro (ferramentas/gerar_sprites_bando.py) e a dica de um galeto. */
final class Galinheiro {
	/** Largura das dicas, em pontos da tela. */
	static final int DICA_L = 200;
	static final int DICA_SUAVE = 0xDCC3A0;
	/** Lado da peninha de quem solta penas douradas ao andar (ferramentas/gerar_pena_dourada.py). */
	static final int PENA = 12;

	private Galinheiro() {}

	static Identifier sprite(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "bando/" + nome);
	}

	static void sprite(GuiGraphics g, String nome, int x, int y, int w, int h) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(nome), x, y, w, h);
	}

	static boolean sobre(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** Uma frase da dica, na cor pedida, já quebrada na largura. */
	static List<FormattedCharSequence> frase(Font font, int cor, Component texto) {
		return font.split(texto.copy().withColor(cor), DICA_L);
	}

	/** A peninha de quem solta penas douradas ao andar; de quem não solta, nada. */
	static void pena(GuiGraphics g, EquipeTreinador.Guardado quem, int x, int y) {
		if (quem.individuo().penaDourada())
			sprite(g, "pena_dourada", x, y, PENA, PENA);
	}

	/** O que a peninha quer dizer. */
	static List<FormattedCharSequence> dicaDaPena(Font font) {
		return frase(font, 0xFFC23D, Textos.t("pena_dourada.dica", PenaDourada.N.umEm()));
	}

	/** {@link #dica}, a marmita ou o adereço que ele leva e, para quem tem a pena dourada, o que ela quer dizer. */
	static List<FormattedCharSequence> dicaComPena(Font font, EquipeTreinador.Guardado g) {
		final List<FormattedCharSequence> l = dica(font, g);
		if (g.leva() != null)
			l.addAll(frase(font, 0xFFC23D, Textos.t("agrado.leva", g.leva().nome(Textos.Lingua.daTela()))));
		if (g.individuo().penaDourada())
			l.addAll(dicaDaPena(font));
		return l;
	}

	/** Quem é o galeto: nome na cor do elemento, sexo e nível, elementos e a soma do Sangue e da Têmpera (para comparar dois iguais). */
	static List<FormattedCharSequence> dica(Font font, EquipeTreinador.Guardado g) {
		final Especie esp = DadosGaletocraft.get().especie(g.especie());
		final Individuo ind = g.individuo();
		final List<FormattedCharSequence> l = new ArrayList<>(frase(font, 0xFFF4E0, Apelidos.nome(g)));
		final MutableComponent linha = Component.literal(ind.sexo().simbolo + " ").append(Textos.t("bando.nivel", ind.nivel())).withColor(0xFFF4E0);
		if (esp != null)
			for (Elemento e : esp.elementos())
				linha.append(Component.literal("  " + e.nome(Textos.Lingua.daTela())).withColor(e.cor));
		l.addAll(font.split(linha, DICA_L));
		int sangue = 0, tempera = 0;
		for (Atributo a : Atributo.values()) {
			sangue += ind.sangue(a);
			tempera += ind.tempera(a);
		}
		l.addAll(frase(font, DICA_SUAVE, Textos.t("plantel.sangue_tempera", sangue, tempera)));
		return l;
	}
}
