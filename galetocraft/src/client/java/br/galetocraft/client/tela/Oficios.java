package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Jeito;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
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
	private static final int PONTO = 5, LUA = 9, COLUNA = 18;
	/** Os desenhos de quem a pessoa ainda não conhece: só o vulto, a tinta. */
	private static final int VULTO = 0xFF4A3A2C;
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
			bolinha(g, i, nivel, aprendeu, x + DESENHO + 2 + i % 2 * (PONTO + 1), y + 2 + i / 2 * (PONTO + 1));
	}

	private static void bolinha(GuiGraphics g, int i, int nivel, boolean aprendeu, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, i >= nivel ? VAZIO : aprendeu && i == nivel - 1 ? APRENDIDO : CHEIO, x, y, PONTO, PONTO);
	}

	/** De que largura é a fila de um galeto desta espécie, com o jeito dele no fim. */
	static int largura(String especie) {
		final int n = Talentos.de(especie).size();
		return n == 0 ? 0 : n * (LARGURA + VAO) + (Talentos.varaANoite(especie) ? LUA + VAO : 0) + DESENHO;
	}

	/**
	 * A fila inteira, para ler com o mouse ou o teclado.
	 *
	 * @param toque null = só o desenho
	 * @param dele  o galeto, com o que ele aprendeu; null = a espécie, como ela nasce
	 */
	static void fila(GuiGraphics g, Font font, @Nullable Areas toque, String especie, @Nullable Guardado dele, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		for (Map.Entry<Talento, Integer> e : (dele == null ? Talentos.de(especie) : Talentos.de(dele)).entrySet()) {
			final Talento t = e.getKey();
			um(g, t, e.getValue(), dele != null && Talentos.aprendeu(dele, t), x, y);
			if (toque != null && toque.ler("trabalho." + t.id(), x, y, LARGURA, DESENHO, mx, my))
				dica.addAll(dica(font, t, especie, dele));
			x += LARGURA + VAO;
		}
		if (Talentos.varaANoite(especie)) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, DA_NOITE, x, y + (DESENHO - LUA) / 2, LUA, LUA);
			if (toque != null && toque.ler("trabalho.noite", x - 1, y + 2, LUA + 2, DESENHO - 4, mx, my))
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("oficio.noite")));
			x += LUA + VAO;
		}
		if (dele == null || Talentos.de(especie).isEmpty())
			return;
		final Jeito j = Jeito.de(dele);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, j.desenho(), x, y, DESENHO, DESENHO);
		if (toque != null && toque.ler("trabalho.jeito", x, y, DESENHO, DESENHO, mx, my))
			dica.addAll(doJeito(font, j));
	}

	/** O jeito dele, e o que ele traz de bom. */
	static List<FormattedCharSequence> doJeito(Font font, Jeito j) {
		final List<FormattedCharSequence> l = new ArrayList<>(Galinheiro.frase(font, 0xFFC23D, Textos.t("jeito.titulo", j.nome())));
		l.addAll(Galinheiro.frase(font, 0xFFF4E0, j.frase()));
		return l;
	}

	/** De que largura são os da espécie no canto da prancha dela, com a lua. */
	static int larguraNoCanto(String especie, boolean conhece) {
		return Talentos.de(especie).size() * COLUNA + (conhece && Talentos.varaANoite(especie) ? LUA + 2 : 0);
	}

	/**
	 * Os da espécie no canto da prancha dela, da direita para a esquerda a partir de {@code fim}, com as bolinhas embaixo. Quem ainda
	 * não capturou uma vê só os vultos.
	 */
	static void canto(GuiGraphics g, Font font, Areas toque, String especie, boolean conhece, int fim, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final Map<Talento, Integer> sabe = Talentos.de(especie);
		int x = fim - sabe.size() * COLUNA;
		final List<FormattedCharSequence> daqui = new ArrayList<>();
		if (conhece && Talentos.varaANoite(especie)) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, DA_NOITE, x - LUA - 2, y + (DESENHO - LUA) / 2, LUA, LUA);
			if (toque.ler("trabalho.noite", x - LUA - 3, y + 2, LUA + 2, DESENHO - 4, mx, my))
				daqui.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("oficio.noite")));
		}
		for (Map.Entry<Talento, Integer> e : sabe.entrySet()) {
			final Talento t = e.getKey();
			if (conhece) {
				desenho(g, t, x + 1, y);
				for (int i = 0; i < Talentos.NIVEL_MAXIMO; i++) // encostadas: a borda de uma é a borda da outra
					bolinha(g, i, e.getValue(), false, x + i * (PONTO - 1), y + DESENHO + 1);
			} else {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, t.desenho(), x + 1, y, DESENHO, DESENHO, VULTO);
			}
			if (toque.ler("trabalho." + t.id(), x, y, COLUNA, DESENHO + PONTO + 1, mx, my))
				daqui.addAll(conhece ? dica(font, t, especie, null) : font.split(Textos.t("especie.trabalho.oculto"), 200));
			x += COLUNA;
		}
		if (daqui.isEmpty())
			return;
		dica.clear(); // o quadro em volta diz que o modelo gira
		dica.addAll(daqui);
	}

	/** A fila de um galeto no meio da dica do mouse. */
	record NaDica(Guardado quem) implements ClientTooltipComponent {
		@Override
		public int getHeight(Font font) {
			return DESENHO + 3;
		}

		@Override
		public int getWidth(Font font) {
			return largura(quem.especie());
		}

		@Override
		public void renderImage(Font font, int x, int y, int w, int h, GuiGraphics g) {
			fila(g, font, null, quem.especie(), quem, x, y, 0, 0, List.of());
		}
	}

	/** O nome, o que faz e quanto falta para ele aprender mais um nível. */
	private static List<FormattedCharSequence> dica(Font font, Talento t, String especie, @Nullable Guardado dele) {
		final int nasce = Talentos.nivel(especie, t);
		final List<FormattedCharSequence> l = new ArrayList<>(Galinheiro.frase(font, 0xFFC23D, Textos.t("oficio.nivel", t.nome(), dele == null ? nasce : Talentos.nivel(dele, t))));
		l.addAll(Galinheiro.frase(font, 0xFFF4E0, t.frase()));
		if (dele == null)
			return l;
		if (Talentos.aprendeu(dele, t)) {
			for (String s : new String[] { "oficio.aprendeu", dele.memoria().comObraPrima(t) ? "oficio.obra_prima" : "oficio.falta_mostrar" })
				l.addAll(Galinheiro.frase(font, 0xB8F0A0, Textos.t(s)));
		} else if (nasce < Talentos.NIVEL_MAXIMO)
			l.addAll(Galinheiro.frase(font, 0xDCC3A0, Textos.t("oficio.falta", dele.memoria().servicos(t), Talentos.PARA_APRENDER)));
		return l;
	}
}
