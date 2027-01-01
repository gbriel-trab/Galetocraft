package br.galetocraft.client.tela;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.foto.Album;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * O que sai para fora do livro: as fitas do alto, que são as abas do {@link TelaGaletario} (e a dos sons), e as orelhas da
 * beira direita, os recados, o mapa e o Atlas das regiões. Na beira esquerda, a do Livro de Plantas e a do {@link TelaAlbum álbum de fotos}. Tudo o que há
 * para cumprir mora numa fita só, a das metas; as plumas, a cartela, os quadros e o estandarte se abrem por ela, e têm a volta na beira
 * esquerda.
 */
final class Marcadores {
	/** As orelhas, de cima para baixo. O desenho de cada uma é {@code galetario/orelha_<nome>} (16×16); o nome curto, {@code orelha.<nome>}; o da dica, {@code <nome>.titulo}. */
	enum Orelha {
		RECADOS(TelaRecados::new, p -> !Recados.de(p).isEmpty()), MAPA(TelaMapa::new, p -> true), ATLAS(TelaAtlas::new, p -> !Andancas.de(p).isEmpty());

		private final Supplier<Screen> abre;
		/** O livro começa fino: a orelha só nasce quando há o que ver nela. */
		private final Predicate<Player> ja;

		Orelha(Supplier<Screen> abre, Predicate<Player> ja) {
			this.abre = abre;
			this.ja = ja;
		}

		private String nome() {
			return name().toLowerCase(Locale.ROOT);
		}

		private String curto() {
			return Textos.s("orelha." + nome());
		}
	}

	private static final int[] CORES = { LivroAntigo.FITA_VERMELHA, LivroAntigo.FITA_VERDE, LivroAntigo.FITA_DOURADA, 0xFF8A4A1E };
	/** A fita que não é uma aba do Galetário: abre a {@link TelaCaderneta}. */
	private static final int METAS = 3;
	private static final int ORELHA_L = 21, ORELHA_A = 22;

	private Marcadores() {}

	/**
	 * @param aba      a aba do Galetário que está aberta (−1 = nenhuma: a página é uma tela à parte)
	 * @param orelha   a orelha da página aberta (null = a página é de uma fita)
	 * @param abrirAba o que fazer quando tocam numa fita
	 */
	static void desenhar(GuiGraphics g, Font font, Areas toque, LivroAntigo.Paginas lv, Screen tela, int aba, @Nullable Orelha orelha, IntConsumer abrirAba, int mx, int my) {
		final Minecraft mc = Minecraft.getInstance();
		final Descobertas sabe = mc.player == null ? Descobertas.VAZIA : Descobertas.de(mc.player);
		final int feitas = mc.player == null ? 0 : Agora.feitas(mc.player).size(), y = lv.y() + 2;
		final boolean filha = filha(tela, aba);
		final String[] nomes = { Textos.s("galetario.fita.comeco"), Textos.s("galetario.fita.especies", sabe.encontradas(), DadosGaletocraft.get().totalEspecies()),
				Textos.s("galolpeteca.titulo"), Textos.s("metas.fita", feitas, Meta.values().length) };
		int ate = lv.pd() - 6;
		for (int i = nomes.length - 1; i >= 0; i--) {
			final int k = i;
			ate = LivroAntigo.fita(g, font, toque, "fita" + i, ate, y, 8, CORES[i], nomes[i], i == METAS ? filha || tela instanceof TelaCaderneta : i == aba, mx, my, k == METAS ? () -> mc.setScreen(new TelaCaderneta()) : () -> abrirAba.accept(k)) - 3;
		}
		// a fita da engrenagem abre os ajustes
		final int engrenagem = LivroAntigo.fita(g, font, toque, "ajustes", ate, y, 17, Terreiro.PANO_MARROM, "", false, mx, my, () -> mc.setScreen(new TelaSons(tela)));
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("mapa/botao_opcoes"), engrenagem + 4, y + (toque.acesa("ajustes", mx, my) ? 5 : 3), 9, 9);
		if (toque.acesa("ajustes", mx, my))
			Terreiro.dica(g, font, font.split(Textos.t("opcoes.titulo"), 210), mx, my);

		// o nome vai escrito na orelha quando a janela tem lugar para todos; senão, na dica
		final int beira = lv.x() + lv.w() - 1;
		final boolean escritas = beira + ORELHA_L + 6 + Arrays.stream(Orelha.values()).mapToInt(o -> font.width(o.curto())).max().orElse(0) + 4 <= g.guiWidth();
		int vez = 0;
		for (Orelha o : Orelha.values()) {
			final boolean ativa = o == orelha;
			if (!ativa && (mc.player == null || !o.ja.test(mc.player)))
				continue;
			final int oy = lv.py() + 8 + vez++ * (ORELHA_A + 4), ol = ORELHA_L + (escritas ? font.width(o.curto()) + 6 : 0);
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
		vez = 0;
		if (filha)
			esquerda(g, font, toque, lv, vez++, "voltar", escritas, false, mx, my, () -> mc.setScreen(new TelaCaderneta()));
		if (mc.player != null && Guia.de(mc.player).fez(Passo.POLEIRO))
			esquerda(g, font, toque, lv, vez++, "plantas", escritas, false, mx, my, () -> mc.setScreen(TelaPrancheta.livro()));
		if (tela instanceof TelaAlbum || mc.player != null && !Album.de(mc.player).equals(Album.VAZIO))
			esquerda(g, font, toque, lv, vez, "album", escritas, tela instanceof TelaAlbum, mx, my, () -> mc.setScreen(new TelaAlbum()));
	}

	/** As páginas que se abrem pelas metas. */
	private static boolean filha(Screen tela, int aba) {
		return aba == METAS || tela instanceof TelaCartela || tela instanceof TelaAlas || tela instanceof TelaEstandarte;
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
