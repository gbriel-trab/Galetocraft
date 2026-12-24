package br.galetocraft.client.tela;

import java.util.List;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Regras;
import br.galetocraft.meta.Cartela;
import br.galetocraft.meta.MetaDaCartela;
import br.galetocraft.meta.Tinta;
import br.galetocraft.rinha.XpBando;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Cartela do terreiro, numa página do Galetário: à esquerda a folha com os nove desenhos (a frase aparece ao passar o mouse); à
 * direita o prêmio, a linha em que falta menos, quantas cartelas já se fecharam e com quantas o carimbo muda de tinta.
 */
public class TelaCartela extends TelaDoLivro {
	/** O desenho tem 24 de lado e aparece no dobro; em volta dele, a casa. */
	private static final int DESENHO = 24, CASA = 52, VAO = 2, MARGEM = 6, TITULO = 19;
	private static final int CASA_PAPEL = 0xFFF3E4BE, CASA_SOBRE = 0xFFFFF6D8, OURO = 0xFFC98A1E;

	public TelaCartela() {
		super(Textos.t("cartela.titulo"), Marcadores.Orelha.CARTELA);
	}

	static Identifier sprite(String nome) {
		return Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "cartela/" + nome);
	}

	/** O desenho de uma meta e, se ela está cumprida, o pé de galinha carimbado em cima, com a tinta que ele já ganhou (null = sem carimbo). */
	static void desenho(GuiGraphics g, MetaDaCartela meta, @Nullable Tinta tinta, int x, int y, int lado) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(meta.id()), x, y, lado, lado);
		if (tinta == null)
			return;
		g.fill(x, y, x + lado, y + lado, 0x90F8ECCB); // o desenho desbota e a tinta do carimbo aparece
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(tinta == Tinta.VERMELHA ? "carimbo" : "carimbo_" + tinta.id()), x, y, lado, lado);
	}

	private static void casa(GuiGraphics g, Cartela c, int casa, int x, int y, int lado) {
		desenho(g, c.meta(casa), c.feita(casa) ? Tinta.de(c.fechadas()) : null, x, y, lado);
	}

	@Override
	protected void paginas(GuiGraphics g, LivroAntigo.Paginas lv, int mx, int my, float tick) {
		final Cartela c = minecraft.player == null ? null : Cartela.de(minecraft.player);
		if (c == null || !c.vale())
			return; // o servidor manda uma assim que o jogador entra
		final int linha = c.maisPerto();
		folha(g, lv, c, linha, mx, my);
		recado(g, lv, c, linha, mx, my);
	}

	// ---------------------------------------------------------------- a folha

	private void folha(GuiGraphics g, LivroAntigo.Paginas lv, Cartela c, int linha, int mx, int my) {
		final int grade = CASA * Cartela.LADO + VAO * (Cartela.LADO - 1), w = grade + MARGEM * 2, h = TITULO + grade + MARGEM;
		final int x = lv.pe() + (lv.meio() - lv.pe() - w) / 2 - 1, y = lv.py() + (lv.ph() - h) / 2;
		g.fill(x + 2, y + 3, x + w + 2, y + h + 2, 0x38000000);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("papel"), x, y, w, h);
		for (int px : new int[] { x + 5, x + w - 13 })
			g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("tachinha"), px, y + 5, 8, 8);
		final Component titulo = c.fechou() ? Textos.t("cartela.tres_em_linha") : title;
		g.drawString(font, titulo, x + (w - font.width(titulo)) / 2, y + 6, LivroAntigo.TINTA_VERMELHA, false);

		for (int casa = 0; casa < Cartela.CASAS; casa++) {
			final int cx = x + MARGEM + casa % Cartela.LADO * (CASA + VAO), cy = y + TITULO + casa / Cartela.LADO * (CASA + VAO);
			final boolean sobre = mx >= cx && mx < cx + CASA && my >= cy && my < cy + CASA, daLinha = (linha >> casa & 1) == 1;
			g.fill(cx, cy, cx + CASA, cy + CASA, daLinha ? OURO : LivroAntigo.SEPIA_CLARA);
			final int borda = daLinha ? 2 : 1;
			g.fill(cx + borda, cy + borda, cx + CASA - borda, cy + CASA - borda, sobre ? CASA_SOBRE : CASA_PAPEL);
			casa(g, c, casa, cx + (CASA - DESENHO * 2) / 2, cy + (CASA - DESENHO * 2) / 2, DESENHO * 2);
			if (sobre)
				dica(g, c.meta(casa), c.feita(casa), mx, my);
		}
	}

	private void dica(GuiGraphics g, MetaDaCartela meta, boolean feita, int mx, int my) {
		final List<FormattedCharSequence> linhas = new java.util.ArrayList<>(font.split(meta.frase(), 190));
		if (feita)
			linhas.addAll(font.split(Textos.t("cartela.feita").withStyle(ChatFormatting.GREEN), 190));
		Terreiro.dica(g, font, linhas, mx, my);
	}

	// ---------------------------------------------------------------- a página da direita

	private void recado(GuiGraphics g, LivroAntigo.Paginas lv, Cartela c, int linha, int mx, int my) {
		final int x = lv.meio() + 12, w = lv.pd() - 10 - x;
		int y = texto(g, Textos.t("cartela.premio"), x, lv.py() + 10, w, LivroAntigo.TINTA) + 3;
		final var bando = EquipeTreinador.de(minecraft.player).equipe();
		if (bando.stream().anyMatch(b -> b.individuo().nivel() < Regras.NIVEL_MAXIMO)) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(GaletocraftMod.MOD_ID, "bando/grao"), x, y, 6, 7);
			g.drawString(font, Textos.t("cartela.premio.xp", XpBando.daCartela(bando.stream().mapToInt(b -> b.individuo().nivel()).max().orElse(1))), x + 10, y,
					LivroAntigo.TINTA_VERDE, false);
		}
		// o "?" guarda o que conta e o que não conta
		final int qx = x + w - 11, qy = y - 2;
		final boolean sobre = mx >= qx - 2 && mx < qx + 13 && my >= qy - 2 && my < qy + 13;
		g.fill(qx, qy, qx + 11, qy + 11, sobre ? LivroAntigo.FITA_VERMELHA : LivroAntigo.SEPIA);
		g.drawString(font, "?", qx + 3, qy + 2, 0xFFFFF0D8, false);
		if (sobre)
			Terreiro.dica(g, font, font.split(Textos.t("cartela.conta"), 210), mx, my);
		LivroAntigo.ornamento(g, x, y + 15, w);
		y += 24;

		if (linha == 0) {
			y = texto(g, Textos.t("cartela.falta.nada"), x, y, w, LivroAntigo.TINTA) + 6;
			final int[] exemplos = { Cartela.LINHAS.get(1), Cartela.LINHAS.get(4), Cartela.LINHAS.get(6) };
			for (int i = 0; i < exemplos.length; i++)
				exemplo(g, exemplos[i], x + (w - 26 * 3 - 16 * 2) / 2 + i * 42, y);
		} else
			falta(g, c, linha, x, y, w);

		final int py = lv.py() + lv.ph() - 25;
		LivroAntigo.ornamento(g, x, py - 6, w);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite("pilha"), x, py + 2, 16, 14);
		// as fechadas e, embaixo, o que elas ainda vão dar: a próxima tinta do carimbo
		final Tinta proxima = Tinta.de(c.fechadas()).proxima();
		final int ly = proxima == null ? py + 5 : py + 1;
		g.drawString(font, Textos.t("cartela.fechadas"), x + 21, ly, LivroAntigo.TINTA_SUAVE, false);
		final String n = String.valueOf(c.fechadas());
		g.drawString(font, n, x + w - font.width(n), ly, LivroAntigo.TINTA_VERMELHA, false);
		if (proxima != null)
			g.drawString(font, Textos.t("cartela.tinta.falta", proxima.cartelas, Textos.t("cartela.tinta." + proxima.id())), x + 21, ly + 10, LivroAntigo.TINTA_SUAVE, false);
	}

	/** A linha em que falta menos: os três desenhos e a frase do que ainda não foi feito. */
	private void falta(GuiGraphics g, Cartela c, int linha, int x, int deY, int w) {
		final int[] casas = IntStream.range(0, Cartela.CASAS).filter(i -> (linha >> i & 1) == 1).toArray();
		final int faltam = (int) IntStream.of(casas).filter(i -> !c.feita(i)).count();
		g.drawString(font, faltam == 0 ? Textos.t("cartela.tres_em_linha") : Textos.t("cartela.falta." + faltam), x, deY, LivroAntigo.TINTA_VERMELHA, false);
		int y = deY + 12;
		final int lado = DESENHO + 4, de = x + (w - lado * casas.length - 6 * (casas.length - 1)) / 2;
		for (int i = 0; i < casas.length; i++) {
			final int cx = de + i * (lado + 6);
			g.fill(cx, y, cx + lado, y + lado, OURO);
			g.fill(cx + 1, y + 1, cx + lado - 1, y + lado - 1, CASA_PAPEL);
			casa(g, c, casas[i], cx + 2, y + 2, DESENHO);
		}
		y += lado + 5;
		for (int i : casas)
			if (!c.feita(i))
				y = texto(g, c.meta(i).frase(), x, y, w, LivroAntigo.TINTA) + 2;
	}

	/** Uma cartela pequenina com esta linha marcada. */
	private static void exemplo(GuiGraphics g, int linha, int x, int y) {
		for (int casa = 0; casa < Cartela.CASAS; casa++) {
			final int cx = x + casa % Cartela.LADO * 9, cy = y + casa / Cartela.LADO * 9;
			final boolean cheia = (linha >> casa & 1) == 1;
			g.fill(cx, cy, cx + 8, cy + 8, cheia ? LivroAntigo.TINTA_VERMELHA : LivroAntigo.SEPIA_CLARA);
			g.fill(cx + 1, cy + 1, cx + 7, cy + 7, cheia ? LivroAntigo.FITA_VERMELHA : CASA_PAPEL);
			if (cheia)
				g.fill(cx + 3, cy + 3, cx + 5, cy + 5, CASA_PAPEL);
		}
	}

	/** Escreve em quantas linhas precisar e devolve onde elas acabam. */
	private int texto(GuiGraphics g, Component texto, int x, int y, int w, int tinta) {
		for (FormattedCharSequence l : font.split(texto, w)) {
			g.drawString(font, l, x, y, tinta, false);
			y += 9;
		}
		return y;
	}
}
