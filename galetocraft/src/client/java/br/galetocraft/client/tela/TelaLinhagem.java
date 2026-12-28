package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** De quem ele é filho: os avós em cima, os pais no meio e ele embaixo, com a quem puxou de um lado e quem lhe ensinou o primeiro golpe do outro. */
public class TelaLinhagem extends TelaBase {
	private static final int LARGURA = 404, ALTURA = 226, AVO = 30, PAIS = 34, FIO = 0xFFB98A3A;

	private final Screen pai;
	private final Guardado galeto;

	public TelaLinhagem(Screen pai, Guardado galeto) {
		super(Textos.t("linhagem.titulo"));
		this.pai = pai;
		this.galeto = galeto;
	}

	@Override
	public void onClose() {
		if (minecraft != null)
			minecraft.setScreen(pai);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		final int x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 5, dentro = x + 10, w = LARGURA - 20, topo = y + 12, h = ALTURA - 24;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, dentro, topo, w, h, 0xFF23456A);
		g.fillGradient(dentro, topo, dentro + w, topo + h, 0x40140A04, 0xB0140A04);
		g.renderOutline(dentro - 1, topo - 1, w + 2, h + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_DOURADO);

		final Linhagem l = galeto.linhagem();
		final int casa = w / 4, cx = x + LARGURA / 2, ya = topo + 12, yp = ya + AVO + 25, yf = yp + PAIS + 26;
		// os fios vão por trás dos retratos
		for (int i = 0; i < 2; i++) {
			final int meio = dentro + casa + i * 2 * casa;
			g.fill(meio - casa / 2, ya + AVO + 14, meio + casa / 2 + 1, ya + AVO + 15, FIO);
			for (int k : new int[] { -1, 1 })
				g.fill(meio + k * casa / 2, ya + AVO + 11, meio + k * casa / 2 + 1, ya + AVO + 14, FIO);
			g.fill(meio, ya + AVO + 14, meio + 1, yp, FIO);
			g.fill(meio, yp + PAIS + 11, meio + 1, yp + PAIS + 15, FIO);
		}
		g.fill(dentro + casa, yp + PAIS + 14, dentro + 3 * casa + 1, yp + PAIS + 15, FIO);
		g.fill(cx, yp + PAIS + 14, cx + 1, yf + 8, FIO);
		for (int i = 0; i < 4; i++)
			parente(g, "avo" + i, l.parente(2 + i), i % 2 == 0, dentro + casa / 2 + i * casa, ya, AVO, casa - 6, mx, my, dica);
		for (int i = 0; i < 2; i++)
			parente(g, i == 0 ? "mae" : "pai", l.parente(i), i == 0, dentro + casa + i * 2 * casa, yp, PAIS, 2 * casa - 8, mx, my, dica);

		modeloGirado(g, galeto.especie(), cx - 60, yf - 2, cx + 60, topo + h - 13, (System.currentTimeMillis() % 14400) / 40f, 6, 0.9f);
		g.drawCenteredString(font, LivroAntigo.caber(font, galeto.individuo().sexo().simbolo + " " + Apelidos.nome(galeto).getString(), 170), cx, topo + h - 11, Terreiro.TEXTO);
		puxou(g, l, dentro + 6, yf + 14, mx, my, dica);
		golpe(g, l, dentro + w - 6, yf + 14, mx, my, dica);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** Um retrato da árvore. Quem não está anotado veio do mato. */
	private void parente(GuiGraphics g, String nome, String quem, boolean femea, int cx, int y, int lado, int cabe, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = cx - lado / 2;
		final boolean sobre = toque.ler(nome, x, y, lado, lado + 11, mx, my), doMato = quem.isEmpty();
		g.fill(x, y, x + lado, y + lado, 0xFF2A180E);
		if (doMato)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), x + 3, y + 3, lado - 6, lado - 6, 0x60FFF4E0);
		else
			figura(g, Assinatura.especie(quem), x + 1, y + 1, lado - 2, -1);
		g.renderOutline(x, y, lado, lado, sobre ? BRANCO : doMato ? COR_BORDA_FRACA : COR_BORDA);
		final var esp = doMato ? null : DadosGaletocraft.get().especie(Assinatura.especie(quem));
		final String txt = doMato ? Textos.s("linhagem.do_mato") : (femea ? Sexo.FEMEA : Sexo.MACHO).simbolo + " " + (esp == null ? Assinatura.especie(quem) : esp.nome());
		g.drawCenteredString(font, LivroAntigo.caber(font, txt, cabe), cx, y + lado + 2, doMato ? Terreiro.APAGADO : Terreiro.TEXTO);
		if (sobre) {
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Textos.t("linhagem." + nome)));
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, doMato ? Textos.t("linhagem.do_mato.dica") : Component.literal(Assinatura.nome(Lingua.daTela(), quem))));
		}
	}

	private void puxou(GuiGraphics g, Linhagem l, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		if (l.atributo() == null)
			return;
		g.drawString(font, Textos.t(l.daMae() ? "linhagem.puxou.mae" : "linhagem.puxou.pai"), x, y, Terreiro.DOURADO, true);
		g.drawString(font, l.atributo().nome(Lingua.daTela()), x, y + 11, Terreiro.TEXTO, true);
		g.drawString(font, Textos.t("linhagem.sangue", galeto.individuo().sangue(l.atributo())), x, y + 22, Terreiro.SUAVE, true);
		if (toque.ler("puxou", x - 2, y - 2, 110, 34, mx, my))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("linhagem.puxou.dica")));
	}

	/** O golpe que ele já trouxe do ovo. Se ele o trocou por outro, de um compadre, fica só o nome do padrinho. */
	private void golpe(GuiGraphics g, Linhagem l, int ate, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final String quem = galeto.individuo().quemEnsinou();
		final Aprendizado.Item item = Aprendizado.get().item(galeto.individuo().golpeDeCompadre());
		final boolean doOvo = item != null && !quem.isEmpty() && (quem.equals(l.mae()) || quem.equals(l.pai()) || quem.equals(l.padrinho()));
		if (l.padrinho().isEmpty() && !doOvo)
			return;
		final String mestre = l.padrinho().isEmpty() ? quem : l.padrinho();
		final var esp = DadosGaletocraft.get().especie(Assinatura.especie(mestre));
		direita(g, Textos.s(!l.padrinho().isEmpty() ? "linhagem.padrinho" : mestre.equals(l.mae()) ? "linhagem.ensinou.mae" : "linhagem.ensinou.pai"), ate, y, Terreiro.DOURADO);
		direita(g, esp == null ? Assinatura.especie(mestre) : esp.nome(), ate, y + 11, Terreiro.TEXTO);
		if (doOvo)
			direita(g, LivroAntigo.caber(font, item.nome(Lingua.daTela()), 110), ate, y + 22, Terreiro.SUAVE);
		if (toque.ler("ensinou", ate - 110, y - 2, 112, 34, mx, my)) {
			dica.addAll(Galinheiro.frase(font, 0xFFC23D, Component.literal(Assinatura.nome(Lingua.daTela(), mestre))));
			if (doOvo)
				dica.addAll(DicaGolpe.linhas(font, item));
		}
	}

	private void direita(GuiGraphics g, String txt, int ate, int y, int cor) {
		g.drawString(font, txt, ate - font.width(txt), y, cor, true);
	}
}
