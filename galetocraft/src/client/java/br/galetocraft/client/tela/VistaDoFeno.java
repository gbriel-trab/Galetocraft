package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.rinha.Arquibancada;
import br.galetocraft.rinha.Torcida;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O que vê quem está sentado no feno da Rinha de um amigo (ideia 27): a barra da Torcida dele e que tecla grita. */
public final class VistaDoFeno {
	private static final int LARGURA = 172, ALTURA = 40;

	/** null = não está sentado. */
	private static Arquibancada.Vista vista;
	private static long subiu;

	private VistaDoFeno() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Arquibancada.Vista.TIPO, (v, ctx) -> receber(v));
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> vista = null);
		HudElementRegistry.addLast(GaletocraftMod.id("vista_do_feno"), VistaDoFeno::desenhar);
	}

	/** Chegou notícia do feno: a barra muda e a bandinha do amigo toca aqui também. */
	public static void receber(Arquibancada.Vista v) {
		if (vista != null && v.sentado() && v.torcida() > vista.torcida())
			subiu = System.currentTimeMillis();
		vista = v.sentado() ? v : null;
		if (v.sentado() && v.fim().isEmpty())
			Bandinha.ouvir(v.torcida(), v.porUmFio());
		else
			Bandinha.fechar(v.fim());
	}

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (vista == null || mc.options.hideGui || mc.screen instanceof TelaRinha)
			return;
		final Font font = mc.font;
		final int x = (g.guiWidth() - LARGURA) / 2, y = 12, meio = x + LARGURA / 2;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, meio, y - 7, Textos.s("arquibancada.torcida_de", vista.dono()), Terreiro.PANO_VERDE);
		if (System.currentTimeMillis() - subiu < 500)
			g.fill(x + 2, y + 2, x + LARGURA - 2, y + ALTURA - 2, 0x40FFF0A0);
		g.renderItem(new ItemStack(Items.GOAT_HORN), x + 6, y + 6);
		final int bx = x + 26, bw = LARGURA - 34, by = y + 10;
		g.fill(bx - 1, by - 1, bx + bw + 1, by + 9, 0xFF1A0E07);
		final boolean cheia = vista.torcida() >= Torcida.PONTA;
		g.fill(bx, by, bx + bw * vista.torcida() / Torcida.PONTA, by + 8, cheia && System.currentTimeMillis() / 250 % 2 == 0 ? 0xFFFFF0A0 : Terreiro.DOURADO);
		g.fill(bx, by, bx + bw * vista.torcida() / Torcida.PONTA, by + 2, 0x60FFFFFF);
		final Component dica = vista.gritou() || !vista.fim().isEmpty() ? Textos.t("arquibancada.levantar", mc.options.keyShift.getTranslatedKeyMessage())
				: Textos.t("arquibancada.gritar", mc.options.keyJump.getTranslatedKeyMessage());
		g.drawString(font, dica, meio - font.width(dica) / 2, y + 25, vista.gritou() ? Terreiro.SUAVE : Terreiro.TEXTO_SOBRE, true);
	}
}
