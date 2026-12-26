package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.corrida.CorridaNaTela;
import br.galetocraft.client.corrida.CorridaNaTela.Fase;
import br.galetocraft.corrida.Corrida;
import br.galetocraft.corrida.Volta;
import br.galetocraft.texto.Textos;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * O que quem corre vê por cima do jogo: o relógio no alto com uma bolinha por porteira, a seta que aponta a próxima, a diferença para a
 * sombra a cada passagem, o três, dois, um, e o tempo grande na chegada.
 */
public final class PlacaDaCorrida {
	private static final Identifier SETA = GaletocraftMod.id("textures/entity/corrida/seta_clara.png");
	private static final int LARGURA = 112, ALTURA = 36, TOPO = 4, BOLA = 5, SETA_L = 20;
	private static final int FALTA = 0xFF6A4A2A, AGORA = 0xFFFFF4C0, GANHA = 0xFF2F7A3E, PERDE = 0xFFA83028;
	/** De perto assim, em graus, a próxima está bem na frente. */
	private static final float NA_FRENTE = 12;

	private PlacaDaCorrida() {}

	public static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		final Fase fase = CorridaNaTela.fase();
		if (fase == Fase.NADA || fase == Fase.ESPERA || mc.options.hideGui || mc.player == null || mc.screen instanceof TelaPista)
			return;
		final float parcial = tempo.getGameTimeDeltaPartialTick(false), agora = CorridaNaTela.relogio() + parcial;
		final int meio = g.guiWidth() / 2;
		relogio(g, mc.font, fase, agora, meio);
		if (CorridaNaTela.proxima() != null)
			seta(g, mc, CorridaNaTela.proxima(), parcial, meio);
		if (fase == Fase.CONTA && agora >= 0 && agora < Corrida.CONTAGEM)
			grande(g, mc.font, String.valueOf(Math.ceilDiv(Corrida.CONTAGEM - (int) agora, 20)), agora % 20 / 20, Terreiro.TEXTO);
		else if (fase == Fase.VALENDO && agora < 14)
			grande(g, mc.font, Textos.s("corrida.ja"), agora / 14, Terreiro.DOURADO);
	}

	private static void relogio(GuiGraphics g, Font font, Fase fase, float agora, int meio) {
		final int x = meio - LARGURA / 2;
		Terreiro.tabua(g, x, TOPO, LARGURA, ALTURA, false);
		final var fim = CorridaNaTela.fim();
		final int centesimos = fase == Fase.CONTA ? 0 : fim != null ? fim.tempo() : (int) (agora * Volta.DO_PASSO);
		// o relógio não treme: cada algarismo tem o seu lugar
		final String txt = Volta.texto(centesimos).getString();
		escrita(g, font, txt, meio, TOPO + 7, 2, fim != null && (fim.lugar() == 1 || fim.venceuASombra()) ? Terreiro.DOURADO : Terreiro.TEXTO);
		// uma bolinha por porteira; a da largada é a última
		final int n = CorridaNaTela.todas(), feitas = CorridaNaTela.feitas(), passo = BOLA + 3;
		for (int i = 0; i < n; i++) {
			final int bx = meio - (n * passo - 3) / 2 + i * passo, by = TOPO + ALTURA - 11;
			final boolean feita = i < feitas, daVez = i == feitas && fase != Fase.FIM;
			g.fill(bx, by, bx + BOLA, by + BOLA, 0xFF1A0E08);
			g.fill(bx + 1, by + 1, bx + BOLA - 1, by + BOLA - 1, feita ? Terreiro.DOURADO : daVez && (int) agora / 5 % 2 == 0 ? AGORA : FALTA);
		}
		final Integer d = CorridaNaTela.diferenca();
		if (d == null)
			return;
		final String dif = Volta.diferenca(d).getString();
		Terreiro.flamula(g, font, x + LARGURA + 3, TOPO + 9, font.width(dif) + 10, 14, d <= 0 ? GANHA : PERDE, dif);
	}

	/** Os algarismos numa grade, para o número que corre não balançar. */
	private static void escrita(GuiGraphics g, Font font, String txt, int meio, int y, float k, int cor) {
		float larg = 0;
		for (int i = 0; i < txt.length(); i++)
			larg += passo(txt.charAt(i));
		g.pose().pushMatrix();
		g.pose().translate(meio - larg * k / 2, y);
		g.pose().scale(k, k);
		int x = 0;
		for (int i = 0; i < txt.length(); i++) {
			final String c = txt.substring(i, i + 1);
			g.drawString(font, c, x + (passo(txt.charAt(i)) - font.width(c)) / 2, 0, cor, true);
			x += passo(txt.charAt(i));
		}
		g.pose().popMatrix();
	}

	private static int passo(char c) {
		return Character.isDigit(c) ? 6 : 3;
	}

	/** Um número que nasce grande e encolhe até o lugar. */
	private static void grande(GuiGraphics g, Font font, String txt, float parte, int cor) {
		final float k = 4 + 3 * Mth.square(Mth.square(1 - parte));
		final int alfa = parte > 0.75f ? (int) (255 * (1 - parte) * 4) : 255;
		if (alfa < 8)
			return;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * 0.36f);
		g.pose().scale(k, k);
		g.drawString(font, txt, -font.width(txt) / 2, -4, alfa << 24 | cor & 0xFFFFFF, true);
		g.pose().popMatrix();
	}

	/** Para onde virar e quanto falta. Com a porteira bem na frente a seta fica dourada. */
	private static void seta(GuiGraphics g, Minecraft mc, BlockPos onde, float parcial, int meio) {
		final Vec3 eu = mc.player.getPosition(parcial), la = Vec3.atBottomCenterOf(onde).subtract(eu);
		final float vira = Mth.wrapDegrees((float) (Mth.atan2(la.z, la.x) * Mth.RAD_TO_DEG) - 90 - mc.gameRenderer.getMainCamera().yRot());
		final int y = TOPO + ALTURA + 5 + SETA_L / 2, cor = Math.abs(vira) < NA_FRENTE ? Terreiro.DOURADO : Terreiro.TEXTO;
		g.pose().pushMatrix();
		g.pose().translate(meio, y);
		g.pose().rotate(vira * Mth.DEG_TO_RAD);
		g.blit(RenderPipelines.GUI_TEXTURED, SETA, -SETA_L / 2, -SETA_L / 2, 0, 0, SETA_L, SETA_L, SETA_L, SETA_L, cor);
		g.pose().popMatrix();
		final String longe = String.valueOf(Math.round(la.horizontalDistance()));
		final int l = mc.font.width(longe), x = meio - l / 2, ny = y + SETA_L / 2 + 4;
		g.fill(x - 3, ny - 2, x + l + 2, ny + 9, 0xB02B1B13);
		g.drawString(mc.font, longe, x, ny, cor, true);
	}
}
