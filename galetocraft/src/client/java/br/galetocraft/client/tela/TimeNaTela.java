package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.foto.Visor;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.trabalho.Ajuda;
import br.galetocraft.cura.Saude;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import org.jspecify.annotations.Nullable;

/**
 * O time na tela do jogo: os cinco lugares do Bando, em pé, embaixo do mapinha. Cada um mostra a cara, o nome, o nível, o Vigor e quanto
 * falta para subir. O primeiro, que é quem sai com a tecla de lançar, tem a beirada dourada; quem está solto, a verde; e quem não aguenta
 * mais lutar fica apagado, dormindo.
 */
public final class TimeNaTela {
	/** Largura de uma vaga e a altura dela numa janela baixa e numa alta. */
	private static final int LARGURA = 84, BAIXA = 18, ALTA = 23, JANELA_ALTA = 300;
	private static final int VERDE = 0xFF6FC24A;

	/** Onde o time está, {x, y, largura, altura}; null = fora da tela. */
	private static int @Nullable [] lugar;

	private TimeNaTela() {}

	public static void registrar() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, GaletocraftMod.id("time"), TimeNaTela::desenhar);
		TimeNaMochila.registrar();
	}

	/** Some com F1, F3, telas, na Rinha e com a máquina de fotos. */
	private static boolean aparece(Minecraft mc) {
		return Opcoes.time() && mc.player != null && mc.screen == null && !mc.options.hideGui && !mc.player.isSpectator() && !mc.debugEntries.isOverlayVisible() && !Bandinha.naRinha() && !Visor.aberto();
	}

	private static void desenhar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		lugar = null;
		if (!aparece(mc))
			return;
		final List<Guardado> time = EquipeTreinador.de(mc.player).equipe();
		if (time.isEmpty())
			return;
		final int passo = g.guiHeight() >= JANELA_ALTA ? ALTA : BAIXA;
		final int[] onde = Mapinha.embaixo(mc.player, passo * EquipeTreinador.VAGAS_EQUIPE);
		final Guardado fora = Ajuda.fora(mc.player);
		for (int i = 0; i < EquipeTreinador.VAGAS_EQUIPE; i++) {
			final int y = onde[1] + i * passo;
			if (i < time.size())
				vaga(g, mc.font, mc.player, time.get(i), onde[0], y, LARGURA, passo - 1, i == 0, fora != null && fora.id().equals(time.get(i).id()));
			else
				vazia(g, onde[0], y, passo - 1);
		}
		lugar = new int[] { onde[0], onde[1], LARGURA, passo * EquipeTreinador.VAGAS_EQUIPE };
	}

	/** Um galeto do time num cartãozinho de {@code w × h} (de 17 pontos de altura para cima). */
	static void vaga(GuiGraphics g, Font font, LocalPlayer eu, Guardado quem, int x, int y, int w, int h, boolean primeiro, boolean fora) {
		final int vigor = Saude.agora(eu, quem.id());
		final boolean dorme = Saude.dorme(eu, quem.id());
		AjudaNaTela.placa(g, x, y, w, h);
		g.fill(x, y, x + 2, y + h, fora ? VERDE : primeiro ? Terreiro.DOURADO : 0xFF7A4E2C);
		final int cara = h >= 22 ? 20 : 16;
		TelaBase.figura(g, quem.especie(), x + 3, y + (h - cara) / 2, cara, dorme ? 0xFF6A5A50 : -1);
		if (w < cara + 30) // só a cara cabe: a barrinha vai embaixo dela
			TelaBase.barra(g, x + 3, y + h - 2, w - 4, 2, vigor / 100.0, corDoVigor(vigor));
		else {
			final int tx = x + 3 + cara + 3, tw = x + w - 3 - tx, ty = y + (h - 17) / 2;
			g.drawString(font, curto(font, Apelidos.chamado(quem), tw), tx, ty + 1, dorme ? Terreiro.SUAVE : primeiro ? Terreiro.DOURADO : Terreiro.TEXTO, true);
			final String n = String.valueOf(quem.individuo().nivel());
			g.drawString(font, n, tx, ty + 9, Terreiro.TEXTO, true);
			final int bx = tx + 20, bw = x + w - 3 - bx;
			TelaBase.barra(g, bx, ty + 10, bw, 3, vigor / 100.0, corDoVigor(vigor));
			TelaBase.barra(g, bx, ty + 14, bw, 1, xp(quem), 0xFF6FB8FF);
		}
		if (dorme) {
			final String z = Textos.s("time.zzz");
			g.drawString(font, z, x + 3 + cara - font.width(z) + 1, y + (eu.tickCount / 12 % 2 == 0 ? 0 : 1), 0xFFBFD8FF, true);
		}
	}

	/** Lugar sem ninguém: só a sombra, para se ver que ainda cabe gente. */
	private static void vazia(GuiGraphics g, int x, int y, int h) {
		g.fill(x, y, x + 20, y + h, 0x5024140A);
		g.fill(x, y, x + 2, y + h, 0x607A4E2C);
	}

	static int corDoVigor(int vigor) {
		return vigor > 50 ? 0xFF5FCB4A : vigor > 25 ? 0xFFE8B030 : 0xFFE0503A;
	}

	/** Quanto do nível ele já andou, de 0 a 1. */
	static double xp(Guardado g) {
		final var d = DadosGaletocraft.get();
		final long ini = d.xpTotal(g.individuo().nivel()), fim = d.xpTotal(g.individuo().nivel() + 1);
		return fim <= ini ? 1 : (g.individuo().xp() - ini) / (double) (fim - ini);
	}

	/** O texto cortado na largura, sem reticências: num nome, a letra que falta não faz falta. */
	private static String curto(Font font, String t, int w) {
		return font.width(t) <= w ? t : font.plainSubstrByWidth(t, w);
	}

	/** Onde o time está agora, {x, y, largura, altura}; null = não está na tela. */
	public static int @Nullable [] testeLugar() {
		return lugar == null ? null : lugar.clone();
	}
}
