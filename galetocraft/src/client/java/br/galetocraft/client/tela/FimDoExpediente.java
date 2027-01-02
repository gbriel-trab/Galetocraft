package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.Expediente;
import br.galetocraft.trabalho.base.Expediente.Cartao;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Anoiteceu: o cartão com a cara do galeto do dia, a estrela que cai em cima dela e o que a turma fez, em desenho e número. */
final class FimDoExpediente implements Toast {
	private static final long DURA = 9000;
	private static final int FIGURA = 34, MARGEM = 7, ALTURA = 58, VAO = 5;
	/** Quantos trabalhos cabem; e em quanto tempo a estrela cai e cada número conta até o dele (milésimos de segundo). */
	private static final int CABEM = 5, CAI = 450, CONTA = 700, ENTRE = 180;
	private static final Identifier ESTRELA = GaletocraftMod.id("trabalho/do_dia");
	private static final List<FimDoExpediente> CHEGARAM = new ArrayList<>();

	private final Cartao cartao;
	private final Component titulo = Textos.t("expediente.titulo"), premio;
	private final List<Expediente.Fez> fez;
	private Visibility visivel = Visibility.SHOW;

	private FimDoExpediente(Cartao c) {
		this.cartao = c;
		this.premio = Textos.t("expediente.do_dia", c.nome(), c.pressa());
		this.fez = c.fez().stream().filter(f -> Talento.de(f.talento()) != null).limit(CABEM).toList();
	}

	static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Cartao.TIPO, (c, ctx) -> CHEGARAM.add(new FimDoExpediente(c)));
	}

	static void mostrar(Minecraft mc) {
		if (CHEGARAM.isEmpty() || mc.player == null || mc.screen instanceof TelaRinha)
			return;
		CHEGARAM.forEach(mc.getToastManager()::addToast);
		CHEGARAM.clear();
	}

	static void esquecer() {
		CHEGARAM.clear();
	}

	@Override
	public Visibility getWantedVisibility() {
		return visivel;
	}

	@Override
	public void update(ToastManager avisos, long tempo) {
		visivel = tempo >= DURA * avisos.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
	}

	private static int largura(Font font, Expediente.Fez f) {
		return Oficios.DESENHO + 2 + font.width(Integer.toString(f.quantos())) + VAO;
	}

	@Override
	public int width() {
		final Font font = Minecraft.getInstance().font;
		return MARGEM * 3 + FIGURA + Math.max(Math.max(font.width(titulo), font.width(premio)), fez.stream().mapToInt(f -> largura(font, f)).sum() - VAO);
	}

	@Override
	public int height() {
		return ALTURA;
	}

	@Override
	public void render(GuiGraphics g, Font font, long tempo) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("papel"), 0, 0, width(), ALTURA);
		TelaBase.figura(g, cartao.especie(), MARGEM, (ALTURA - FIGURA) / 2 + 2, FIGURA, -1);
		final float f = Mth.clamp((tempo - 500) / (float) CAI, 0, 1);
		if (f > 0) {
			final float salta = f < 1 ? 1 + 1.6f * (1 - f) * (1 - f) : 1;
			g.pose().pushMatrix();
			g.pose().translate(MARGEM + 6, (ALTURA - FIGURA) / 2f + 5);
			g.pose().rotate((1 - f) * 2.5f);
			g.pose().scale(salta, salta);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, ESTRELA, -8, -8, 16, 16);
			g.pose().popMatrix();
		}
		int x = MARGEM * 2 + FIGURA;
		g.drawString(font, titulo, x, 7, LivroAntigo.TINTA_VERMELHA, false);
		g.drawString(font, premio, x, 19, LivroAntigo.TINTA, false);
		for (int i = 0; i < fez.size(); i++) {
			final Expediente.Fez e = fez.get(i);
			final float conta = Mth.clamp((tempo - 700 - i * ENTRE) / (float) CONTA, 0, 1);
			Oficios.desenho(g, Talento.de(e.talento()), x, 33);
			g.drawString(font, Integer.toString(Math.round(e.quantos() * (1 - (1 - conta) * (1 - conta)))), x + Oficios.DESENHO + 2, 38, LivroAntigo.TINTA, false);
			x += largura(font, e);
		}
	}
}
