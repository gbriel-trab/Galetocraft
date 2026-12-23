package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.FormattedCharSequence;

/**
 * O convite da estreia (ideia 1): um aviso pequeno no alto da tela, com o atrevido à vista no mundo, e duas respostas. Fechar
 * com Esc é responder depois: os três ficam por ali, e tocar neles ou apertar a tecla de lançar traz o desafio de volta.
 */
public class TelaConvite extends TelaBase {
	private static final int LARGURA = 228, ALTURA = 66, BOTAO_A = 18;

	/** Convite que chegou com outra tela aberta: espera ela fechar. */
	private static String esperando;

	private final Especie especie;
	private boolean respondeu;

	private TelaConvite(String especie) {
		super(Textos.t("estreia.titulo"));
		this.especie = DadosGaletocraft.get().especie(especie);
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Estreia.Convite.TIPO, (c, ctx) -> {
			esperando = c.aberto() ? c.especie() : null;
			if (!c.aberto() && ctx.client().screen instanceof TelaConvite t) {
				t.respondeu = true;
				ctx.client().setScreen(null);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (esperando == null || mc.screen != null || mc.player == null || !mc.player.isAlive())
				return;
			final String quem = esperando;
			esperando = null;
			if (DadosGaletocraft.get().especie(quem) != null)
				mc.setScreen(new TelaConvite(quem));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, mc) -> esperando = null);
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return 18;
	}

	private int botaoX(int i) {
		return x0() + 8 + i * (larguraBotao() + 6);
	}

	private static int larguraBotao() {
		return (LARGURA - 22) / 2;
	}

	/** O meio de um botão, {x, y}: 0 = Aceitar, 1 = Já sei jogar (os testes clicam ali). */
	public double[] centro(int i) {
		return new double[] { botaoX(i) + larguraBotao() / 2.0, y0() + ALTURA - 8 - BOTAO_A / 2.0 };
	}

	private int botao(double mx, double my) {
		for (int i = 0; i < 2; i++)
			if (mx >= botaoX(i) && mx < botaoX(i) + larguraBotao() && my >= y0() + ALTURA - 8 - BOTAO_A && my < y0() + ALTURA - 8)
				return i;
		return -1;
	}

	/** O mundo continua à vista: é lá que está quem desafia. */
	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		final int x = x0(), y = y0();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		figura(g, especie.id(), x + 9, y + 11, 24, -1);
		final List<FormattedCharSequence> fala = font.split(Textos.t("estreia.desafio", especie.nome()), LARGURA - 48);
		int yl = y + (fala.size() == 1 ? 18 : 13);
		for (FormattedCharSequence l : fala) {
			g.drawString(font, l, x + 40, yl, Terreiro.TEXTO, true);
			yl += 10;
		}
		final int sobre = botao(mx, my);
		Terreiro.botao(g, font, botaoX(0), y + ALTURA - 8 - BOTAO_A, larguraBotao(), BOTAO_A, Textos.s("estreia.aceitar"), sobre == 0, true);
		Terreiro.botao(g, font, botaoX(1), y + ALTURA - 8 - BOTAO_A, larguraBotao(), BOTAO_A, Textos.s("estreia.ja_sei"), sobre == 1, true);
		g.fill(botaoX(0) + 2, y + ALTURA - 10, botaoX(0) + larguraBotao() - 2, y + ALTURA - 8, Terreiro.DOURADO);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent evento, boolean duplo) {
		final int b = botao(evento.x(), evento.y());
		if (b < 0)
			return super.mouseClicked(evento, duplo);
		responder(b == 0);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent evento) {
		if (evento.key() == 257 || evento.key() == 335) { // Enter
			responder(true);
			return true;
		}
		return super.keyPressed(evento);
	}

	private void responder(boolean aceita) {
		respondeu = true;
		ClientPlayNetworking.send(new Estreia.Resposta(aceita));
		if (!aceita)
			TelaRinha.lembrarBoasVindas();
		onClose();
	}

	@Override
	public void removed() {
		super.removed();
		final Minecraft mc = Minecraft.getInstance();
		if (!respondeu && mc.player != null)
			mc.player.displayClientMessage(Textos.t("estreia.depois", br.galetocraft.client.GaletocraftClient.TECLA_LANCAR.getTranslatedKeyMessage()), true);
	}
}
