package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Os trabalhos que um galeto sabe, em desenho: cada um com as quatro bolinhas do nível ao lado (a verde é a que ele aprendeu
 * trabalhando) e, no fim, a lua de quem vara a noite. A dica do mouse conta o resto.
 */
final class Oficios {
	/** Um trabalho: o desenho, um vão e as bolinhas, duas a duas. Entre um trabalho e outro, outro vão. */
	static final int DESENHO = 16, LARGURA = 29, VAO = 6;
	private static final int PONTO = 5, LUA = 9;
	private static final Identifier CHEIO = id("ponto"), VAZIO = id("ponto_vazio"), APRENDIDO = id("ponto_aprendido"), DA_NOITE = id("lua");

	private Oficios() {}

	private static Identifier id(String nome) {
		return GaletocraftMod.id("trabalho/" + nome);
	}

	static void desenho(GuiGraphics g, Talento t, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, t.desenho(), x, y, DESENHO, DESENHO);
	}

	/** O desenho do trabalho e as bolinhas do nível. */
	static void um(GuiGraphics g, Talento t, int nivel, boolean aprendeu, int x, int y) {
		desenho(g, t, x, y);
		for (int i = 0; i < Talentos.NIVEL_MAXIMO; i++)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, i >= nivel ? VAZIO : aprendeu && i == nivel - 1 ? APRENDIDO : CHEIO,
					x + DESENHO + 2 + i % 2 * (PONTO + 1), y + 2 + i / 2 * (PONTO + 1), PONTO, PONTO);
	}

	/** De que largura é a fila desta espécie. */
	static int largura(String especie) {
		final int n = Talentos.de(especie).size();
		return Math.max(0, n * (LARGURA + VAO) - VAO) + (Talentos.varaANoite(especie) ? VAO + LUA : 0);
	}

	/**
	 * A fila inteira, para ler com o mouse ou o teclado.
	 *
	 * @param dele o galeto, com o que ele aprendeu; null = a espécie, como ela nasce
	 */
	static void fila(GuiGraphics g, Font font, Areas toque, String especie, @Nullable Guardado dele, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		for (Map.Entry<Talento, Integer> e : (dele == null ? Talentos.de(especie) : Talentos.de(dele)).entrySet()) {
			final Talento t = e.getKey();
			um(g, t, e.getValue(), dele != null && Talentos.aprendeu(dele, t), x, y);
			if (toque.ler("trabalho." + t.id(), x, y, LARGURA, DESENHO, mx, my))
				dica.addAll(dica(font, t, especie, dele));
			x += LARGURA + VAO;
		}
		if (!Talentos.varaANoite(especie))
			return;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, DA_NOITE, x, y + (DESENHO - LUA) / 2, LUA, LUA);
		if (toque.ler("trabalho.noite", x - 1, y + 2, LUA + 2, DESENHO - 4, mx, my))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("oficio.noite")));
	}

	/** O nome, o que faz e quanto falta para ele aprender mais um nível. */
	private static List<FormattedCharSequence> dica(Font font, Talento t, String especie, @Nullable Guardado dele) {
		final int nasce = Talentos.nivel(especie, t);
		final List<FormattedCharSequence> l = new ArrayList<>(Galinheiro.frase(font, 0xFFC23D, Textos.t("oficio.nivel", t.nome(), dele == null ? nasce : Talentos.nivel(dele, t))));
		l.addAll(Galinheiro.frase(font, 0xFFF4E0, t.frase()));
		if (dele == null)
			return l;
		if (Talentos.aprendeu(dele, t))
			l.addAll(Galinheiro.frase(font, 0xB8F0A0, Textos.t("oficio.aprendeu")));
		else if (nasce < Talentos.NIVEL_MAXIMO)
			l.addAll(Galinheiro.frase(font, 0xDCC3A0, Textos.t("oficio.falta", dele.memoria().servicos(t), Talentos.PARA_APRENDER)));
		return l;
	}
}
