package br.galetocraft.client.tela;

import java.util.Arrays;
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
import org.jspecify.annotations.Nullable;

/**
 * O que sai para fora do livro: as fitas do alto, que são as abas do {@link TelaGaletario} (e a dos sons), e as orelhas da
 * beira direita, que abrem as páginas que são telas à parte ({@link TelaDoLivro}). Na beira esquerda, a do Livro de Plantas e a do
 * {@link TelaAlbum álbum de fotos}.
 */
final class Marcadores {
	/** As orelhas, de cima para baixo. O desenho de cada uma é {@code galetario/orelha_<nome>} (16×16); o nome curto, {@code orelha.<nome>}; o da dica, {@code <nome>.titulo}. */
	enum Orelha {
		CADERNETA(TelaCaderneta::new), RECADOS(TelaRecados::new), CARTELA(TelaCartela::new), ALAS(TelaAlas::new), ESTANDARTE(TelaEstandarte::new), MAPA(TelaMapa::new);

		private final Supplier<Screen> abre;

		Orelha(Supplier<Screen> abre) {
			this.abre = abre;
		}

		private String nome() {
			return name().toLowerCase(Locale.ROOT);
		}

		private String curto() {
			return Textos.s("orelha." + nome());
		}
	}

	private static final int[] CORES = { LivroAntigo.FITA_VERMELHA, LivroAntigo.FITA_VERDE, LivroAntigo.FITA_DOURADA, 0xFF8A4A1E };
	private static final int ORELHA_L = 21, ORELHA_A = 22;

	private Marcadores() {}

	/**
	 * @param aba      a fita puxada (−1 = nenhuma: a página é de uma orelha)
	 * @param orelha   a orelha da página aberta (null = a página é de uma fita)
	 * @param abrirAba o que fazer quando tocam numa fita
	 */
	static void desenhar(GuiGraphics g, Font font, Areas toque, LivroAntigo.Paginas lv, Screen tela, int aba, @Nullable Orelha orelha, IntConsumer abrirAba, int mx, int my) {
		final Minecraft mc = Minecraft.getInstance();
		final Descobertas sabe = mc.player == null ? Descobertas.VAZIA : Descobertas.de(mc.player);
		final int plumas = mc.player == null ? 0 : Plumas.de(mc.player).size(), y = lv.y() + 2;
		final String[] nomes = { Textos.s("galetario.fita.comeco"), Textos.s("galetario.fita.especies", sabe.encontradas(), DadosGaletocraft.get().totalEspecies()),
				Textos.s("galolpeteca.titulo"), Textos.s("plumas.fita", plumas, Plumas.MESTRES.size()) };
		int ate = lv.pd() - 6;
		for (int i = nomes.length - 1; i >= 0; i--) {
			final int k = i;
			ate = LivroAntigo.fita(g, font, toque, "fita" + i, ate, y, 8, CORES[i], nomes[i], i == aba, mx, my, () -> abrirAba.accept(k)) - 3;
		}
		// a fita pequena abre os sons do terreiro
		LivroAntigo.fita(g, font, toque, "sons", ate, y, 16 - font.width("♪"), Terreiro.PANO_MARROM, "♪", false, mx, my, () -> mc.setScreen(new TelaSons(tela)));
		if (toque.acesa("sons", mx, my))
			Terreiro.dica(g, font, font.split(Textos.t("opcoes.titulo"), 210), mx, my);

		// o nome vai escrito na orelha quando a janela tem lugar para todos; senão, na dica
		final int beira = lv.x() + lv.w() - 1;
		final boolean escritas = beira + ORELHA_L + 6 + Arrays.stream(Orelha.values()).mapToInt(o -> font.width(o.curto())).max().orElse(0) + 4 <= g.guiWidth();
		for (Orelha o : Orelha.values()) {
			final boolean ativa = o == orelha;
			final int oy = lv.py() + 8 + o.ordinal() * (ORELHA_A + 4), ol = ORELHA_L + (escritas ? font.width(o.curto()) + 6 : 0);
			final boolean acesa = ativa ? toque.ler("orelha." + o.nome(), beira, oy, ol, ORELHA_A, mx, my)
					: toque.por("orelha." + o.nome(), beira, oy, ol, ORELHA_A, mx, my, () -> mc.setScreen(o.abre.get()));
			if (!ativa)
				toque.folha();
			orelha(g, beira, oy, ol - (ativa || acesa ? 0 : 2), ativa ? LivroAntigo.PERGAMINHO : LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.SEPIA, acesa ? 0.12 : 0.3));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("orelha_" + o.nome()), beira + (ativa || acesa ? 3 : 1), oy + 3, 16, 16);
			if (escritas)
				g.drawString(font, o.curto(), beira + (ativa || acesa ? 22 : 20), oy + 7, ativa ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.TINTA, false);
			else if (acesa && !ativa)
				Terreiro.dica(g, font, font.split(Textos.t(o.nome() + ".titulo"), 210), mx, my);
			if (o == Orelha.RECADOS && !ativa && mc.player != null && Recados.novos(mc.player) > 0)
				TelaRecados.ponto(g, beira + ol - 5, oy - 2);
		}
		// do outro lado, os que são outros livros
		esquerda(g, font, toque, lv, 0, "plantas", escritas, false, mx, my, () -> mc.setScreen(TelaPrancheta.livro()));
		esquerda(g, font, toque, lv, 1, "album", escritas, tela instanceof TelaAlbum, mx, my, () -> mc.setScreen(new TelaAlbum()));
	}

	/** Uma orelha da beira esquerda, a tantas do alto. */
	private static void esquerda(GuiGraphics g, Font font, Areas toque, LivroAntigo.Paginas lv, int vez, String nome, boolean escrita, boolean ativa, int mx, int my, Runnable abrir) {
		final String curto = Textos.s("orelha." + nome);
		final int y = lv.py() + 8 + vez * (ORELHA_A + 4), l = ORELHA_L + (escrita ? font.width(curto) + 6 : 0), ate = lv.x() + 1;
		final boolean acesa = ativa ? toque.ler("orelha." + nome, ate - l, y, l, ORELHA_A, mx, my) : toque.por("orelha." + nome, ate - l, y, l, ORELHA_A, mx, my, abrir);
		if (!ativa)
			toque.folha();
		final int x = ate - l + (acesa || ativa ? 0 : 2);
		g.fill(x, y + 2, ate, y + ORELHA_A + 2, 0x60000000);
		g.fill(x + 1, y, ate, y + ORELHA_A, 0xFF3A2410);
		g.fill(x, y + 1, x + 1, y + ORELHA_A - 1, 0xFF3A2410);
		g.fill(x + 1, y + 1, ate, y + ORELHA_A - 1, ativa ? LivroAntigo.PERGAMINHO : LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.SEPIA, acesa ? 0.12 : 0.3));
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("orelha_" + nome), x + 2, y + 3, 16, 16);
		if (escrita)
			g.drawString(font, curto, x + 21, y + 7, ativa ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.TINTA, false);
		else if (acesa && !ativa)
			Terreiro.dica(g, font, font.split(Textos.t(nome + ".titulo"), 210), mx, my);
	}

	/** Uma folha que passa da capa, com a ponta redonda. */
	private static void orelha(GuiGraphics g, int x, int y, int w, int papel) {
		final int ate = x + w;
		g.fill(x, y + 2, ate + 1, y + ORELHA_A + 2, 0x60000000);
		g.fill(x, y, ate - 1, y + ORELHA_A, 0xFF3A2410);
		g.fill(ate - 1, y + 1, ate, y + ORELHA_A - 1, 0xFF3A2410);
		g.fill(x, y + 1, ate - 1, y + ORELHA_A - 1, papel);
	}
}
