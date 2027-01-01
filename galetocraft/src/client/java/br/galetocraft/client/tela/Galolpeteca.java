package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Galolpeteca (pedido do dono, 21/11): a aba do Galetário com todos os golpes do jogo. Na página da esquerda, a lista
 * numerada com filtro por elemento; na da direita, a ficha do golpe escolhido e quem o aprende. Segue a descoberta:
 * golpe que o jogador ainda não viu numa Rinha nem aprendeu com um galeto aparece como "????". A lista segue a ordem
 * alfabética da língua da tela, e o número é o lugar do golpe nela.
 */
final class Galolpeteca {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			SEPIA = LivroAntigo.SEPIA, SEPIA_CLARA = LivroAntigo.SEPIA_CLARA, PERGAMINHO = LivroAntigo.PERGAMINHO;
	/** Filtros: todos, os elementos que algum galeto tem e o Neutro (junto com os golpes sem elemento). */
	private static final Elemento[] FILTROS = Stream.of(Stream.of((Elemento) null), DadosGaletocraft.get().elementosDosGaletos().stream(), Stream.of(Elemento.NEUTRO))
			.flatMap(s -> s).toArray(Elemento[]::new);
	private static final int LINHA = 11;

	/** Estado lembrado enquanto o jogo está aberto. */
	private static int filtro, pagina;
	private static String selecionado;

	private final Font font;
	private final Areas toque;
	private final Lingua lingua = Lingua.daTela();
	private static final Map<String, List<Aprendizado.Ensino>> QUEM = new HashMap<>();

	Galolpeteca(Font font, Areas toque) {
		this.font = font;
		this.toque = toque;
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
		for (Aprendizado.Item i : Aprendizado.get().todos(Lingua.daTela()))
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
		final List<Aprendizado.Item> todos = Aprendizado.get().todos(Lingua.daTela());
		for (int k = 0; k < todos.size(); k++)
			if (todos.get(k).id().equals(id))
				pagina = -1 - k; // resolvido no desenho, quando se sabe quantas linhas cabem
	}

	/** Anda estas páginas da lista. */
	static void virar(int paginas) {
		pagina = Math.max(0, pagina + paginas);
	}

	// ---------------------------------------------------------------- desenho

	void desenhar(GuiGraphics g, Descobertas d, int pe, int meio, int pd, int py, int ph, int mx, int my) {
		final List<FormattedCharSequence> dica = new ArrayList<>();
		lista(g, d, pe + 8, py + 7, meio - pe - 16, ph - 22, mx, my, dica);
		ficha(g, d, meio + 8, py + 7, pd - meio - 16, ph - 22, mx, my, dica);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private void lista(GuiGraphics g, Descobertas d, int x, int y, int w, int h, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Aprendizado.Item> todos = Aprendizado.get().todos(lingua);
		g.drawString(font, Textos.s("galolpeteca.titulo"), x, y, VERMELHA, false);
		final String cont = Textos.s("galolpeteca.vistos", vistos(d), todos.size());
		g.drawString(font, cont, x + w - font.width(cont), y, TINTA_SUAVE, false);

		// filtros por elemento
		final int fy = y + 12, fl = 15, passo = Math.min(fl + 2, (w - fl) / (FILTROS.length - 1));
		for (int k = 0; k < FILTROS.length; k++) {
			final int fx = x + k * passo, kk = k;
			final boolean ativo = k == filtro, s = toque.por("filtro" + k, fx, fy, fl, fl, mx, my, () -> {
				filtro = kk;
				pagina = 0;
			});
			g.fill(fx, fy, fx + fl, fy + fl, ativo ? 0x40A0783C : s ? 0x28A0783C : 0x10A0783C);
			g.renderOutline(fx, fy, fl, fl, ativo ? TINTA : s ? TINTA_SUAVE : LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
			final Elemento e = FILTROS[k];
			final String sp = LivroAntigo.spriteElemento(e);
			if (sp != null)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), fx + 2, fy + 2, 11, 11);
			else {
				final String t = e == null ? "✦" : e.nome(lingua).substring(0, 1);
				g.drawString(font, t, fx + (fl - font.width(t)) / 2 + 1, fy + 4, e == null ? VERMELHA : TINTA_SUAVE, false);
			}
			if (s)
				dica.addAll(font.split(e == null ? Textos.t("plantel.todos") : Component.literal(e.nome(lingua)), 200));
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
			final boolean sel = i.id().equals(selecionado), s = toque.por("golpe." + i.id(), x - 2, ly - 1, w + 4, LINHA, mx, my, () -> selecionado = i.id());
			toque.folha();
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
				final String nome = i.nome(lingua), cabe1 = LivroAntigo.caber(font, nome, x + w - nx - 12);
				g.drawString(font, cabe1, nx + 12, ly + 1, LivroAntigo.tinta(i.elemento()), false);
				if (s && !cabe1.equals(nome))
					dica.addAll(font.split(Component.literal(nome), 200));
			} else
				g.drawString(font, "????", nx + 12, ly + 1, SEPIA_CLARA, false);
			ly += LINHA;
		}

		// páginas: ‹ 2/13 ›
		final String pg = (pagina + 1) + " / " + paginas;
		final int py = y + h - 9, cx = x + w / 2;
		g.drawString(font, pg, cx - font.width(pg) / 2, py, TINTA_SUAVE, false);
		seta(g, "antes", "‹", cx - font.width(pg) / 2 - 16, py, pagina > 0, mx, my, -1);
		seta(g, "depois", "›", cx + font.width(pg) / 2 + 8, py, pagina < paginas - 1, mx, my, 1);
	}

	private void seta(GuiGraphics g, String nome, String s, int x, int y, boolean ativa, int mx, int my, int para) {
		final boolean sobre = ativa && toque.por(nome, x - 3, y - 2, 12, 12, mx, my, () -> virar(para));
		if (ativa)
			toque.folha();
		g.drawString(font, s, x, y, !ativa ? SEPIA_CLARA : sobre ? VERMELHA : TINTA, false);
	}

	private void ficha(GuiGraphics g, Descobertas d, int x, int y, int w, int h, int mx, int my, List<FormattedCharSequence> dica) {
		final List<Aprendizado.Item> todos = Aprendizado.get().todos(lingua);
		Aprendizado.Item i = null;
		int numero = 0;
		for (int k = 0; k < todos.size(); k++)
			if (todos.get(k).id().equals(selecionado)) {
				i = todos.get(k);
				numero = k + 1;
			}
		if (i == null) {
			int ly = y + h / 2 - 20;
			for (FormattedCharSequence l : font.split(Textos.t("galolpeteca.escolha"), w - 20)) {
				g.drawString(font, l, x + (w - font.width(l)) / 2, ly, SEPIA, false);
				ly += 10;
			}
			return;
		}
		final boolean conhece = conhecido(d, i.id());
		g.drawString(font, Textos.s("tela.numero", String.format("%03d", numero)), x, y, VERMELHA, false);
		final List<Aprendizado.Ensino> quem = quem(i.id());
		if (!conhece) {
			grande(g, "????", x, y + 14, w, SEPIA_CLARA);
			int ly = y + 40;
			for (FormattedCharSequence l : font.split(Textos.t("galolpeteca.nao_visto"), w)) {
				g.drawString(font, l, x, ly, SEPIA, false);
				ly += 10;
			}
			ly += 6;
			LivroAntigo.ornamento(g, x, ly, w);
			ly += 8;
			g.drawString(font, quem.size() == 1 ? Textos.s("galolpeteca.uma_especie") : Textos.s("galolpeteca.especies", quem.size()), x, ly,
					TINTA_SUAVE, false);
			return;
		}

		// categoria à direita do número
		final String cat = Nomes.categoria(lingua, i.categoria());
		g.drawString(font, cat, x + w - font.width(cat), y, TINTA_SUAVE, false);
		// nome grande na tinta do elemento
		final int corNome = LivroAntigo.tinta(i.elemento());
		final int alt = grande(g, i.nome(lingua), x, y + 12, w, corNome);
		int ly = y + 12 + alt + 3;
		// elemento
		final String sp = LivroAntigo.spriteElemento(i.elemento());
		int ex = x;
		if (sp != null) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, ly - 2, 12, 12);
			ex += 14;
		}
		g.drawString(font, i.elemento() == null ? Textos.s("tela.sem_elemento") : i.elemento().nome(lingua), ex, ly, corNome, false);
		if (i.exclusivo()) {
			final String exc = Textos.s("galolpeteca.exclusivo");
			g.drawString(font, exc, x + w - font.width(exc), ly, VERMELHA, false);
		}
		ly += 13;

		// três quadros iguais: poder, fôlego e estado (o do estado cresce se o nome dele for comprido)
		final boolean temEstado = i.chanceEstado() != null && i.chanceEstado() > 0 && i.estado() != null;
		final String estado = temEstado ? Nomes.estado(lingua, i.estado()) : Textos.s("galolpeteca.estado");
		final int terco = (w - 6) / 3, qe = Math.max(terco, font.width(estado) + 4), qw = Math.min(terco, (w - 6 - qe) / 2), qh = 22;
		quadro(g, x, ly, qw, qh, Textos.s("galolpeteca.poder"), i.poder() == null || i.poder() == 0 ? "—" : String.valueOf(i.poder()), TINTA);
		quadro(g, x + qw + 3, ly, qw, qh, Textos.s("galolpeteca.folego"), i.energia() == null || i.energia() == 0 ? "0" : String.valueOf(i.energia()),
				0xFFA0521A);
		quadro(g, x + 2 * (qw + 3), ly, qe, qh, estado, temEstado ? Math.round(i.chanceEstado() * 100) + "%" : "—", VERMELHA);
		ly += qh + 5;

		// descrição a tinta
		final int fimDesc = y + h - 34;
		for (FormattedCharSequence l : font.split(Component.literal(i.descricao(lingua)), w)) {
			if (ly + 8 > fimDesc)
				break;
			g.drawString(font, l, x, ly, TINTA, false);
			ly += 10;
		}

		// quem aprende: ícones das espécies que o jogador já sabe que aprendem
		int qy = y + h - 30;
		LivroAntigo.ornamento(g, x, qy, w);
		qy += 5;
		final String rotulo = Textos.s("galolpeteca.quem_aprende");
		g.drawString(font, rotulo, x, qy, VERMELHA, false);
		int ix = x + font.width(rotulo) + 6;
		final String golpeAberto = i.id();
		final List<Aprendizado.Ensino> sabidos = quem.stream().filter(e -> sabeQue(d, idEspecie(e.especie()), golpeAberto)).toList();
		final String falta = quem.size() == sabidos.size() ? "" : "+" + (quem.size() - sabidos.size()) + " ?";
		final int fim = x + w - (falta.isEmpty() ? 0 : font.width(falta) + 4);
		final int cabem = ix + 20 * sabidos.size() - 2 <= fim ? sabidos.size() : Math.max(0, (fim - ix - font.width("+99") - 4) / 20);
		for (Aprendizado.Ensino e : sabidos.subList(0, cabem)) {
			final Especie es = DadosGaletocraft.get().especie(e.especie());
			final int iy = qy - 4;
			final Minecraft mc = Minecraft.getInstance();
			final boolean sobre = toque.por("quem." + es.id(), ix, iy, 18, 18, mx, my, () -> mc.setScreen(new TelaEspecie(mc.screen, es)));
			toque.folha();
			g.fill(ix, iy, ix + 18, iy + 18, sobre ? 0x40A0783C : 0x20A0783C);
			g.renderOutline(ix, iy, 18, 18, sobre ? TINTA : LivroAntigo.misturar(PERGAMINHO, SEPIA, 0.5));
			TelaBase.figura(g, es.id(), ix + 1, iy + 1, 16, 0xFFFFFFFF);
			if (sobre) {
				dica.addAll(font.split(Component.literal(es.nome()), 200));
				dica.addAll(font.split((e.item().porMestre() ? Textos.t("galolpeteca.com_mestre", Mestres.nome(Aprendizado.get().quemEnsina(e.item()).slug())) : Textos.t("galolpeteca.no_nivel", e.item().nivel()))
						.withColor(0xDCC3A0), 200));
				dica.addAll(font.split(Textos.t("galetario.ver_especie").withColor(0xDCC3A0), 200));
			}
			ix += 20;
		}
		// conhecidas que não couberam na linha ("+3", com os nomes na dica) e as que o jogador ainda não viu usar ("+2 ?")
		if (cabem < sabidos.size()) {
			final String mais = "+" + (sabidos.size() - cabem);
			g.drawString(font, mais, ix + 2, qy, SEPIA, false);
			if (toque.ler("mais", ix, qy - 2, font.width(mais) + 4, 12, mx, my))
				dica.addAll(font.split(Component.literal(sabidos.subList(cabem, sabidos.size()).stream()
						.map(e -> DadosGaletocraft.get().especie(e.especie()).nome()).collect(Collectors.joining(", "))), 200));
			ix += font.width(mais) + 4;
		}
		if (!falta.isEmpty()) {
			g.drawString(font, falta, ix + 2, qy, SEPIA, false);
			if (toque.ler("falta", ix, qy - 2, font.width(falta) + 4, 12, mx, my))
				dica.addAll(font.split(Textos.t("galolpeteca.falta_ver"), 200));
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
}
