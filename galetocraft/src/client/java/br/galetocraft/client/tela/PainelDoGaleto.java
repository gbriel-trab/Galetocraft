package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Golpe;
import br.galetocraft.dados.Regras;
import br.galetocraft.dados.Vantagem;
import br.galetocraft.galo.Individuo;
import br.galetocraft.dados.Nomes;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * O galeto em que se está de olho, grande, ao lado de uma lista deles: a paisagem de casa, o nome, contra quem ele é bom e os golpes.
 * Só aparece onde a janela tem lugar; onde não tem, a dica do mouse conta o mesmo.
 */
final class PainelDoGaleto {
	static final int LARGURA = 128;
	private static final int FOTO_A = 84;
	private static final int[] CORES = { 0xFFE8D2A6, 0xFF8AC8FF, 0xFFD7A2FF, 0xFF8CF2D0, 0xFFFFC94A };

	private final GiroModelo giro = new GiroModelo();
	private @Nullable UUID aVista;

	void desenhar(GuiGraphics g, Font font, Areas toque, Guardado quem, int x, int y, int h, int mx, int my, List<FormattedCharSequence> dica, Runnable ficha) {
		final Especie esp = DadosGaletocraft.get().especie(quem.especie());
		if (esp == null)
			return;
		if (!quem.id().equals(aVista)) {
			aVista = quem.id();
			giro.definir(-18, 0);
		}
		final Textos.Lingua lingua = Textos.Lingua.daTela();
		final Individuo ind = quem.individuo();
		Terreiro.tabua(g, x, y, LARGURA, h, false);
		final int dentro = x + 11, w = LARGURA - 22, topo = y + 12;
		TelaBase.vestindo(quem.leva());
		giro.desenhar(g, font, toque, quem.especie(), dentro, topo, dentro + w, topo + FOTO_A, topo + FOTO_A, 0.84f, 0, mx, my, new ArrayList<>(), Terreiro.TEXTO);
		raridade(g, font, esp, dentro + 3, topo + 3);
		int ly = topo + FOTO_A + 8;
		g.drawCenteredString(font, LivroAntigo.caber(font, Apelidos.chamado(quem), w), x + LARGURA / 2, ly, Terreiro.DOURADO);
		ly += 11;
		// sexo, nível e elementos numa linha
		final String nv = Textos.s("bando.nivel", ind.nivel());
		final List<Elemento> els = esp.elementos().stream().filter(e -> LivroAntigo.spriteElemento(e) != null).toList();
		int lx = dentro + (w - font.width(ind.sexo().simbolo) - 4 - font.width(nv) - 2 - els.size() * 14) / 2;
		g.drawString(font, ind.sexo().simbolo, lx, ly, ind.sexo() == Individuo.Sexo.MACHO ? Cenario.MACHO : Cenario.FEMEA, true);
		lx += font.width(ind.sexo().simbolo) + 4;
		g.drawString(font, nv, lx, ly, Terreiro.TEXTO, true);
		lx += font.width(nv) + 4;
		for (Elemento e : els) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(e)), lx, ly - 2, 12, 12);
			lx += 14;
		}
		ly += 14;
		ly = contra(g, font, "bom", Vantagem.bomContra(esp), 0xFF9BE07A, dentro, ly, w);
		ly = contra(g, font, "cuidado", Vantagem.cuidadoCom(esp), 0xFFFF9A80, dentro, ly, w);
		ly += 2;
		for (Golpe gp : Aprendizado.get().equipados(esp.numero(), ind)) {
			if ("concentracao".equals(gp.id())) // essa todos levam: ficam os quatro que a pessoa escolheu
				continue;
			if (ly + 10 > y + h - 28)
				break;
			final Elemento el = gp.elemento();
			g.fill(dentro, ly, dentro + 3, ly + 8, el == null || el == Elemento.NEUTRO ? 0xFFDCC3A0 : 0xFF000000 | el.cor);
			g.drawString(font, LivroAntigo.caber(font, gp.nome(lingua), w - 7), dentro + 6, ly, Terreiro.TEXTO, true);
			ly += 10;
		}
		final boolean sobre = toque.por("painel.ficha", dentro, y + h - 27, w, 17, mx, my, ficha);
		Terreiro.botao(g, font, dentro, y + h - 27, w, 17, Textos.s("acao.ficha"), sobre, true);
	}

	private static int contra(GuiGraphics g, Font font, String qual, List<Elemento> todos, int cor, int x, int y, int w) {
		final List<Elemento> els = todos.stream().filter(e -> LivroAntigo.spriteElemento(e) != null).toList();
		g.drawString(font, Textos.s("bando." + qual), x, y + 2, cor, true);
		int ex = x + w - els.size() * 13 + 1;
		for (Elemento e : els) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, LivroAntigo.sprite(LivroAntigo.spriteElemento(e)), ex, y, 12, 12);
			ex += 13;
		}
		if (els.isEmpty())
			g.drawString(font, "—", x + w - 8, y + 2, Terreiro.SUAVE, true);
		return y + 13;
	}

	/** A raridade em cima da paisagem: a pena da cor dela e o nome. */
	static void raridade(GuiGraphics g, Font font, Especie esp, int x, int y) {
		final int cor = corDaRaridade(esp.raridade());
		final String nome = Nomes.raridade(Textos.Lingua.daTela(), esp.raridade());
		Cenario.letreiro(g, font, "   " + nome, x, y, cor);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.peca("pena_1"), x + 3, y + 1, 9, 9, cor);
	}

	/** Da palha do Caipira ao ouro da Lenda. */
	static int corDaRaridade(@Nullable String raridade) {
		return CORES[Regras.degrau(raridade)];
	}
}
