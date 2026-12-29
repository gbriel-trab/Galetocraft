package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.banda.Bandinha;
import br.galetocraft.client.obra.Demarcar;
import br.galetocraft.client.obra.Encaixar;
import br.galetocraft.client.obra.Miniatura;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.area.Area;
import br.galetocraft.trabalho.area.AreaNaTela;
import br.galetocraft.trabalho.area.Faina;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.obra.Livro;
import br.galetocraft.trabalho.obra.Material;
import br.galetocraft.trabalho.obra.Medicao;
import br.galetocraft.trabalho.obra.Plantas;
import br.galetocraft.trabalho.obra.Vistoria;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A obra na tela enquanto se joga: com uma casa por encaixar, o nome dela, o que cada tecla faz e por que não dá para construir ali; com a
 * prancheta na mão e uma casa de vila na mira, como copiar a planta; o aviso de planta nova; e, marcando uma área, o tamanho dela.
 */
public final class EncaixeNaTela {
	private static final int DO_PE = 62, MOUSE_L = 9, FOLGA = 8;

	private EncaixeNaTela() {}

	public static void registrar() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, GaletocraftMod.id("encaixe"), EncaixeNaTela::encaixe);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, GaletocraftMod.id("demarcar"), EncaixeNaTela::demarcar);
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, GaletocraftMod.id("casa_na_mira"), EncaixeNaTela::mira);
	}

	private static boolean aparece(Minecraft mc) {
		return mc.player != null && !mc.options.hideGui && mc.screen == null && !mc.player.isSpectator() && !Bandinha.naRinha();
	}

	/** Um mouse, com o botão direito aceso ou, se é para rodar, com a rodinha. */
	private static void mouse(GuiGraphics g, int x, int y, boolean roda) {
		g.fill(x + 1, y, x + 8, y + 13, 0xFF24140A);
		g.fill(x, y + 1, x + MOUSE_L, y + 12, 0xFF24140A);
		g.fill(x + 1, y + 1, x + 8, y + 12, 0xFFFFF0D8);
		g.fill(x + 4, y + 1, x + 5, y + 5, 0xFF24140A);
		g.fill(x + 1, y + 5, x + 8, y + 6, 0xFF24140A);
		if (roda)
			g.fill(x + 3, y + 1, x + 6, y + 7, 0xFFE07A2A);
		else
			g.fill(x + 5, y + 1, x + 8, y + 5, 0xFFE07A2A);
	}

	/** Uma ação: as teclas dela e o que ela faz. Com {@code g} null só mede. */
	private static int acao(@Nullable GuiGraphics g, Font font, @Nullable String tecla, boolean mouse, String faz, int x, int y) {
		return acao(g, font, tecla, mouse, false, faz, x, y);
	}

	private static int acao(@Nullable GuiGraphics g, Font font, @Nullable String tecla, boolean mouse, boolean roda, String faz, int x, int y) {
		int ate = x;
		if (tecla != null) {
			final int w = font.width(tecla) + 5;
			if (g != null)
				AjudaNaTela.tecla(g, font, tecla, ate, y, w);
			ate += w + 2;
		}
		if (mouse) {
			if (g != null)
				mouse(g, ate, y, roda);
			ate += MOUSE_L + 2;
		}
		if (g != null)
			g.drawString(font, faz, ate + 1, y + 3, Terreiro.TEXTO, true);
		return ate + 1 + font.width(faz) - x;
	}

	private static void encaixe(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (!Encaixar.encaixando() || !aparece(mc))
			return;
		final Font font = mc.font;
		final String nome = Plantas.nome(Encaixar.planta()).getString(), girar = GaletocraftClient.TECLA_LANCAR.getTranslatedKeyMessage().getString(), shift = Textos.s("obra.tecla.shift");
		final String[] faz = { Textos.s("obra.girar"), Textos.s("obra.construir"), Textos.s("obra.cancelar") };
		final int a = acao(null, font, girar, false, faz[0], 0, 0), b = acao(null, font, null, true, faz[1], 0, 0), c = acao(null, font, shift, true, faz[2], 0, 0);
		final int w = Math.max(font.width(nome) + 20, a + b + c + FOLGA * 4), h = 34, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - DO_PE - h;
		AjudaNaTela.placa(g, x, y, w, h);
		g.drawCenteredString(font, nome, x + w / 2, y + 4, Terreiro.DOURADO);
		int ax = x + (w - a - b - c - FOLGA * 2) / 2;
		acao(g, font, girar, false, faz[0], ax, y + 16);
		acao(g, font, null, true, faz[1], ax += a + FOLGA, y + 16);
		acao(g, font, shift, true, faz[2], ax + b + FOLGA, y + 16);

		// por que não dá, ou o que o chão torto vai pedir a mais
		final Vistoria.Nao nao = Encaixar.problema();
		if (nao != null)
			faixa(g, font, nao.frase().getString(), 0xE09E2A22, y - 17);
		else if (Encaixar.alicerce() > 0)
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Material.PEDRA.desenho(), faixa(g, font, "    " + Textos.s("obra.alicerce", Encaixar.alicerce()), 0xC05A3A22, y - 17) + 4, y - 18, 16, 16);
	}

	/** Marcando uma área: o que se vai fazer nela, o tamanho, e o que cada tecla faz. */
	private static void demarcar(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		final Area a = Demarcar.area();
		if (a == null || !aparece(mc))
			return;
		final Font font = mc.font;
		final Faina f = a.faina();
		final String nome = f.nome().getString(), tamanho = AreaNaTela.tamanho(a).getString(), shift = Textos.s("obra.tecla.shift");
		final String medida = f.acaba() ? Textos.s("area.medida." + f.id() + (a.medida() == 0 ? ".zero" : ""), a.medida()) : "", marcar = Textos.s("area.marcar"), desistir = Textos.s("obra.cancelar");
		final int m = f.acaba() ? acao(null, font, null, true, true, medida, 0, 0) + FOLGA : 0, b = acao(null, font, null, true, marcar, 0, 0), c = acao(null, font, shift, true, desistir, 0, 0);
		final int titulo = 20 + font.width(nome) + FOLGA + font.width(tamanho);
		final int w = Math.max(titulo + 20, m + b + c + FOLGA * 3), h = 40, x = (g.guiWidth() - w) / 2, y = 8; // no alto: embaixo está o chão que se marca
		AjudaNaTela.placa(g, x, y, w, h);
		g.fill(x + 1, y + 1, x + w - 1, y + 3, f.cor());
		final int tx = x + (w - titulo) / 2;
		Oficios.desenho(g, f.talento(), tx, y + 4);
		g.drawString(font, nome, tx + 20, y + 9, Terreiro.DOURADO, true);
		g.drawString(font, tamanho, tx + 20 + font.width(nome) + FOLGA, y + 9, Terreiro.TEXTO, true);
		int ax = x + (w - m - b - c - FOLGA) / 2;
		if (m > 0)
			acao(g, font, null, true, true, medida, ax, y + 23);
		acao(g, font, null, true, marcar, ax += m, y + 23);
		acao(g, font, shift, true, desistir, ax + b + FOLGA, y + 23);
		if (f == Faina.CONSTRUIR) // quantos blocos isto vai pedir, para juntar antes
			g.renderItem(new ItemStack(Items.COBBLESTONE), faixa(g, font, "    " + Textos.s("area.precisa", a.blocos()), 0xC05A3A22, y + h + 3) + 3, y + h + 2);
	}

	/** Uma frase numa faixa de cor, no meio da tela. Devolve onde a faixa começa. */
	private static int faixa(GuiGraphics g, Font font, String frase, int cor, int y) {
		final int w = font.width(frase) + 12, x = (g.guiWidth() - w) / 2;
		g.fill(x, y, x + w, y + 14, cor);
		g.drawString(font, frase, x + 6, y + 3, Terreiro.TEXTO, true);
		return x;
	}

	/** Com a prancheta na mão e uma casa de vila na mira: que casa é, e como copiar a planta dela. */
	private static void mira(GuiGraphics g, DeltaTracker tempo) {
		final Minecraft mc = Minecraft.getInstance();
		if (!aparece(mc) || Encaixar.encaixando() || Demarcar.demarcando() || !mc.player.isHolding(PostosDaBase.PRANCHETA.asItem()))
			return;
		final Medicao.Mira m = Medicao.mira(mc.player);
		if (m.caixa().isEmpty())
			return;
		final Font font = mc.font;
		final String nome = Plantas.nome(m.planta()).getString(), shift = Textos.s("obra.tecla.shift"), faz = Textos.s(m.conhecida() ? "obra.ja_tem" : "obra.copiar");
		final int w = Math.max(font.width(nome), m.conhecida() ? font.width(faz) : acao(null, font, shift, true, faz, 0, 0)) + 12, x = (g.guiWidth() - w) / 2, y = g.guiHeight() / 2 + 14;
		AjudaNaTela.placa(g, x, y, w, 33);
		g.drawCenteredString(font, nome, x + w / 2, y + 4, Terreiro.DOURADO);
		if (m.conhecida())
			g.drawCenteredString(font, faz, x + w / 2, y + 18, Terreiro.SUAVE);
		else
			acao(g, font, shift, true, faz, x + 6, y + 16);
	}

	// ---------------------------------------------------------------- planta nova

	/** O servidor contou que entrou uma planta no livro. */
	public static void aprendeu(Minecraft mc, Livro.Aprendeu a) {
		mc.getToastManager().addToast(new PlantaNova(a));
	}

	/** Uma folha no canto da tela com a casa em miniatura. */
	private static final class PlantaNova implements Toast {
		private static final long DURA = 6000;
		private static final int CASA = 36, MARGEM = 6, ALTURA = 48;
		private final Livro.Aprendeu casa;
		private final List<String> linhas = new ArrayList<>();
		private Visibility visivel = Visibility.SHOW;

		private PlantaNova(Livro.Aprendeu casa) {
			this.casa = casa;
			linhas.add(Textos.s("plantas.nova"));
			linhas.add(Plantas.nome(casa.planta()).getString());
			linhas.add(Plantas.povo(Plantas.folha(casa.planta()).povo()).getString());
		}

		@Override
		public Visibility getWantedVisibility() {
			return visivel;
		}

		@Override
		public void update(ToastManager avisos, long tempo) {
			visivel = tempo >= DURA * avisos.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
		}

		@Override
		public int width() {
			return MARGEM * 3 + CASA + linhas.stream().mapToInt(Minecraft.getInstance().font::width).max().orElse(0);
		}

		@Override
		public int height() {
			return ALTURA;
		}

		@Override
		public void render(GuiGraphics g, Font font, long tempo) {
			g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("papel"), 0, 0, width(), ALTURA);
			Miniatura.desenhar(g, casa.planta(), casa.variante(), MARGEM, (ALTURA - CASA) / 2, CASA, -1);
			for (int i = 0; i < linhas.size(); i++)
				g.drawString(font, linhas.get(i), MARGEM * 2 + CASA, 8 + i * 12, i == 0 ? LivroAntigo.TINTA_VERMELHA : i == 1 ? LivroAntigo.TINTA : LivroAntigo.TINTA_SUAVE, false);
		}
	}
}
