package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Página da ESPÉCIE no Galetário (pedido do dono, 21/11): fala da espécie, não do galeto que o jogador tem.
 * Página da esquerda: prancha com o modelo 3D de frente, elementos, raridade, proporção de sexos, a ficha da
 * espécie (atributos-base no nível 50), passiva, peso e ala. Página da direita: os golpes, em duas fitas —
 * "Por nível" (com o nível em que cada um é aprendido) e "Com Mestre" (treino com Mestre Elemental), da grade
 * oficial v1261 do banco. Só aparece o que o jogador já descobriu ({@link Descobertas}): encontrar mostra a
 * aparência e os golpes vistos; capturar mostra a ficha toda e os golpes até o nível do galeto; subir de nível e
 * os Mestres revelam o resto. O que falta aparece como "????".
 */
public class TelaEspecie extends TelaBase {
	private static final int TINTA = LivroAntigo.TINTA, TINTA_SUAVE = LivroAntigo.TINTA_SUAVE, VERMELHA = LivroAntigo.TINTA_VERMELHA,
			PERGAMINHO = LivroAntigo.PERGAMINHO, FITA_MESTRE = LivroAntigo.FITA_DOURADA; // sem azul (paleta Terreiro)

	private final Screen pai;
	private final Especie esp;
	/** Fita aberta na página da direita: 0 = Por nível, 1 = Com Mestre (lembrada enquanto o jogo está aberto). */
	private static int listaLembrada = 0;
	private int lista = listaLembrada;
	/** Primeira linha visível da lista de golpes (a lista de Mestre pode passar de uma página). */
	private int rolagem;

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		rolagem = Math.max(0, rolagem - (int) Math.signum(sy) * 3);
		return true;
	}

	private record Area(int x, int y, int w, int h, Runnable acao) {}

	private final List<Area> areas = new ArrayList<>();
	/** Arrastar o modelo 3D gira o galeto. */
	private final GiroModelo giro = new GiroModelo();
	/** O que o jogador sabe da espécie (lido a cada quadro: muda ao vivo se descobrir algo). */
	private Descobertas desc = Descobertas.VAZIA;
	private boolean capturada;
	private static final String OCULTO = "????";

	public TelaEspecie(Screen pai, Especie especie) {
		super(Component.literal(especie.nome()));
		this.pai = pai;
		this.esp = especie;
	}

	/** Para o teste automático: 0 = Por nível, 1 = Com Mestre. */
	public void abrirLista(int i) {
		lista = i;
		listaLembrada = i;
		rolagem = 0;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		areas.clear();
		desc = minecraft != null && minecraft.player != null ? Descobertas.de(minecraft.player) : Descobertas.VAZIA;
		capturada = desc.conhecimento(esp.id()) == Descobertas.Conhecimento.CAPTURADA;
		final LivroAntigo.Paginas lv = LivroAntigo.desenhar(g, font, width, height, "Galetário");
		final List<FormattedCharSequence> dica = new ArrayList<>();

		paginaEsquerda(g, lv.pe() + 8, lv.py() + 7, lv.meio() - lv.pe() - 16, lv.ph() - 22, mx, my, dica);
		paginaDireita(g, lv.meio() + 8, lv.py() + 7, lv.pd() - lv.meio() - 16, lv.ph() - 22, mx, my, dica);
		LivroAntigo.numeroPagina(g, font, (lv.pe() + lv.meio()) / 2, lv.py() + lv.ph() - 11, "Nº " + String.format("%03d", esp.numero()));
		LivroAntigo.numeroPagina(g, font, (lv.meio() + lv.pd()) / 2, lv.py() + lv.ph() - 11, "Golpes");

		// fitas no topo: voltar e as duas listas de golpes
		final String[] nomes = { "‹ Voltar", "Por nível", "Com Mestre" };
		final int[] cores = { LivroAntigo.FITA_VERMELHA, LivroAntigo.FITA_VERDE, FITA_MESTRE };
		int fx = lv.pd() - 6;
		for (int i = nomes.length - 1; i >= 0; i--) {
			final int fw = font.width(nomes[i]) + 12;
			fx -= fw;
			final boolean ativa = i > 0 && i - 1 == lista;
			final boolean s = mx >= fx && mx < fx + fw && my >= lv.y() + 2 && my < lv.y() + 22;
			LivroAntigo.fita(g, font, fx, lv.y() + 2, fw, ativa ? 17 : s ? 15 : 13, cores[i], nomes[i], ativa || s);
			final int k = i;
			areas.add(new Area(fx, lv.y() + 2, fw, 20, () -> {
				if (k == 0)
					onClose();
				else
					abrirLista(k - 1);
			}));
			fx -= 4;
		}
		if (!dica.isEmpty())
			g.setTooltipForNextFrame(font, dica, mx, my, Terreiro.DICA);
	}

	// ---------------------------------------------------------------- esquerda: a espécie

	private void paginaEsquerda(GuiGraphics g, int x, int y, int w, int h, int mx, int my, List<FormattedCharSequence> dica) {
		g.drawString(font, "Nº " + String.format("%03d", esp.numero()), x, y, VERMELHA, false);
		final String raridade = capturada ? Nomes.raridade(esp.raridade()) : "???";
		g.drawString(font, raridade, x + w - font.width(raridade), y, TINTA_SUAVE, false);

		final int escNome = font.width(esp.nome()) * 2 <= w ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y + 12);
		g.pose().scale(escNome, escNome);
		g.drawString(font, esp.nome(), 0, 0, TINTA, false);
		g.pose().popMatrix();

		int ex = x;
		final int ey = y + 12 + 9 * escNome + 4;
		for (Elemento e : esp.elementos()) {
			final String sp = LivroAntigo.spriteElemento(e);
			if (sp != null) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(sp), ex, ey - 2, 12, 12);
				ex += 14;
			}
			g.drawString(font, e.nome, ex, ey, LivroAntigo.tinta(e), false);
			ex += font.width(e.nome) + 8;
		}

		// de baixo para cima: peso e ala, passiva, ficha (Nv 50)
		final int yRodape = y + h - 10;
		final String peso = capturada ? String.format(Locale.ROOT, "%.1f kg", esp.pesoKg()).replace('.', ',') : "?? kg";
		final String alas = !capturada ? "???"
				: esp.alaPrincipal() == null ? "" : esp.alaPrincipal() + (esp.alaSecundaria() == null ? "" : " / " + esp.alaSecundaria());
		g.drawString(font, peso, x, yRodape, TINTA_SUAVE, false);
		g.drawString(font, LivroAntigo.caber(font, alas, w - font.width(peso) - 8), x + w - Math.min(font.width(alas), w - font.width(peso) - 8),
				yRodape, TINTA_SUAVE, false);
		if (mx >= x && mx < x + w && my >= yRodape - 1 && my < yRodape + 9)
			dica.addAll(font.split(Component.literal(capturada ? "Peso natural e ala da Galeria: " + alas + ". A ala decide com quem a espécie pode cruzar."
					: "Capture um para descobrir o peso e a ala."), 200));

		final String passiva = "◆ " + (!capturada ? "???" : esp.passiva() == null ? "-" : esp.passiva());
		final int yPassiva = yRodape - 12;
		g.drawString(font, LivroAntigo.caber(font, passiva, w), x, yPassiva, VERMELHA, false);
		if (!capturada && mx >= x && mx < x + w && my >= yPassiva - 1 && my < yPassiva + 9)
			dica.addAll(font.split(Component.literal("Capture um para descobrir a passiva."), 200));
		if (capturada && mx >= x && mx < x + w && my >= yPassiva - 1 && my < yPassiva + 9 && esp.passivaDescricao() != null) {
			dica.addAll(font.split(Component.literal("◆ " + esp.passiva()), 200));
			dica.addAll(font.split(Component.literal(Nomes.texto(esp.passivaDescricao())), 200));
		}

		// jeito de brigar (hábito do indomado): quem já viu a espécie pode ler, para se preparar antes de capturar
		int yHabito = yPassiva;
		if (esp.habito() != null) {
			yHabito -= 11;
			final boolean sabe = desc.conhecimento(esp.id()) != Descobertas.Conhecimento.DESCONHECIDA;
			g.drawString(font, LivroAntigo.caber(font, "Briga: " + (sabe ? esp.habito().texto() : "???"), w), x, yHabito, TINTA, false);
			if (mx >= x && mx < x + w && my >= yHabito - 1 && my < yHabito + 9) {
				dica.addAll(font.split(Component.literal("Jeito de brigar (indomado)"), 200));
				dica.addAll(font.split(Component.literal(sabe ? esp.habito().texto() : "Encontre um para descobrir."), 200));
			}
		}

		// ficha da espécie: atributos-base no nível 50, em 3 colunas × 2 linhas
		final int yAtr = yHabito - 27;
		final Atributo[] ordem = Atributo.values();
		final int cw = w / 3;
		for (int i = 0; i < ordem.length; i++) {
			final int ax = x + (i % 3) * cw, ay = yAtr + (i / 3) * 10;
			final String v = capturada ? String.valueOf(esp.base(ordem[i])) : "??";
			g.drawString(font, ordem[i].sigla, ax, ay, TINTA_SUAVE, false);
			g.drawString(font, v, ax + cw - 6 - font.width(v), ay, TINTA, false);
		}
		final int yTitAtr = yAtr - 11;
		g.drawString(font, "Ficha da espécie", x, yTitAtr, VERMELHA, false);
		final String nv = "nível 50";
		g.drawString(font, nv, x + w - font.width(nv), yTitAtr, TINTA_SUAVE, false);
		if (mx >= x && mx < x + w && my >= yTitAtr - 1 && my < yAtr + 20)
			dica.addAll(font.split(Component.literal(capturada ? "Atributos-base da espécie no nível 50. Cada galeto ainda varia com o Sangue e a Têmpera."
					: "Capture um para descobrir a ficha da espécie."), 200));

		// prancha com o modelo 3D de frente e a proporção de sexos no canto
		final int topo = ey + 13, base = yTitAtr - 5;
		LivroAntigo.prancha(g, x, topo, w, base - topo, TINTA_SUAVE);
		final int x1 = x + 3, y1 = topo + 3, x2 = x + w - 3, y2 = base - 3;
		giro.desenhar(g, font, esp.id(), x1, y1, x2, y2, 0.94f, mx, my, dica, TINTA_SUAVE);
		final double pm = esp.probabilidadeMacho();
		if (!capturada)
			g.drawString(font, "♂ ? ♀ ?", x + 6, topo + 5, LivroAntigo.SEPIA, false);
		else if (pm >= 0.999)
			g.drawString(font, "só ♂", x + 6, topo + 5, LivroAntigo.TINTA_AZUL, false);
		else if (pm <= 0.001)
			g.drawString(font, "só ♀", x + 6, topo + 5, LivroAntigo.TINTA_ROSA, false);
		else {
			final String m = "♂ " + Math.round(pm * 100) + "%", f = "♀ " + Math.round((1 - pm) * 100) + "%";
			g.drawString(font, m, x + 6, topo + 5, LivroAntigo.TINTA_AZUL, false);
			g.drawString(font, f, x + 6, topo + 15, LivroAntigo.TINTA_ROSA, false);
		}
	}

	// ---------------------------------------------------------------- direita: os golpes

	private void paginaDireita(GuiGraphics g, int x, int y, int w, int h, int mx, int my, List<FormattedCharSequence> dica) {
		final Aprendizado ap = Aprendizado.get();
		final boolean mestre = lista == 1;
		final List<Aprendizado.Item> itens = mestre ? ap.porMestre(esp.numero()) : ap.porNivel(esp.numero());
		g.drawString(font, mestre ? "Treino com Mestre" : "Golpes por nível", x, y, VERMELHA, false);
		final long sabidos = itens.stream().filter(i -> desc.conheceGolpe(esp.id(), i.id())).count();
		final String n = sabidos + "/" + itens.size();
		g.drawString(font, n, x + w - font.width(n), y, TINTA_SUAVE, false);
		if (mestre && mx >= x && mx < x + w && my >= y - 1 && my < y + 9)
			dica.addAll(font.split(Component.literal("Encontre os Mestres Elementais para descobrir o que a espécie aprende em treino. "
					+ "Qualquer um dos 7 Mestres ensina; cada um é especialista no seu elemento."), 200));
		else if (!mestre && mx >= x && mx < x + w && my >= y - 1 && my < y + 9)
			dica.addAll(font.split(Component.literal("Suba de nível um galeto desta espécie para descobrir os golpes que ela aprende."), 200));
		int ly = y + 12;
		if (itens.isEmpty()) {
			for (FormattedCharSequence l : font.split(Component.literal("Ainda sem grade de aprendizado no banco."), w)) {
				g.drawString(font, l, x, ly, TINTA_SUAVE, false);
				ly += 10;
			}
			return;
		}
		final int linha = Math.max(10, Math.min(11, (h - 12) / Math.max(1, itens.size())));
		final int colNivel = mestre ? 0 : font.width("50") + 6;
		// rolagem quando a lista não cabe na página (a roda do mouse desce e sobe)
		final int cabe = Math.max(1, (y + h - ly - 9) / linha + 1); // linhas cujo texto cabe inteiro
		rolagem = Math.max(0, Math.min(rolagem, itens.size() - cabe));
		if (rolagem > 0)
			g.drawString(font, "▲", x + w - font.width(n) - 12, y, LivroAntigo.SEPIA, false);
		if (rolagem + cabe < itens.size())
			g.drawString(font, "▼", x + w - 6, y + h - 8, LivroAntigo.SEPIA, false);
		for (Aprendizado.Item it : itens.subList(rolagem, itens.size())) {
			if (ly + 9 > y + h)
				break;
			final boolean sobre = mx >= x && mx < x + w && my >= ly - 1 && my < ly + linha - 1;
			final boolean sabe = desc.conheceGolpe(esp.id(), it.id()), sabeNivel = desc.conheceNivel(esp.id(), it.id());
			if (!sabe) {
				// ainda não descoberto
				if (sobre)
					g.fill(x - 2, ly - 1, x + w + 2, ly + 9, 0x20A0783C);
				g.fill(x, ly, x + 2, ly + 8, LivroAntigo.SEPIA_CLARA);
				if (!mestre)
					g.drawString(font, "??", x + 4 + colNivel - 4 - font.width("??"), ly, LivroAntigo.SEPIA_CLARA, false);
				g.drawString(font, OCULTO, x + 6 + colNivel, ly, LivroAntigo.SEPIA, false);
				if (sobre)
					dica.addAll(font.split(Component.literal(mestre ? "Ainda não descoberto. Os Mestres Elementais revelam o que esta espécie aprende em treino."
							: "Ainda não descoberto. Suba um galeto desta espécie de nível, ou veja um indomado usar o golpe."), 200));
				ly += linha;
				continue;
			}
			final int c = LivroAntigo.tinta(it.elemento());
			if (sobre)
				g.fill(x - 2, ly - 1, x + w + 2, ly + 9, 0x30A0783C);
			g.fill(x, ly, x + 2, ly + 8, c);
			if (!mestre) {
				final String nv = sabeNivel ? String.valueOf(it.nivel()) : "?";
				g.drawString(font, nv, x + 4 + colNivel - 4 - font.width(nv), ly, TINTA_SUAVE, false);
			}
			final int nx = x + 6 + colNivel;
			final String nome = (it.exclusivo() ? "★ " : "") + it.nome();
			g.drawString(font, LivroAntigo.caber(font, nome, x + w - nx), nx, ly, it.exclusivo() ? VERMELHA : c, false);
			if (sobre) {
				dica.addAll(font.split(Component.literal(it.nome()).withColor(it.elemento() == null || it.elemento() == Elemento.NEUTRO
						? 0xFFF4E0 : it.elemento().cor), 200));
				final String cat = it.categoria() == null ? "Suporte" : Character.toUpperCase(it.categoria().charAt(0)) + it.categoria().substring(1);
				final String sub = (it.elemento() == null ? "" : it.elemento().nome + " · ")
						+ cat.replace("Magico", "Mágico").replace("Fisico", "Físico")
						+ (it.poder() != null && it.poder() > 0 ? " · poder " + it.poder() : "")
						+ (it.energia() == null ? "" : " · " + it.energia() + " " + Nomes.SIGLA_FOLEGO);
				dica.addAll(font.split(Component.literal(sub).withColor(0xDCC3A0), 200));
				if (it.descricao() != null)
					dica.addAll(font.split(Component.literal(Nomes.texto(it.descricao())), 200));
				if (it.exclusivo())
					dica.addAll(font.split(Component.literal("★ Golpe assinatura: só esta espécie aprende. Mestres não ensinam.")
							.withColor(0xFFC23D), 200));
				else if (mestre) {
					final Aprendizado.Mestre esp2 = ap.especialista(it.elemento());
					if (esp2 != null)
						dica.addAll(font.split(Component.literal("Especialista: " + esp2.nome() + " (qualquer Mestre ensina)").withColor(0x9FD0FF), 200));
				} else if (sabeNivel)
					dica.addAll(font.split(Component.literal("Aprende sozinho ao chegar no nível " + it.nivel() + ".").withColor(0xB8F0A0), 200));
				else
					dica.addAll(font.split(Component.literal("Visto em combate. O nível em que ele aprende ainda é um mistério.").withColor(0xB8F0A0), 200));
			}
			ly += linha;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (giro.clicar(evento.x(), evento.y()))
			return true;
		for (int i = areas.size() - 1; i >= 0; i--) {
			final Area a = areas.get(i);
			if (evento.x() >= a.x() && evento.x() < a.x() + a.w() && evento.y() >= a.y() && evento.y() < a.y() + a.h()) {
				a.acao().run();
				return true;
			}
		}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent evento, double dx, double dy) {
		return giro.arrastar(dx, dy) || super.mouseDragged(evento, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		return giro.soltar() || super.mouseReleased(evento);
	}

	/** Para o teste automático: gira o modelo (graus). */
	public void girar(float graus, float inclinacao) {
		giro.definir(graus, inclinacao);
	}
}
