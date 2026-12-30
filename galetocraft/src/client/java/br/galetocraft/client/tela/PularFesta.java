package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.rinha.RedeRinha;
import br.galetocraft.rinha.RedeRinha.Como;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * O botão que pula o fim da Rinha: a tecla de lançar acaba com as últimas mensagens, a festa e a espera da última Pena, e o galeto volta
 * para a pessoa. Quem decide é o servidor; aqui só se mostra a tecla enquanto ela vale.
 */
public final class PularFesta {
	private static final int ALTURA = 18, DO_CHAO = 104;
	private static Como como = Como.ACABOU;

	private PularFesta() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(RedeRinha.Festa.TIPO, (f, ctx) -> {
			como = f.como();
			if (como == Como.PULOU)
				Bandinha.calar();
		});
		AoSair.registrar(() -> como = Como.ACABOU);
		HudElementRegistry.addLast(GaletocraftMod.id("pular_festa"), PularFesta::noMundo);
	}

	/** A festa ainda corre, e dá para pular? */
	public static boolean agora() {
		return como == Como.CORRE || como == Como.COM_PENA;
	}

	private static void noMundo(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (agora() && mc.player != null && !mc.options.hideGui && mc.screen == null && !mc.player.isSpectator())
			desenhar(g, mc.font, g.guiWidth() / 2, g.guiHeight() - DO_CHAO, como == Como.COM_PENA && AjudaNaTela.comPena(mc.player), false);
	}

	/** A plaquinha, com o meio em {@code cx}: a tecla e "Pular" e, com o vencido tonto e uma Pena na mão, o botão do mouse que a usa. Devolve {x, y, w, h}. */
	static int[] desenhar(GuiGraphics g, Font font, int cx, int y, boolean pena, boolean aceso) {
		final String nome = GaletocraftClient.TECLA_LANCAR.getTranslatedKeyMessage().getString(), pular = Textos.s("rinha.pular"), captura = Textos.s("mira.pena");
		final int tecla = GaletocraftClient.TECLA_LANCAR.isUnbound() ? 0 : font.width(nome) + 5, daPena = pena ? 13 + font.width(captura) + 10 : 0,
				w = daPena + tecla + (tecla == 0 ? 8 : 11) + font.width(pular), x = cx - w / 2;
		AjudaNaTela.placa(g, x, y, w, ALTURA);
		if (pena) {
			AjudaNaTela.rato(g, x + 4, y + 3, true);
			g.drawString(font, captura, x + 17, y + 5, Terreiro.TEXTO, true);
			g.fill(x + daPena - 1, y + 3, x + daPena, y + ALTURA - 3, 0x60FFF0D8);
		}
		if (tecla > 0)
			AjudaNaTela.tecla(g, font, nome, x + daPena + 3, y + 2, tecla);
		g.drawString(font, pular, x + daPena + tecla + (tecla == 0 ? 4 : 7), y + 5, aceso ? 0xFFFFD54A : Terreiro.TEXTO, true);
		return new int[] { x, y, w, ALTURA };
	}

	/** Para as provas: o que o servidor disse por último. */
	public static Como teste() {
		return como;
	}
}
