package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.client.AoSair;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.FormattedCharSequence;

/**
 * O convite da estreia (ideia 1): um aviso pequeno no alto da tela, com o atrevido à vista no mundo, e duas respostas. Fechar
 * com Esc é responder depois: os três ficam por ali, e tocar neles ou apertar a tecla de lançar traz o desafio de volta.
 */
public class TelaConvite extends TelaBase {
	private static final int LARGURA = 228, ALTURA = 66, BOTAO_A = 18;

	/** Convite que espera a hora de abrir ({@link Sossego}). */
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
			if (esperando == null || !Sossego.agora())
				return;
			final String quem = esperando;
			esperando = null;
			if (DadosGaletocraft.get().especie(quem) != null)
				mc.setScreen(new TelaConvite(quem));
		});
		AoSair.registrar(() -> esperando = null);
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

	/** O mundo continua à vista: é lá que está quem desafia. */
	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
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
		botao(g, "aceitar", botaoX(0), y + ALTURA - 8 - BOTAO_A, larguraBotao(), BOTAO_A, Textos.s("estreia.aceitar"), true, mx, my, () -> responder(true));
		botao(g, "ja_sei", botaoX(1), y + ALTURA - 8 - BOTAO_A, larguraBotao(), BOTAO_A, Textos.s("estreia.ja_sei"), true, mx, my, () -> responder(false));
		g.fill(botaoX(0) + 2, y + ALTURA - 10, botaoX(0) + larguraBotao() - 2, y + ALTURA - 8, Terreiro.DOURADO);
		toque.contorno(g);
	}

	/** Sem ninguém escolhido pelo teclado, o Enter aceita. */
	@Override
	public boolean keyPressed(KeyEvent evento) {
		if (super.keyPressed(evento))
			return true;
		if (evento.isConfirmation())
			responder(true);
		return evento.isConfirmation();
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
		if (!respondeu && mc.player != null) {
			esperando = null;
			ClientPlayNetworking.send(new Estreia.Depois());
			mc.player.displayClientMessage(Textos.t("estreia.depois", br.galetocraft.client.GaletocraftClient.TECLA_LANCAR.getTranslatedKeyMessage()), true);
		}
	}
}
