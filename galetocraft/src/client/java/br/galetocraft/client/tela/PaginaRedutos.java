package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.dados.Especie;
import br.galetocraft.lacos.LugaresDoMato.Reduto;
import br.galetocraft.lacos.LugaresDoMato.Solto;
import br.galetocraft.lacos.Numeros;
import br.galetocraft.lacos.Redutos;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.FormattedCharSequence;

/**
 * A fita "Redutos" da página de uma espécie: onde ficam os redutos dela, com o bioma e a distância, os lugares que ainda
 * estão juntando galetos e o botão de segurar que desfaz um reduto.
 */
final class PaginaRedutos {
	private static final int LINHA = 31;
	private final List<Segurar> segurar = new ArrayList<>();
	private List<Reduto> linhas = List.of();

	void desenhar(GuiGraphics g, Font font, Especie esp, int x, int y, int w, int h, int mx, int my, float tick, List<FormattedCharSequence> dica) {
		linhas = MeusRedutos.de(esp.id());
		while (segurar.size() < linhas.size())
			segurar.add(new Segurar(25));
		g.drawString(font, Textos.s("reduto.fita"), x, y, LivroAntigo.TINTA_VERMELHA, false);
		final String conta = MeusRedutos.lugares().redutos().size() + "/" + Numeros.REDUTOS;
		g.drawString(font, conta, x + w - font.width(conta), y, LivroAntigo.TINTA_SUAVE, false);
		if (Galinheiro.sobre(mx, my, x + w - font.width(conta) - 2, y - 1, font.width(conta) + 4, 10))
			dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("reduto.conta", MeusRedutos.lugares().redutos().size(), Numeros.REDUTOS)));
		int ly = y + 13;
		for (int i = 0; i < linhas.size(); i++) {
			final Reduto r = linhas.get(i);
			LivroAntigo.prancha(g, x, ly, w, LINHA - 2, LivroAntigo.SEPIA);
			final int nome = x + 9 + MeusRedutos.ninhos(g, r, x + 5, ly + 4), fim = x + w - 5 - font.width(MeusRedutos.conta(r));
			g.drawString(font, LivroAntigo.caber(font, MeusRedutos.bioma(r.bioma()).getString(), fim - nome - 3), nome, ly + 5, LivroAntigo.TINTA, false);
			g.drawString(font, MeusRedutos.conta(r), fim, ly + 5, LivroAntigo.TINTA_SUAVE, false);
			g.drawString(font, LivroAntigo.caber(font, MeusRedutos.longe(r).getString(), w - 78), x + 6, ly + 17, LivroAntigo.TINTA_SUAVE, false);
			segurar.get(i).desenhar(g, font, x + w - 66, ly + 13, 63, 13, Textos.s("reduto.desfazer"), mx, my, tick, true, 0xFF9E2A22);
			if (segurar.get(i).dentro(mx, my))
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("reduto.desfazer.dica")));
			else if (Galinheiro.sobre(mx, my, x, ly, w, LINHA - 2)) {
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, MeusRedutos.explica(r)));
				dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("reduto.lugar", r.onde().getX(), r.onde().getZ())));
			}
			ly += LINHA;
		}
		// os lugares que ainda estão juntando, do mais cheio para o mais vazio
		for (Object[] l : juntando(esp.id())) {
			if (ly + 11 > y + h)
				break;
			final Solto s = (Solto) l[0];
			for (int i = 0; i < Numeros.SOLTOS; i++)
				g.blitSprite(RenderPipelines.GUI_TEXTURED, MeusRedutos.sprite("reduto"), x + i * 14, ly, 13, 11, i < (int) l[1] ? 0xFFFFFFFF : 0x50FFFFFF);
			g.drawString(font, LivroAntigo.caber(font, MeusRedutos.bioma(s.bioma()).getString(), w - Numeros.SOLTOS * 14 - 4), x + Numeros.SOLTOS * 14 + 4, ly + 2,
					LivroAntigo.TINTA_SUAVE, false);
			if (Galinheiro.sobre(mx, my, x, ly - 1, w, 13)) {
				dica.addAll(Galinheiro.frase(font, 0xFFF4E0, Textos.t("reduto.juntando", l[1], Numeros.SOLTOS)));
				dica.addAll(Galinheiro.frase(font, Galinheiro.DICA_SUAVE, Textos.t("reduto.lugar", s.onde().getX(), s.onde().getZ())));
			}
			ly += 15;
		}
		if (linhas.isEmpty())
			for (FormattedCharSequence l : font.split(Textos.t("reduto.nenhum"), w)) {
				if (ly + 9 > y + h)
					break;
				g.drawString(font, l, x, ly + 2, LivroAntigo.SEPIA, false);
				ly += 10;
			}
	}

	/** Cada lugar com menos de três, uma vez só: {o último solto ali, quantos}. */
	private static List<Object[]> juntando(String especie) {
		final List<Object[]> l = new ArrayList<>();
		final List<Solto> soltos = MeusRedutos.lugares().soltos();
		for (int i = soltos.size() - 1; i >= 0; i--) {
			final Solto s = soltos.get(i);
			if (s.especie().equals(especie) && l.stream().noneMatch(o -> ((Solto) o[0]).dimensao().equals(s.dimensao())
					&& br.galetocraft.lacos.LugaresDoMato.perto(((Solto) o[0]).onde(), s.onde())))
				l.add(new Object[] { s, Math.min(Numeros.SOLTOS, MeusRedutos.lugares().juntos(especie, s.dimensao(), s.onde())) });
		}
		l.sort((a, b) -> (int) b[1] - (int) a[1]);
		return l;
	}

	void tick() {
		for (int i = 0; i < segurar.size() && i < linhas.size(); i++)
			if (segurar.get(i).tick()) {
				ClientPlayNetworking.send(new Redutos.Desfazer(linhas.get(i)));
				segurar.get(i).esvaziar();
			}
	}

	boolean clicar(double mx, double my) {
		for (int i = 0; i < linhas.size() && i < segurar.size(); i++)
			if (segurar.get(i).clicar(mx, my))
				return true;
		return false;
	}

	void soltar() {
		segurar.forEach(Segurar::soltar);
	}

	double[] testeBotao(int i) {
		return new double[] { segurar.get(i).meioX(), segurar.get(i).meioY() };
	}
}
