package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Tela da Equipe (tecla G): os galetos que o treinador carrega (até 5), cada um com o modelo 3D.
 * Clicar num galeto abre a ficha completa dele ({@link TelaGaleto}). Só mostra galetos já capturados.
 */
public class TelaEquipe extends TelaBase {
	private static final int CARTAO_L = 58, CARTAO_A = 100, ESPACO = 6, MARGEM = 12;
	private static final int LARGURA = MARGEM * 2 + CARTAO_L * EquipeTreinador.VAGAS_EQUIPE + ESPACO * (EquipeTreinador.VAGAS_EQUIPE - 1);
	private static final int ALTURA = 156;

	private int x0, y0;

	public TelaEquipe() {
		super(Component.literal(Nomes.BANDO));
	}

	private EquipeTreinador equipe() {
		return minecraft == null || minecraft.player == null ? EquipeTreinador.VAZIA
				: minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
	}

	@Override
	protected void init() {
		x0 = (width - LARGURA) / 2;
		y0 = (height - ALTURA) / 2;
	}

	private int cartaoX(int i) {
		return x0 + MARGEM + i * (CARTAO_L + ESPACO);
	}

	private int cartaoY() {
		return y0 + 26;
	}

	private int cartaoSobMouse(double mx, double my) {
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++)
			if (mx >= cartaoX(i) && mx < cartaoX(i) + CARTAO_L && my >= cartaoY() && my < cartaoY() + CARTAO_A)
				return i;
		return -1;
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		painel(g, x0, y0, LARGURA, ALTURA);
		g.drawString(font, Nomes.BANDO, x0 + MARGEM, y0 + 10, OURO, false);

		final EquipeTreinador eq = equipe();
		final List<EquipeTreinador.Guardado> lista = eq.equipe();
		final String contagem = lista.size() + "/" + EquipeTreinador.VAGAS_EQUIPE;
		g.drawString(font, contagem, x0 + MARGEM + font.width(Nomes.BANDO) + 6, y0 + 10, CINZA, false);
		// botão do Galetário (tecla H)
		final String gal = "Galetário";
		final int gw = font.width(gal) + 14, gx = x0 + LARGURA - MARGEM - gw, gy = y0 + 6;
		final boolean sobreGal = mx >= gx && mx < gx + gw && my >= gy && my < gy + 15;
		g.fill(gx, gy, gx + gw, gy + 15, sobreGal ? 0xFFFFD36B : 0xFFFFC23D);
		g.drawString(font, gal, gx + 7, gy + 4, 0xFF2B1B13, false);
		botaoGaletario = new int[] { gx, gy, gw, 15 };

		final int sob = cartaoSobMouse(mx, my);
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++) {
			final int x = cartaoX(i), y = cartaoY();
			final boolean ocupado = i < lista.size();
			g.fill(x, y, x + CARTAO_L, y + CARTAO_A, ocupado && i == sob ? COR_CARTAO_SOBRE : COR_CARTAO);
			g.renderOutline(x, y, CARTAO_L, CARTAO_A, ocupado && i == sob ? COR_BORDA : COR_BORDA_FRACA);
			if (!ocupado) {
				g.drawCenteredString(font, "vazio", x + CARTAO_L / 2, y + CARTAO_A / 2 - 4, CINZA_ESCURO);
				continue;
			}
			final EquipeTreinador.Guardado gd = lista.get(i);
			final Especie esp = DadosGaletocraft.get().especie(gd.especie());
			final Individuo ind = gd.individuo();
			modelo(g, gd.especie(), x + 2, y + 2, x + CARTAO_L - 2, y + CARTAO_A - 26, mx, my);
			final String nome = esp == null ? gd.especie() : esp.nome();
			g.drawCenteredString(font, nome, x + CARTAO_L / 2, y + CARTAO_A - 22, BRANCO);
			g.drawCenteredString(font, ind.sexo().simbolo + " Nv. " + ind.nivel(), x + CARTAO_L / 2, y + CARTAO_A - 11,
					ind.sexo() == Individuo.Sexo.MACHO ? 0xFF6EC8FF : 0xFFFF8AD8);
		}

		botaoInicial = null;
		if (lista.isEmpty() && !eq.escolheuInicial()) {
			final String txt = "Escolher meu inicial";
			final int bw = font.width(txt) + 20, bx = x0 + (LARGURA - bw) / 2, by = cartaoY() + CARTAO_A / 2 - 9;
			final boolean s = mx >= bx && mx < bx + bw && my >= by && my < by + 18;
			g.fill(bx, by, bx + bw, by + 18, s ? 0xFFFFD36B : 0xFFFFC23D);
			g.drawString(font, txt, bx + 10, by + 5, 0xFF2B1B13, false);
			botaoInicial = new int[] { bx, by, bw, 18 };
		}
		final String rodape = lista.isEmpty() ? "Capture galetos com a Pena de Captura"
				: "Clique num galeto para ver tudo sobre ele";
		g.drawString(font, rodape, x0 + MARGEM, y0 + ALTURA - 16, CINZA, false);
		if (!eq.reservas().isEmpty()) {
			final String r = Nomes.PLANTEL + ": " + eq.reservas().size();
			g.drawString(font, r, x0 + LARGURA - MARGEM - font.width(r), y0 + ALTURA - 16, CINZA, false);
		}
	}

	private int[] botaoInicial, botaoGaletario;

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		if (botaoGaletario != null && evento.x() >= botaoGaletario[0] && evento.x() < botaoGaletario[0] + botaoGaletario[2]
				&& evento.y() >= botaoGaletario[1] && evento.y() < botaoGaletario[1] + botaoGaletario[3] && minecraft != null) {
			minecraft.setScreen(new TelaGaletario());
			return true;
		}
		if (botaoInicial != null && evento.x() >= botaoInicial[0] && evento.x() < botaoInicial[0] + botaoInicial[2]
				&& evento.y() >= botaoInicial[1] && evento.y() < botaoInicial[1] + botaoInicial[3] && minecraft != null) {
			minecraft.setScreen(new TelaInicial());
			return true;
		}
		final int i = cartaoSobMouse(evento.x(), evento.y());
		final List<EquipeTreinador.Guardado> lista = equipe().equipe();
		if (i >= 0 && i < lista.size() && minecraft != null) {
			minecraft.setScreen(new TelaGaleto(this, lista.get(i)));
			return true;
		}
		return super.mouseClicked(evento, duplo);
	}
}
