package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * O que sai para fora do livro: as fitas do alto, que são as abas do {@link TelaGaletario} (e a dos sons), e as orelhas da
 * beira direita, que abrem as páginas que são telas à parte ({@link TelaDoLivro}).
 */
final class Marcadores {
	private record Area(int x, int y, int w, int h, Runnable acao) {
		boolean tem(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	/** As orelhas, de cima para baixo. O desenho de cada uma é {@code galetario/orelha_<nome>} (16×16), e a dica, {@code <nome>.titulo}. */
	enum Orelha {
		CADERNETA(TelaCaderneta::new), RECADOS(TelaRecados::new), CARTELA(TelaCartela::new), ALAS(TelaAlas::new), ESTANDARTE(TelaEstandarte::new), MAPA(TelaMapa::new);

		private final Supplier<Screen> abre;

		Orelha(Supplier<Screen> abre) {
			this.abre = abre;
		}

		private String nome() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private static final int[] CORES = { LivroAntigo.FITA_VERMELHA, LivroAntigo.FITA_VERDE, LivroAntigo.FITA_DOURADA, 0xFF8A4A1E };
	private static final int ORELHA_L = 21, ORELHA_A = 22;

	private final List<Area> areas = new ArrayList<>();

	/**
	 * @param aba      a fita puxada (−1 = nenhuma: a página é de uma orelha)
	 * @param orelha   a orelha da página aberta (null = a página é de uma fita)
	 * @param abrirAba o que fazer quando clicam numa fita
	 */
	void desenhar(GuiGraphics g, Font font, LivroAntigo.Paginas lv, Screen tela, int aba, Orelha orelha, IntConsumer abrirAba, int mx, int my) {
		areas.clear();
		final Minecraft mc = Minecraft.getInstance();
		final Descobertas sabe = mc.player == null ? Descobertas.VAZIA : Descobertas.de(mc.player);
		final int plumas = mc.player == null ? 0 : Plumas.de(mc.player).size(), y = lv.y();
		final String[] nomes = { Textos.s("galetario.fita.comeco"), Textos.s("galetario.fita.especies", sabe.encontradas(), DadosGaletocraft.get().totalEspecies()),
				Textos.s("galolpeteca.titulo"), Textos.s("plumas.fita", plumas, Plumas.MESTRES.size()) };
		int fx = lv.pd() - 6;
		for (int i = nomes.length - 1; i >= 0; i--) {
			final int fw = font.width(nomes[i]) + 8, k = i;
			fx -= fw;
			final Area a = area(fx, y + 2, fw, 20, () -> abrirAba.accept(k));
			LivroAntigo.fita(g, font, fx, y + 2, fw, i == aba ? 17 : a.tem(mx, my) ? 15 : 13, CORES[i], nomes[i], i == aba);
			fx -= 3;
		}
		// a fita pequena abre os sons do terreiro
		fx -= 16;
		final Area sons = area(fx, y + 2, 16, 20, () -> mc.setScreen(new TelaSons(tela)));
		LivroAntigo.fita(g, font, fx, y + 2, 16, sons.tem(mx, my) ? 15 : 13, Terreiro.PANO_MARROM, "♪", false);
		if (sons.tem(mx, my))
			Terreiro.dica(g, font, font.split(Textos.t("opcoes.titulo"), 210), mx, my);

		for (Orelha o : Orelha.values()) {
			final boolean ativa = o == orelha;
			final Area a = area(lv.x() + lv.w() - 1, lv.py() + 8 + o.ordinal() * (ORELHA_A + 4), ORELHA_L, ORELHA_A, () -> {
				if (!ativa)
					mc.setScreen(o.abre.get());
			});
			final boolean sobre = a.tem(mx, my);
			orelha(g, a, ativa || sobre ? 0 : 2, ativa ? LivroAntigo.PERGAMINHO : LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.SEPIA, sobre ? 0.12 : 0.3), o.nome());
			if (o == Orelha.RECADOS && !ativa && mc.player != null && Recados.novos(mc.player) > 0)
				TelaRecados.ponto(g, a.x() + a.w() - 5, a.y() - 2);
			if (sobre && !ativa)
				Terreiro.dica(g, font, font.split(Textos.t(o.nome() + ".titulo"), 210), mx, my);
		}
	}

	/** Uma folha que passa da capa, com o desenho nela; {@code dentro} = quanto dela ainda está escondido no livro. */
	private static void orelha(GuiGraphics g, Area a, int dentro, int papel, String nome) {
		final int x = a.x(), y = a.y(), ate = x + a.w() - dentro;
		g.fill(x, y + 2, ate + 1, y + a.h() + 2, 0x60000000);
		g.fill(x, y, ate - 1, y + a.h(), 0xFF3A2410);
		g.fill(ate - 1, y + 1, ate, y + a.h() - 1, 0xFF3A2410);
		g.fill(x, y + 1, ate - 1, y + a.h() - 1, papel);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("orelha_" + nome), ate - 18, y + 3, 16, 16);
	}

	private Area area(int x, int y, int w, int h, Runnable acao) {
		final Area a = new Area(x, y, w, h, acao);
		areas.add(a);
		return a;
	}

	boolean clicar(double x, double y) {
		for (Area a : List.copyOf(areas))
			if (a.tem(x, y)) {
				a.acao().run();
				return true;
			}
		return false;
	}
}
