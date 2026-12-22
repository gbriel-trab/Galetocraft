package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Galolpeteca (pedido do dono, 21/11): a aba do Galetário com todos os golpes do jogo. Na página da esquerda, a lista
 * numerada com filtro por elemento; na da direita, a ficha do golpe escolhido e quem o aprende. Segue a descoberta:
 * golpe que o jogador ainda não viu numa Rinha nem aprendeu com um galeto aparece como "????".
 */
final class Galolpeteca {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			SEPIA = LivroAntigo.SEPIA, SEPIA_CLARA = LivroAntigo.SEPIA_CLARA, PERGAMINHO = LivroAntigo.PERGAMINHO;
	/** Filtros: todos, os 6 elementos e o Neutro (junto com os golpes sem elemento). */
	private static final Elemento[] FILTROS = { null, Elemento.FOGO, Elemento.AGUA, Elemento.PLANTA, Elemento.TERRA, Elemento.AR,
			Elemento.ELETRICO, Elemento.NEUTRO };
	private static final int LINHA = 11;

	/** Estado lembrado enquanto o jogo está aberto. */
	private static int filtro, pagina;
	private static String selecionado;

	record Area(int x, int y, int w, int h, Runnable acao) {}

	final List<Area> areas = new ArrayList<>();
	private final Font font;
	private static final Map<String, List<Aprendizado.Ensino>> QUEM = new HashMap<>();

	Galolpeteca(Font font) {
		this.font = font;
	}

	private static List<Aprendizado.Ensino> quem(String id) {
		return QUEM.computeIfAbsent(id, k -> Aprendizado.get().quemAprende(k));
	}

	private static String idEspecie(int numero) {
		final Especie e = DadosGaletocraft.get().especie(numero);
		return e == null ? "" : e.id();
	}

	/** A espécie (id) sabe este golpe, para o jogador? (visto numa Rinha, aprendido por nível ou com Mestre) */
	private static boolean sabeQue(Descobertas d, String especie, String golpe) {
		return d.conheceGolpe(especie, golpe) || d.conheceNivel(especie, golpe);
	}

	/** O jogador já viu ou aprendeu o golpe com alguma espécie? */
	static boolean conhecido(Descobertas d, String golpe) {
		for (Aprendizado.Ensino e : quem(golpe))
			if (sabeQue(d, idEspecie(e.especie()), golpe))
				return true;
		return false;
	}

	static int vistos(Descobertas d) {
		int n = 0;
		for (Aprendizado.Item i : Aprendizado.get().todos())
			if (conhecido(d, i.id()))
				n++;
		return n;
	}

	private static boolean passa(Aprendizado.Item i) {
		final Elemento f = FILTROS[filtro];
		if (f == null)
			return true;
		if (f == Elemento.NEUTRO)
			return i.elemento() == null || i.elemento() == Elemento.NEUTRO;
		return i.elemento() == f;
	}

	/** Para o teste automático: escolhe um golpe e mostra a página dele. */
	static void selecionar(String id) {
		selecionado = id;
		filtro = 0;
		final List<Aprendizado.Item> todos = Aprendizado.get().todos();
		for (int k = 0; k < todos.size(); k++)
			if (todos.get(k).id().equals(id))
				pagina = -1 - k; // resolvido no desenho, quando se sabe quantas linhas cabem
	}

	void rolar(double sy) {
		pagina = Math.max(0, pagina - (int) Math.signum(sy));
	}

	// ---------------------------------------------------------------- desenho

	void desenhar(GuiGraphics g, Descobertas d, int pe, int meio, int pd, int py, int ph, int mx, int my) {
		areas.clear();
		final List<FormattedCharSequence> dica = new ArrayList<>();
		lista(g, d, pe + 8, py + 7, meio - pe - 16, ph - 22, mx, my);
		ficha(g, d, meio + 8, py + 7, pd - meio - 16, ph - 22, mx, my, dica);
		if (!dica.isEmpty())
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	private void lista(GuiGraphics g, Descobertas d, int x, int y, int w, int h, int mx, int my) {
		final List<Aprendizado.Item> todos = Aprendizado.get().todos();
		g.drawString(font, "Galolpeteca", x, y, VERMELHA, false);
		final String cont = vistos(d) + "/" + todos.size() + " vistos";
		g.drawString(font, cont, x + w - font.width(cont), y, TINTA_SUAVE, false);

		// filtros por elemento
		final int fy = y + 12, fl = 15;
		for (int k = 0; k < FILTROS.length; k++) {
			final int fx = x + k * (fl + 2);
			final boolean ativo = k == filtro, s = mx >= fx && mx < fx + fl && my >= fy && my < fy + fl;
			g.fill(fx, fy, fx + fl, fy + fl, ativo ? 0x40A0783C : s ? 0x28A0783C : 0x10A0783C);
			g.renderOutline(fx, fy, fl, fl, ativo ? TINTA : s ? TINTA_SUAVE : LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
			final Elemento e = FILTROS[k];
			final String sp = LivroAntigo.spriteElemento(e);
			if (sp != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), fx + 2, fy + 2, 11, 11);
			else {
				final String t = e == null ? "✦" : "N";
				g.drawString(font, t, fx + (fl - font.width(t)) / 2 + 1, fy + 4, e == null ? VERMELHA : TINTA_SUAVE, false);
			}
			final int kk = k;
			areas.add(new Area(fx, fy, fl, fl, () -> {
				filtro = kk;
				pagina = 0;
			}));
		}

		// a lista numerada
		final List<Integer> idx = new ArrayList<>();
		for (int k = 0; k < todos.size(); k++)
			if (passa(todos.get(k)))
				idx.add(k);
		final int topo = fy + fl + 5, rodape = 12;
		final int cabe = Math.max(1, (y + h - rodape - topo) / LINHA);
		final int paginas = Math.max(1, (idx.size() + cabe - 1) / cabe);
		if (pagina < 0) // selecionar(): vai para a página do golpe
			pagina = Math.max(0, idx.indexOf(-1 - pagina)) / cabe;
		pagina = Math.min(pagina, paginas - 1);
		int ly = topo;
		for (int k = pagina * cabe; k < Math.min(idx.size(), (pagina + 1) * cabe); k++) {
			final int n = idx.get(k);
			final Aprendizado.Item i = todos.get(n);
			final boolean conhece = conhecido(d, i.id());
			final boolean sel = i.id().equals(selecionado), s = mx >= x - 2 && mx < x + w + 2 && my >= ly - 1 && my < ly + LINHA - 1;
			if (sel || s)
				g.fill(x - 2, ly - 1, x + w + 2, ly + LINHA - 1, sel ? 0x40A0783C : 0x24A0783C);
			if (sel)
				g.fill(x - 2, ly - 1, x - 1, ly + LINHA - 1, VERMELHA);
			g.drawString(font, String.format("%03d", n + 1), x + 1, ly + 1, conhece ? SEPIA : SEPIA_CLARA, false);
			final int nx = x + 22;
			if (conhece) {
				final String sp = LivroAntigo.spriteElemento(i.elemento());
				if (sp != null)
					g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), nx, ly, 9, 9);
				g.drawString(font, LivroAntigo.caber(font, i.nome(), x + w - nx - 12), nx + 12, ly + 1, LivroAntigo.tinta(i.elemento()), false);
			} else
				g.drawString(font, "????", nx + 12, ly + 1, SEPIA_CLARA, false);
			areas.add(new Area(x - 2, ly - 1, w + 4, LINHA, () -> selecionado = i.id()));
			ly += LINHA;
		}

		// páginas: ‹ 2/13 ›
		final String pg = (pagina + 1) + " / " + paginas;
		final int py = y + h - 9, cx = x + w / 2;
		g.drawString(font, pg, cx - font.width(pg) / 2, py, TINTA_SUAVE, false);
		seta(g, "‹", cx - font.width(pg) / 2 - 16, py, pagina > 0, mx, my, () -> pagina--);
		seta(g, "›", cx + font.width(pg) / 2 + 8, py, pagina < paginas - 1, mx, my, () -> pagina++);
	}

	private void seta(GuiGraphics g, String s, int x, int y, boolean ativa, int mx, int my, Runnable acao) {
		final boolean sobre = ativa && mx >= x - 3 && mx < x + 9 && my >= y - 2 && my < y + 10;
		g.drawString(font, s, x, y, !ativa ? SEPIA_CLARA : sobre ? VERMELHA : TINTA, false);
		if (ativa)
			areas.add(new Area(x - 3, y - 2, 12, 12, acao));
	}

	private void ficha(GuiGraphics g, Descobertas d, int x, int y, int w, int h, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Aprendizado.Item> todos = Aprendizado.get().todos();
		Aprendizado.Item i = null;
		int numero = 0;
		for (int k = 0; k < todos.size(); k++)
			if (todos.get(k).id().equals(selecionado)) {
				i = todos.get(k);
				numero = k + 1;
			}
		if (i == null) {
			int ly = y + h / 2 - 20;
			for (FormattedCharSequence l : font.split(Component.literal("Escolha um golpe na lista para ler sobre ele."), w - 20)) {
				g.drawString(font, l, x + (w - font.width(l)) / 2, ly, SEPIA, false);
				ly += 10;
			}
			return;
		}
		final boolean conhece = conhecido(d, i.id());
		g.drawString(font, "Nº " + String.format("%03d", numero), x, y, VERMELHA, false);
		final List<Aprendizado.Ensino> quem = quem(i.id());
		if (!conhece) {
			grande(g, "????", x, y + 14, w, SEPIA_CLARA);
			int ly = y + 40;
			for (FormattedCharSequence l : font.split(Component.literal("Ainda não visto. Veja este golpe numa Rinha ou aprenda com um galeto que o conheça."), w)) {
				g.drawString(font, l, x, ly, SEPIA, false);
				ly += 10;
			}
			ly += 6;
			LivroAntigo.ornamento(g, x, ly, w);
			ly += 8;
			g.drawString(font, quem.size() == 1 ? "Uma espécie aprende." : quem.size() + " espécies aprendem.", x, ly, TINTA_SUAVE, false);
			return;
		}

		// categoria à direita do número
		final String cat = categoria(i.categoria());
		g.drawString(font, cat, x + w - font.width(cat), y, TINTA_SUAVE, false);
		// nome grande na tinta do elemento
		final int corNome = LivroAntigo.tinta(i.elemento());
		final int alt = grande(g, i.nome(), x, y + 12, w, corNome);
		int ly = y + 12 + alt + 3;
		// elemento
		final String sp = LivroAntigo.spriteElemento(i.elemento());
		int ex = x;
		if (sp != null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, ly - 2, 12, 12);
			ex += 14;
		}
		g.drawString(font, i.elemento() == null ? "Sem elemento" : i.elemento().nome, ex, ly, corNome, false);
		if (i.exclusivo()) {
			final String exc = "★ Exclusivo";
			g.drawString(font, exc, x + w - font.width(exc), ly, VERMELHA, false);
		}
		ly += 13;

		// três quadros: poder, fôlego e estado
		final int qw = (w - 6) / 3, qh = 22;
		quadro(g, x, ly, qw, qh, "Poder", i.poder() == null || i.poder() == 0 ? "—" : String.valueOf(i.poder()), TINTA);
		quadro(g, x + qw + 3, ly, qw, qh, Nomes.FOLEGO, i.energia() == null || i.energia() == 0 ? "0" : String.valueOf(i.energia()),
				0xFFA0521A);
		final boolean temEstado = i.chanceEstado() != null && i.chanceEstado() > 0 && i.estado() != null;
		quadro(g, x + 2 * (qw + 3), ly, qw, qh, temEstado ? Nomes.estado(i.estado()) : "Estado",
				temEstado ? Math.round(i.chanceEstado() * 100) + "%" : "—", VERMELHA);
		ly += qh + 5;

		// descrição a tinta
		final int fimDesc = y + h - 34;
		for (FormattedCharSequence l : font.split(Component.literal(Nomes.texto(i.descricao() == null ? "" : i.descricao())), w)) {
			if (ly + 8 > fimDesc)
				break;
			g.drawString(font, l, x, ly, TINTA, false);
			ly += 10;
		}

		// quem aprende: ícones das espécies que o jogador já sabe que aprendem
		int qy = y + h - 30;
		LivroAntigo.ornamento(g, x, qy, w);
		qy += 5;
		g.drawString(font, "Quem aprende", x, qy, VERMELHA, false);
		int ix = x + font.width("Quem aprende") + 6, escondidos = 0;
		for (Aprendizado.Ensino e : quem) {
			final String esp = idEspecie(e.especie());
			if (!sabeQue(d, esp, i.id())) {
				escondidos++;
				continue;
			}
			if (ix + 18 > x + w - 20) {
				escondidos++;
				continue;
			}
			final int iy = qy - 4;
			g.fill(ix, iy, ix + 18, iy + 18, 0x20A0783C);
			g.renderOutline(ix, iy, 18, 18, LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
			if (!TelaBase.icone(g, esp, ix + 1, iy + 1, 16))
				g.drawString(font, "?", ix + 6, iy + 5, TINTA_SUAVE, false);
			if (mx >= ix && mx < ix + 18 && my >= iy && my < iy + 18) {
				final Especie es = DadosGaletocraft.get().especie(e.especie());
				dica.addAll(font.split(Component.literal(es == null ? esp : es.nome()), 200));
				dica.addAll(font.split(Component.literal(e.item().porMestre() ? "Com um Mestre Elemental" : "No nível " + e.item().nivel())
						.withColor(0xDCC3A0), 200));
			}
			ix += 20;
		}
		if (escondidos > 0) {
			final String r = "+" + escondidos + " ?";
			g.drawString(font, r, ix + 2, qy, SEPIA, false);
			if (mx >= ix && mx < ix + font.width(r) + 4 && my >= qy - 2 && my < qy + 10)
				dica.addAll(font.split(Component.literal("Espécies que você ainda não viu usar este golpe."), 200));
		}
	}

	/** Nome em letra dobrada se couber (escala inteira); devolve a altura usada. */
	private int grande(GuiGraphics g, String s, int x, int y, int w, int cor) {
		final int esc = font.width(s) * 2 <= w ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(esc, esc);
		g.drawString(font, s, 0, 0, cor, false);
		g.pose().popMatrix();
		return 9 * esc;
	}

	/** Quadro a tinta com o rótulo em cima e o valor grande. */
	private void quadro(GuiGraphics g, int x, int y, int w, int h, String rotulo, String valor, int cor) {
		g.fill(x, y, x + w, y + h, 0x1CA0783C);
		g.renderOutline(x, y, w, h, LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
		final String r = LivroAntigo.caber(font, rotulo, w - 4);
		g.drawString(font, r, x + (w - font.width(r)) / 2, y + 2, SEPIA, false);
		g.drawString(font, valor, x + (w - font.width(valor)) / 2, y + 12, cor, false);
	}

	private static String categoria(String c) {
		if (c == null)
			return "Suporte";
		return switch (c) {
			case "fisico" -> "Físico";
			case "magico" -> "Mágico";
			case "cura" -> "Cura";
			case "contra-ataque" -> "Contra-ataque";
			default -> Character.toUpperCase(c.charAt(0)) + c.substring(1);
		};
	}
}
