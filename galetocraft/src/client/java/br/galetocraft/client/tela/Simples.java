package br.galetocraft.client.tela;

import java.util.Locale;

import br.galetocraft.client.Opcoes;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Especie;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * O jeito simples de mostrar um galeto, que é como o jogo vem: quatro coisas em estrelas (Vida, Força, Defesa e Rapidez), o fôlego de um
 * golpe em tracinhos iguais aos da barra e a força dele em palavras. Quem gosta de números liga os detalhes ({@link Opcoes#detalhes}).
 */
final class Simples {
	static final int ESTRELAS = 5, LINHA = 12;
	private static final int FOLEGO = 0xFFFF9A2E, CHEIA = 0xFFE8A51C, VAZIA = 0x409A7A4A;

	private Simples() {}

	/** As quatro coisas que contam um galeto, cada uma com a régua dela: a partir de que valor, no nível 50, vem mais uma estrela. */
	enum Jeito {
		VIDA(0xFFC0392B, 65, 80, 100, 135), FORCA(0xFFA0521A, 60, 85, 105, 150), DEFESA(0xFF2E5C8A, 50, 65, 85, 110), RAPIDEZ(0xFF2F7D3A, 40, 60, 90, 125);

		final int cor;
		private final int[] regua;

		Jeito(int cor, int... regua) {
			this.cor = cor;
			this.regua = regua;
		}

		double valor(Especie e) {
			return switch (this) {
				case VIDA -> e.base(Atributo.HP);
				case FORCA -> Math.max(e.base(Atributo.ATAQUE_FISICO), e.base(Atributo.ATAQUE_MAGICO));
				case DEFESA -> (e.base(Atributo.DEFESA_FISICA) + e.base(Atributo.DEFESA_MAGICA)) / 2.0;
				case RAPIDEZ -> e.base(Atributo.VELOCIDADE);
			};
		}

		int estrelas(Especie e) {
			int n = 1;
			for (int r : regua)
				if (valor(e) >= r)
					n++;
			return n;
		}

		String nome() {
			return Textos.s("simples." + name().toLowerCase(Locale.ROOT));
		}
	}

	static boolean ligado() {
		return !Opcoes.detalhes();
	}

	/** Uma linha: o nome e as cinco estrelas encostadas na direita. {@code quantas} &lt; 0 = ainda não se sabe. */
	static void linha(GuiGraphics g, Font font, Jeito j, int quantas, int x, int y, int w) {
		g.drawString(font, j.nome(), x, y, j.cor, false);
		if (quantas < 0) {
			g.drawString(font, "???", x + w - font.width("???"), y, LivroAntigo.SEPIA, false);
			return;
		}
		for (int i = 0; i < ESTRELAS; i++)
			estrela(g, x + w - (ESTRELAS - i) * 8 + 1, y, i < quantas ? CHEIA : VAZIA);
	}

	/** Uma estrela de 7 por 7, a ponto. */
	static void estrela(GuiGraphics g, int x, int y, int cor) {
		g.fill(x + 3, y, x + 4, y + 2, cor);
		g.fill(x, y + 2, x + 7, y + 3, cor);
		g.fill(x + 1, y + 3, x + 6, y + 4, cor);
		g.fill(x + 1, y + 4, x + 6, y + 5, cor);
		g.fill(x + 1, y + 5, x + 3, y + 6, cor);
		g.fill(x + 4, y + 5, x + 6, y + 6, cor);
		g.fill(x, y + 6, x + 2, y + 7, cor);
		g.fill(x + 5, y + 6, x + 7, y + 7, cor);
	}

	/** Quantos tracinhos da barra de fôlego um golpe gasta: cada um vale dez. */
	static int tracos(int folego) {
		return Math.ceilDiv(folego, 10);
	}

	static int larguraDoFolego(int folego) {
		return Math.max(0, tracos(folego) * 4 - 1);
	}

	/** O fôlego que um golpe gasta, nos mesmos tracinhos laranja da barra. */
	static void folego(GuiGraphics g, int x, int y, int folego, boolean pode) {
		for (int i = 0; i < tracos(folego); i++) {
			g.fill(x + i * 4, y, x + i * 4 + 3, y + 7, pode ? 0xFF7A3E08 : 0xFF5A1A14);
			g.fill(x + i * 4, y, x + i * 4 + 3, y + 6, pode ? FOLEGO : 0xFFB8463A);
		}
	}

	/** "golpe leve", "golpe forte" ou "golpe muito forte", contando todos os acertos dele; "" para quem não causa dano. */
	static String forca(String golpe, Integer deCadaAcerto) {
		return switch (degrau(golpe, deCadaAcerto)) {
			case 0 -> "";
			case 1 -> Textos.s("simples.leve");
			case 2 -> Textos.s("simples.forte");
			default -> Textos.s("simples.muito_forte");
		};
	}

	/** O quanto este golpe bate, contando todos os acertos dele: 1 leve, 2 forte, 3 muito forte; 0 = não causa dano. */
	static int degrau(String golpe, Integer deCadaAcerto) {
		final int poder = br.galetocraft.dados.Suportes.get().poderInteiro(golpe, deCadaAcerto);
		return poder <= 0 ? 0 : poder < 65 ? 1 : poder < 100 ? 2 : 3;
	}

	/** Quanto a {@link #marca} ocupa, com a folga. */
	static final int MARCA = 11;
	private static final int BARRA = 0xFFF6E7C4, BARRA_VAZIA = 0xFF4A3323, APOIO = 0xFF8FDDE8, CURA = 0xFFFF8FA0;

	/**
	 * O que o golpe faz, antes de ler o nome: três barrinhas dizem o quanto um ataque bate; o coração é de quem cura, e a estrela, de quem
	 * ajuda de outro jeito. A Concentração é descanso, e não tem marca. São 8 por 7.
	 */
	static void marca(net.minecraft.client.gui.GuiGraphics g, int x, int y, int degrau, boolean cura, boolean pode) {
		if (degrau > 0) {
			for (int i = 0; i < 3; i++) {
				final int alto = 3 + 2 * i;
				g.fill(x + 3 * i, y + 7 - alto, x + 3 * i + 2, y + 7, i < degrau ? apagada(BARRA, pode) : BARRA_VAZIA);
			}
		} else if (cura) {
			final int cor = apagada(CURA, pode);
			g.fill(x, y + 1, x + 3, y + 3, cor);
			g.fill(x + 4, y + 1, x + 7, y + 3, cor);
			for (int i = 0; i < 4; i++)
				g.fill(x + i, y + 3 + i, x + 7 - i, y + 4 + i, cor);
		} else {
			final int cor = apagada(APOIO, pode);
			g.fill(x + 3, y, x + 4, y + 7, cor);
			g.fill(x, y + 3, x + 7, y + 4, cor);
			g.fill(x + 2, y + 2, x + 5, y + 5, cor);
		}
	}

	private static int apagada(int cor, boolean pode) {
		return pode ? cor : cor & 0xFFFFFF | 0x70000000;
	}
}
