package br.galetocraft.client.tela;

import java.util.List;
import java.util.Locale;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Ficha completa de um galeto capturado: modelo 3D, sexo, nível e XP, elementos, raridade, os 6 atributos
 * (com SG = Sangue e TP = Têmpera), passiva, golpes originais, peso e alas da Galeria. Esc volta para a Equipe.
 */
public class TelaGaleto extends TelaBase {
	private static final int LARGURA = 372, ALTURA = 222, ESQ = 118;
	/** Sangue no vermelho da crista; Têmpera no bronze do aço temperado. */
	private static final int COR_SANGUE = 0xFFE5534B, COR_TEMPERA = 0xFFD9A05B;
	/** Referência das barras de atributo (o maior atributo-base de Mítico/Lendário ×1,5 fica perto disto). */
	private static final double ATRIBUTO_REF = 300.0;

	private final Screen pai;
	private final EquipeTreinador.Guardado galeto;
	private int x0, y0;

	public TelaGaleto(Screen pai, EquipeTreinador.Guardado galeto) {
		super(Component.literal("Galeto"));
		this.pai = pai;
		this.galeto = galeto;
	}

	@Override
	protected void init() {
		x0 = (width - LARGURA) / 2;
		y0 = (height - ALTURA) / 2;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	private static int cor(Elemento e) {
		return e == null ? CINZA : 0xFF000000 | e.cor;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final DadosGaletocraft d = DadosGaletocraft.get();
		final Especie esp = d.especie(galeto.especie());
		final Individuo ind = galeto.individuo();
		painel(g, x0, y0, LARGURA, ALTURA);
		if (esp == null) {
			g.drawString(font, "Espécie desconhecida: " + galeto.especie(), x0 + 10, y0 + 10, BRANCO, false);
			return;
		}

		// ---- coluna esquerda: modelo, sexo e nível, passiva ----
		final int ex = x0 + 10, ey = y0 + 10;
		g.fill(ex, ey, ex + ESQ - 10, ey + 124, COR_CARTAO);
		g.renderOutline(ex, ey, ESQ - 10, 124, COR_BORDA_FRACA);
		modelo(g, esp.id(), ex + 2, ey + 4, ex + ESQ - 12, ey + 122, mx, my);
		final boolean macho = ind.sexo() == Individuo.Sexo.MACHO;
		g.drawCenteredString(font, (macho ? "♂ Macho" : "♀ Fêmea"), ex + (ESQ - 10) / 2, ey + 130, macho ? 0xFF6EC8FF : 0xFFFF8AD8);

		g.drawString(font, "Passiva", ex, ey + 146, CINZA, false);
		int py = ey + 158;
		for (FormattedCharSequence linha : font.split(Component.literal("◆ " + (esp.passiva() == null ? "-" : esp.passiva())), ESQ - 10)) {
			g.drawString(font, linha, ex, py, 0xFFFFE26A, false);
			py += 10;
		}
		// descrição da passiva ao passar o mouse
		if (mx >= ex && mx < ex + ESQ - 10 && my >= ey + 144 && my < py && esp.passivaDescricao() != null) {
			final List<FormattedCharSequence> dica = new java.util.ArrayList<>(font.split(Component.literal("◆ " + esp.passiva()), 200));
			dica.addAll(font.split(Component.literal(esp.passivaDescricao()), 200));
			g.setTooltipForNextFrame(font, dica, mx, my);
		}
		final String peso = String.format(Locale.ROOT, "%.1f kg", esp.pesoKg()).replace('.', ',');
		g.drawString(font, "Peso " + peso, ex, y0 + ALTURA - 30, CINZA, false);
		final String alas = esp.alaPrincipal() == null ? "-"
				: esp.alaPrincipal() + (esp.alaSecundaria() == null ? "" : " / " + esp.alaSecundaria());
		g.drawString(font, alas, ex, y0 + ALTURA - 18, CINZA_ESCURO, false);

		// ---- coluna direita ----
		final int dx = x0 + ESQ + 8, dl = LARGURA - ESQ - 18;
		int y = y0 + 10;
		g.drawString(font, esp.codigo() + " " + esp.nome(), dx, y, OURO, false);
		final String raridade = Nomes.raridade(esp.raridade());
		g.drawString(font, raridade, dx + dl - font.width(raridade), y, CINZA, false);
		y += 13;
		int tx = dx;
		for (int i = 0; i < esp.elementos().size(); i++) {
			final Elemento e = esp.elementos().get(i);
			if (i > 0) {
				g.drawString(font, "/", tx + 2, y, CINZA_ESCURO, false);
				tx += 10;
			}
			g.drawString(font, e.nome, tx, y, cor(e), false);
			tx += font.width(e.nome);
		}

		// nível e XP
		y += 15;
		final int nivel = ind.nivel();
		g.drawString(font, "Nível " + nivel, dx, y, BRANCO, false);
		final String xpTxt;
		double fracao = 1.0;
		if (nivel >= Regras.NIVEL_MAXIMO) {
			xpTxt = "XP máxima";
		} else {
			final long ini = d.xpTotal(nivel), fim = d.xpTotal(nivel + 1);
			fracao = (ind.xp() - ini) / (double) Math.max(1, fim - ini);
			xpTxt = "XP " + (ind.xp() - ini) + " / " + (fim - ini);
		}
		g.drawString(font, xpTxt, dx + dl - font.width(xpTxt), y, CINZA, false);
		barra(g, dx, y + 11, dl, 3, fracao, 0xFF7BCB45);

		// atributos
		y += 22;
		g.drawString(font, "Atributos", dx, y, CINZA, false);
		// colunas SG (Sangue) e TP (Têmpera), alinhadas à direita
		final int colSg = dx + dl - 24, colTp = dx + dl;
		g.drawString(font, Individuo.SIGLA_SANGUE, colSg - font.width(Individuo.SIGLA_SANGUE), y, COR_SANGUE, false);
		g.drawString(font, Individuo.SIGLA_TEMPERA, colTp - font.width(Individuo.SIGLA_TEMPERA), y, COR_TEMPERA, false);
		final int topoAtributos = y;
		y += 12;
		for (Atributo a : Atributo.values()) {
			final int valor = ind.atributo(esp, a);
			g.drawString(font, a.sigla, dx, y, BRANCO, false);
			final String v = String.valueOf(valor);
			g.drawString(font, v, dx + 46 - font.width(v), y, BRANCO, false);
			barra(g, dx + 52, y + 2, dl - 52 - 50, 4, valor / ATRIBUTO_REF, a == Atributo.HP ? 0xFF7BCB45 : 0xFFE0A030);
			final String sg = String.valueOf(ind.sangue(a)), tp = String.valueOf(ind.tempera(a));
			g.drawString(font, sg, colSg - font.width(sg), y, CINZA_ESCURO, false);
			g.drawString(font, tp, colTp - font.width(tp), y, CINZA_ESCURO, false);
			y += 11;
		}
		// explicação ao passar o mouse sobre as colunas
		if (my >= topoAtributos && my < y) {
			if (mx >= colSg - 20 && mx < colSg + 2)
				dicaSigla(g, mx, my, "Sangue (" + Individuo.SIGLA_SANGUE + ")", COR_SANGUE,
						"Genética da linhagem. Vem dos pais, vai de 1 a 40 e passa para os filhotes.");
			else if (mx >= colTp - 20 && mx < colTp + 2)
				dicaSigla(g, mx, my, "Têmpera (" + Individuo.SIGLA_TEMPERA + ")", COR_TEMPERA,
						"Ganha com treino e Rinhas, como aço temperado no fogo.");
		}

		// golpes originais da espécie
		y += 5;
		g.drawString(font, "Golpes", dx, y, CINZA, false);
		y += 12;
		final List<Golpe> golpes = d.golpes(esp.numero()).stream().filter(Golpe::original).toList();
		// golpes em quadros: faixa na cor do elemento, nome e energia; a descrição aparece ao passar o mouse
		final int qw = (dl - 4) / 2, qh = 18;
		for (int i = 0; i < golpes.size(); i++) {
			final Golpe gp = golpes.get(i);
			final int qx = dx + (i % 2) * (qw + 4), qy = y + (i / 2) * (qh + 3);
			final boolean sobre = mx >= qx && mx < qx + qw && my >= qy && my < qy + qh;
			final int c = gp.elemento() == null || gp.elemento() == Elemento.NEUTRO ? 0xFFD8C4A8 : cor(gp.elemento());
			g.fill(qx, qy, qx + qw, qy + qh, sobre ? COR_CARTAO_SOBRE : COR_CARTAO);
			g.renderOutline(qx, qy, qw, qh, sobre ? c : COR_BORDA_FRACA);
			g.fill(qx + 1, qy + 1, qx + 3, qy + qh - 1, c);
			g.drawString(font, gp.nome(), qx + 6, qy + 2, c == 0xFFD8C4A8 ? BRANCO : c, false);
			final String sub = (gp.causaDano() ? categoria(gp.categoria()) + " · " + gp.poder() : categoria(gp.categoria()))
					+ (gp.energia() == null ? "" : " · " + gp.energia() + " " + Nomes.SIGLA_FOLEGO);
			g.pose().pushMatrix();
			g.pose().translate(qx + 6, qy + 11);
			g.pose().scale(0.6f, 0.6f);
			g.drawString(font, sub, 0, 0, CINZA, false);
			g.pose().popMatrix();
			if (sobre) {
				final List<FormattedCharSequence> dica = new java.util.ArrayList<>(font.split(Component.literal(gp.nome()), 200));
				if (gp.descricao() != null)
					dica.addAll(font.split(Component.literal(gp.descricao()), 200));
				g.setTooltipForNextFrame(font, dica, mx, my);
			}
		}
	}

	/** Dica curta de uma sigla: nome colorido + uma frase. */
	private void dicaSigla(GuiGraphics g, int mx, int my, String titulo, int cor, String texto) {
		final List<FormattedCharSequence> dica = new java.util.ArrayList<>(font.split(Component.literal(titulo).withColor(cor & 0xFFFFFF), 200));
		dica.addAll(font.split(Component.literal(texto), 200));
		g.setTooltipForNextFrame(font, dica, mx, my);
	}

	private static String categoria(String c) {
		if (c == null)
			return "Suporte";
		return Character.toUpperCase(c.charAt(0)) + c.substring(1);
	}
}
