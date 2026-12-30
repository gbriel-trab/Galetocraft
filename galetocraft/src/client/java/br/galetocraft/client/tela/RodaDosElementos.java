package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** Quem ganha de quem, desenhado a tinta numa página do Galetário: a seta vai de quem bate para quem leva o dobro. */
final class RodaDosElementos {
	private final Font font;
	private final Areas toque;
	private final Lingua lingua = Lingua.daTela();

	RodaDosElementos(Font font, Areas toque) {
		this.font = font;
		this.toque = toque;
	}

	/** Elementos que este ataca com ×2 (forte) ou que atacam este com ×2 (medo). */
	private static List<Elemento> vence(Elemento e) {
		final List<Elemento> l = new ArrayList<>();
		for (Elemento o : Elemento.OITO)
			if (DadosGaletocraft.get().multiplicador(e, o) >= 2)
				l.add(o);
		return l;
	}

	private static List<Elemento> teme(Elemento e) {
		final List<Elemento> l = new ArrayList<>();
		for (Elemento o : Elemento.OITO)
			if (DadosGaletocraft.get().multiplicador(o, e) >= 2)
				l.add(o);
		return l;
	}

	private String lista(List<Elemento> l) {
		final StringBuilder sb = new StringBuilder();
		for (int i = 0; i < l.size(); i++)
			sb.append(i == 0 ? "" : i == l.size() - 1 ? Textos.s("galetario.e") : ", ").append(l.get(i).nome(lingua));
		return sb.toString();
	}

	private static final Elemento[] RODA = Elemento.RODA.toArray(Elemento[]::new);

	/** Um traço reto (rotacionado) de espessura {@code esp}. */
	private static void traco(GuiGraphics g, float x1, float y1, float x2, float y2, int cor, int esp) {
		final float dx = x2 - x1, dy = y2 - y1;
		final int len = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy)) + 1;
		g.pose().pushMatrix();
		g.pose().translate(x1, y1);
		g.pose().rotate((float) Math.atan2(dy, dx));
		g.pose().translate(0, -esp / 2f);
		g.fill(0, 0, len, esp, cor);
		g.pose().popMatrix();
	}

	private static float dist(float x1, float y1, float x2, float y2) {
		return (float) Math.sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2));
	}

	/** Seta reta de um círculo a outro (de raio {@code r}). */
	private static void seta(GuiGraphics g, float[] de, float[] para, int r, int cor, int esp) {
		final float len = dist(de[0], de[1], para[0], para[1]), ux = (para[0] - de[0]) / len, uy = (para[1] - de[1]) / len;
		final float px = para[0] - ux * (r + 4), py = para[1] - uy * (r + 4);
		traco(g, de[0] + ux * (r + 1), de[1] + uy * (r + 1), px - ux * 3, py - uy * 3, cor, esp);
		g.pose().pushMatrix();
		g.pose().translate(px, py);
		g.pose().rotate((float) Math.atan2(uy, ux));
		g.pose().translate(-4.5f, -3.5f);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("seta"), 0, 0, 7, 7, cor);
		g.pose().popMatrix();
	}

	/** Os oito em volta do galo, com as setas de quem vence quem; embaixo, quanto isso vale. */
	void desenhar(GuiGraphics g, int x, int y, int w, int alto, int mx, int my) {
		final int h = alto - 34;
		// os círculos encolhem com a página, para sobrar seta entre um e outro
		final int n = RODA.length, r = Math.min(18, Math.round(Math.min(w, h) * 0.108f));
		final float R = Math.min(w, h) / 2f - r, cx = x + w / 2f, cy = y + h / 2f;
		final float[][] pos = new float[n][2];
		for (int i = 0; i < n; i++) {
			final double ang = Math.toRadians(-90 + 360.0 / n * i);
			pos[i][0] = cx + (float) (R * Math.cos(ang));
			pos[i][1] = cy + (float) (R * Math.sin(ang));
		}
		int sob = -1;
		for (int i = 0; i < n; i++)
			if (toque.ler("elemento" + i, Math.round(pos[i][0]) - r, Math.round(pos[i][1]) - r, 2 * r, 2 * r + 1, mx, my))
				sob = i;

		// setas a tinta, as da volta mais fortes que as do meio; com o mouse num elemento, só as dele
		for (int i = 0; i < n; i++)
			for (Elemento alvo : vence(RODA[i])) {
				final int j = List.of(RODA).indexOf(alvo), passo = Math.floorMod(j - i, n);
				final boolean dele = sob == i || sob == j;
				final int base = LivroAntigo.tinta(RODA[i]);
				final int cor = sob < 0 ? LivroAntigo.misturar(LivroAntigo.PERGAMINHO, base, passo == 1 || passo == n - 1 ? 0.85 : 0.5) : dele ? base : LivroAntigo.misturar(LivroAntigo.PERGAMINHO, base, 0.15);
				seta(g, pos[i], pos[j], r, cor, dele && sob >= 0 ? 2 : 1);
			}

		// centro: o galo num medalhão de pergaminho
		final int mcx = Math.round(cx) - 18, mcy = Math.round(cy) - 18;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("disco"), mcx, mcy, 36, 36, 0xFFE6D0A0);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("anel"), mcx, mcy, 36, 36, LivroAntigo.TINTA_SUAVE);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("rinha/galo"), mcx + 8, mcy + 8, 20, 20);

		// círculos dos elementos
		for (int i = 0; i < n; i++) {
			final Elemento e = RODA[i];
			final int px = Math.round(pos[i][0]) - r, py = Math.round(pos[i][1]) - r, icone = 4 * r / 3;
			final int cor = 0xFF000000 | e.cor;
			final boolean apagado = sob >= 0 && sob != i && !vence(RODA[sob]).contains(e) && !teme(RODA[sob]).contains(e);
			final int disco = LivroAntigo.misturar(LivroAntigo.TINTA, cor, 0.5);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("disco"), px, py, 2 * r, 2 * r, apagado ? LivroAntigo.misturar(LivroAntigo.PERGAMINHO, disco, 0.35) : disco);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("anel"), px, py, 2 * r, 2 * r,
					sob == i ? 0xFFD49A1E : apagado ? LivroAntigo.misturar(LivroAntigo.PERGAMINHO, LivroAntigo.tinta(e), 0.35) : LivroAntigo.tinta(e));
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(e)), px + r / 3, py + r / 6, icone, icone, apagado ? 0x80FFFFFF : 0xFFFFFFFF);
			// nome em faixa escura logo abaixo do ícone, em letra inteira
			final int nw = font.width(e.nome(lingua)) + 6, nx = px + r - nw / 2, ny = py + 2 * r - 10;
			g.fill(nx, ny, nx + nw, ny + 11, apagado ? 0xC0806040 : 0xF0241408);
			g.drawString(font, e.nome(lingua), nx + 3, ny + 2, apagado ? 0xFFE8D8B8 : 0xFFFFF4E0, false);
		}
		final List<FormattedCharSequence> conta = vantagens(g, x, y + alto - 24, w, mx, my);
		if (conta != null)
			Terreiro.dica(g, font, conta, mx, my);
		if (sob >= 0) {
			final Elemento e = RODA[sob];
			final List<FormattedCharSequence> dica = new ArrayList<>();
			dica.addAll(font.split(Component.literal(e.nome(lingua)).withColor(e.cor), 210));
			dica.addAll(font.split(Textos.t("galetario.vence", e.nome(lingua), lista(vence(e))).withColor(0x7BCB45), 210));
			dica.addAll(font.split(Textos.t("galetario.teme", e.nome(lingua), lista(teme(e))).withColor(0xFF8A80), 210));
			Terreiro.dica(g, font, dica, mx, my);
		}
	}

	/** O dobro com a seta, a metade contra ela e o normal; e, com o selo, o conselho de trocar. Devolve a dica do que está apontado. */
	private @Nullable List<FormattedCharSequence> vantagens(GuiGraphics g, int x, int y, int w, int mx, int my) {
		LivroAntigo.ornamento(g, x, y - 6, w);
		final String[] contas = { "→ 2×", "← " + Textos.s("galetario.metade"), "1×" }, dicas = { "na_seta", "contra_seta", "sem_seta" };
		final int[] cores = { LivroAntigo.TINTA_VERDE, LivroAntigo.TINTA_VERMELHA, LivroAntigo.TINTA_SUAVE };
		int soma = 22;
		for (String s : contas)
			soma += Math.round(font.width(s) * 1.5f);
		final int vao = Math.max(6, (w - 4 - soma) / 3);
		int cx = x + 2;
		List<FormattedCharSequence> dica = null;
		for (int i = 0; i < 3; i++) {
			final int larg = Math.round(font.width(contas[i]) * 1.5f);
			if (toque.ler("legenda" + i, cx - 3, y, larg + 6, 22, mx, my))
				dica = font.split(Textos.t("galetario." + dicas[i] + ".dica"), 210);
			g.pose().pushMatrix();
			g.pose().translate(cx, y + 5);
			g.pose().scale(1.5f, 1.5f);
			g.drawString(font, contas[i], 0, 0, cores[i], false);
			g.pose().popMatrix();
			cx += larg + vao;
		}
		final boolean s = toque.ler("troque", x + w - 24, y, 22, 22, mx, my);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite("selo"), x + w - 24, y, 22, 22);
		g.drawString(font, "⇄", x + w - 17, y + 7, s ? 0xFFFFE08A : Terreiro.DOURADO, false);
		if (s) {
			dica = new ArrayList<>(font.split(Textos.t("galetario.troque").withStyle(ChatFormatting.GOLD), 210));
			dica.addAll(font.split(Textos.t("galetario.troque.dica"), 210));
		}
		return dica;
	}
}
