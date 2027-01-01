package br.galetocraft.client.tela;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;

import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.texto.Textos;

/** O que as três telas do poleiro têm em comum: o nome do terreiro em cima, com o lápis para mudar, e as abas. */
final class AbasDoPoleiro {
	static final int MORADORES = 0, BASE = 1, VIAGEM = 2;
	private static final String[] NOMES = { "moradores", "base", "viagem" };
	private static final int L = 84, A = 15;

	private AbasDoPoleiro() {}

	/** Como o dono chama este terreiro; sem nome, é só um poleiro. */
	static String titulo(BlockPos onde) {
		final String nome = nome(onde);
		return nome.isEmpty() ? Textos.s("poleiro.titulo") : nome;
	}

	static String nome(BlockPos onde) {
		return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockEntity(onde) instanceof PoleiroMemoria p ? p.base().nome() : "";
	}

	private static Screen tela(int qual, Moradores.Abrir aberto) {
		return switch (qual) {
			case BASE -> new TelaTurma(aberto);
			case VIAGEM -> new TelaViagem(aberto);
			default -> new TelaPoleiro(aberto);
		};
	}

	/** As abas, com a aberta acesa. Tocar em outra troca de tela. Devolve se o lápis está aceso: quem desenha a dica é a tela. */
	static boolean desenhar(GuiGraphics g, Areas toque, Font font, int meio, int y0, int canto, int qual, Moradores.Abrir aberto, int mx, int my) {
		final Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < NOMES.length; i++) {
			final int esta = i, x = meio + (i - 1) * (L + 4) - L / 2, y = y0 + 11;
			final boolean aberta = i == qual, sobre = toque.por("aba" + i, x, y, L, A, mx, my, aberta ? () -> {} : () -> mc.setScreen(tela(esta, aberto)));
			Terreiro.botao(g, font, x, y, L, A, Textos.s("poleiro.aba." + NOMES[i]), aberta || sobre, true);
			if (aberta)
				g.fill(x + 6, y + A, x + L - 6, y + A + 1, Terreiro.DOURADO);
		}
		final boolean lapis = toque.por("batizar", canto - 27, y0 + 11, A, A, mx, my, () -> mc.setScreen(new TelaBatizar(mc.screen, aberto.onde())));
		Terreiro.botao(g, font, canto - 27, y0 + 11, A, A, "", lapis, true);
		TelaGaleto.lapis(g, canto - 23, y0 + 15, lapis ? Terreiro.TEXTO_SOBRE : Terreiro.TEXTO);
		return lapis;
	}
}
