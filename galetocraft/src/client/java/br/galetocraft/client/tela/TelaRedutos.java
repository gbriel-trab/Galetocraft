package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.Redutos;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * O sexto lugar (ideia 13): um mato novo virou casa, mas os cinco redutos estão ocupados. O jogador segura no que dá a vez,
 * ou no próprio lugar novo. Esc deixa para depois: o novo continua esperando.
 */
public class TelaRedutos extends TelaBase {
	private static final int LARGURA = 330, LINHA = 25;
	private final List<Segurar> segurar = new ArrayList<>();
	private List<Reduto> linhas = List.of();
	private int[] depois;

	public TelaRedutos() {
		super(Textos.t("reduto.cheio"));
	}

	@Override
	public void tick() {
		for (int i = 0; i < segurar.size() && i < linhas.size(); i++)
			if (segurar.get(i).tick()) {
				ClientPlayNetworking.send(new Redutos.Desfazer(linhas.get(i)));
				onClose();
				return;
			}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final Reduto novo = MeusRedutos.lugares().pronto();
		linhas = new ArrayList<>(MeusRedutos.lugares().redutos());
		if (novo != null)
			linhas.add(novo);
		while (segurar.size() < linhas.size())
			segurar.add(new Segurar(25));
		final int altura = 32 + linhas.size() * LINHA + 30, x = (width - LARGURA) / 2, y = (height - altura) / 2 + 4;
		Terreiro.tabua(g, x, y, LARGURA, altura, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERDE);
		g.drawCenteredString(font, Textos.s("reduto.cheio.qual"), x + LARGURA / 2, y + 16, Terreiro.TEXTO);
		for (int i = 0; i < linhas.size(); i++) {
			final Reduto r = linhas.get(i);
			final Especie esp = DadosGaletocraft.get().especie(r.especie());
			final boolean ehNovo = r == novo;
			final int ly = y + 29 + i * LINHA, lx = x + 12, lw = LARGURA - 24;
			g.fill(lx, ly, lx + lw, ly + LINHA - 2, ehNovo ? 0x66356B2E : 0x66140A04);
			g.renderOutline(lx, ly, lw, LINHA - 2, ehNovo ? COR_BORDA : COR_BORDA_FRACA);
			figura(g, r.especie(), lx + 2, ly + 1, 21, 0xFFFFFFFF);
			final String nome = esp == null ? r.especie() : esp.nome();
			g.drawString(font, nome, lx + 27, ly + 3, Terreiro.TEXTO, true);
			int depoisDoNome = lx + 31 + font.width(nome);
			if (ehNovo) {
				g.drawString(font, Textos.s("reduto.novo"), depoisDoNome, ly + 3, Terreiro.DOURADO, true);
				depoisDoNome += font.width(Textos.s("reduto.novo")) + 4;
			}
			// a distância vai na linha do nome: junto de um bioma comprido ela saía cortada
			g.drawString(font, "· " + MeusRedutos.longe(r).getString(), depoisDoNome, ly + 3, Terreiro.SUAVE, true);
			g.drawString(font, LivroAntigo.caber(font, MeusRedutos.bioma(r.bioma()).getString(), lw - 27 - 114), lx + 27, ly + 13, Terreiro.SUAVE, true);
			MeusRedutos.ninhos(g, r, lx + lw - 86 - 7 - 6 * r.tamanho(), ly + 6);
			if (Galinheiro.sobre(mx, my, lx, ly, lw - 82, LINHA - 2))
				Terreiro.dica(g, font, Galinheiro.frase(font, 0xFFF4E0, MeusRedutos.explica(r)), mx, my);
			segurar.get(i).desenhar(g, font, lx + lw - 80, ly + 2, 78, LINHA - 6, Textos.s("reduto.desfazer"), mx, my, tick, true, 0xFF9E2A22);
			if (segurar.get(i).dentro(mx, my))
				Terreiro.dica(g, font, Galinheiro.frase(font, 0xFFF4E0, Textos.t("reduto.desfazer.dica")), mx, my);
		}
		final int by = y + altura - 28;
		depois = new int[] { x + LARGURA / 2 - 60, by, 120, 18 };
		Terreiro.botao(g, font, depois[0], by, 120, 18, Textos.s("reduto.depois"), Galinheiro.sobre(mx, my, depois[0], by, 120, 18), true);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		for (int i = 0; i < linhas.size() && i < segurar.size(); i++)
			if (segurar.get(i).clicar(evento.x(), evento.y()))
				return true;
		if (depois != null && Galinheiro.sobre(evento.x(), evento.y(), depois[0], depois[1], depois[2], depois[3])) {
			onClose();
			return true;
		}
		return super.mouseClicked(evento, duplo);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent evento) {
		segurar.forEach(Segurar::soltar);
		return super.mouseReleased(evento);
	}

	/** Para o teste automático: o meio do botão da linha i. */
	public double[] testeBotao(int i) {
		return new double[] { segurar.get(i).meioX(), segurar.get(i).meioY() };
	}
}
