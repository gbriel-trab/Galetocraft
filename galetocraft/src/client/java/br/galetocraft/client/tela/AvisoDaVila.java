package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AoSair;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.Vilas;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** A tábua que desce no alto da tela na primeira vez que o jogador pisa numa vila: o nome dela, com o ladrilho do galo. */
public final class AvisoDaVila {
	private static final Identifier LADRILHO = GaletocraftMod.id("textures/block/vila/ladrilho.png");
	private static final long DESCE = 450, FICA = 5200, SOBE = 500, SEGUNDO_SINO = 380;
	/** TOPO: abaixo do primeiro aviso de progresso do Minecraft, que ocupa os 32 pixels de cima à direita. */
	private static final int TOPO = 42, ALTURA = 36, MARGEM = 14, FIGURA = 24;

	private static Vilas.@Nullable Achou vila;
	private static long desde;
	private static boolean tocou;

	private AvisoDaVila() {}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Vilas.Achou.TIPO, (v, ctx) -> {
			vila = v;
			desde = 0;
		});
		AoSair.registrar(() -> vila = null);
		HudElementRegistry.addLast(GaletocraftMod.id("achou_vila"), AvisoDaVila::desenhar);
	}

	/** O nome que está na tela agora, ou null. */
	public static @Nullable String mostrando() {
		return vila == null || desde == 0 ? null : vila.nome().getString();
	}

	private static void sino(Minecraft mc, float tom) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BELL_BLOCK, tom, 0.5f));
	}

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (vila == null || mc.options.hideGui || mc.screen != null) // com uma tela aberta ela espera
			return;
		final long agora = System.currentTimeMillis();
		if (desde == 0) {
			desde = agora;
			tocou = false;
			sino(mc, 1);
		}
		final long t = agora - desde;
		if (!tocou && t > SEGUNDO_SINO) {
			tocou = true;
			sino(mc, 1.26f);
		}
		if (t > DESCE + FICA + SOBE) {
			vila = null;
			return;
		}
		final Font font = mc.font;
		final String nome = vila.nome().getString(), tamanho = Textos.s("vila.tamanho." + vila.tamanho());
		// o nome no maior tamanho que cabe sem encostar no mapinha
		final int beira = Mapinha.aparece() ? Mapinha.lado() + 12 : 30;
		final float k = Math.clamp((g.guiWidth() - 2f * beira - FIGURA - 3 * MARGEM) / font.width(nome), 1, 2);
		final int larg = Math.max(150, (int) (font.width(nome) * k) + FIGURA + 3 * MARGEM), x = (g.guiWidth() - larg) / 2;
		final float some = t < DESCE ? 1 - volta(t / (float) DESCE) : t > DESCE + FICA ? Mth.square((t - DESCE - FICA) / (float) SOBE) : 0;
		final int y = TOPO - (int) (some * (TOPO + ALTURA));
		Terreiro.tabua(g, x, y, larg, ALTURA, false);
		g.blit(RenderPipelines.GUI_TEXTURED, LADRILHO, x + MARGEM - 4, y + (ALTURA - FIGURA) / 2, 0, 0, FIGURA, FIGURA, 16, 16, 16, 16);
		final int meio = x + MARGEM + FIGURA + (larg - MARGEM - FIGURA) / 2 - 2;
		g.pose().pushMatrix();
		g.pose().translate(meio - font.width(nome) * k / 2, y + 8 + (2 - k) * 4);
		g.pose().scale(k, k);
		g.drawString(font, nome, 0, 0, Terreiro.TEXTO_SOBRE, true);
		g.pose().popMatrix();
		g.drawString(font, tamanho, meio - font.width(tamanho) / 2, y + 25, Terreiro.SUAVE, false);
		Terreiro.faixaTitulo(g, font, x + larg / 2, y - 9, Textos.s("vila.achou"), Terreiro.PANO_VERDE);
	}

	/** Passa um pouco do ponto e volta: a tábua balança ao parar. */
	private static float volta(float t) {
		final float r = t - 1;
		return 1 + 2.2f * r * r * r + 1.2f * r * r;
	}
}
