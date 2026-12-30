package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import br.galetocraft.meta.Cartela;
import br.galetocraft.meta.Cartelas;
import br.galetocraft.meta.MetaDaCartela;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * O aviso de que uma meta da cartela ganhou o carimbo: uma folha no canto da tela, com o desenho, que vai embora sozinha. Se a
 * luta cumpriu várias, vem uma só com todos os desenhos.
 */
public final class AvisoDaCartela implements Toast {
	private static final long DURA = 5000;
	/** Com quantos carimbos a cartela se apresenta a quem nunca fechou uma. */
	private static final int PRIMEIROS = 3;
	private static final int DESENHO = 24, MARGEM = 6, TEXTO = 150;
	/** O que chegou e ainda não foi mostrado: na Rinha a tela dela é que manda, e o aviso espera. */
	private static final List<MetaDaCartela> CHEGARAM = new ArrayList<>();

	private final List<MetaDaCartela> metas;
	private final List<FormattedCharSequence> linhas;
	/** No primeiro carimbo da vida dele, onde fica a cartela; depois, nada. */
	private final List<FormattedCharSequence> onde;
	private final int largura;
	private Visibility visivel = Visibility.SHOW;

	private AvisoDaCartela(Font font, List<MetaDaCartela> metas, boolean primeiro) {
		this.metas = metas;
		this.linhas = metas.size() == 1 ? font.split(metas.getFirst().frase(), TEXTO) : List.of();
		this.onde = primeiro ? font.split(Textos.t("cartela.onde", Component.keybind("key.galetocraft.galetario")), TEXTO) : List.of();
		final int texto = Math.max(font.width(titulo()), Stream.concat(linhas.stream(), onde.stream()).mapToInt(font::width).max().orElse(0));
		this.largura = metas.size() == 1 ? MARGEM * 3 + DESENHO + texto : MARGEM * 2 + Math.max(texto, metas.size() * (DESENHO + 3) - 3);
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Cartelas.Carimbou.TIPO,
				(pacote, ctx) -> pacote.metas().stream().map(MetaDaCartela::de).filter(Objects::nonNull).forEach(CHEGARAM::add));
		ClientTickEvents.END_CLIENT_TICK.register(AvisoDaCartela::mostrar);
		br.galetocraft.client.AoSair.registrar(CHEGARAM::clear);
	}

	private static void mostrar(Minecraft mc) {
		if (CHEGARAM.isEmpty() || mc.player == null || mc.screen instanceof TelaRinha)
			return;
		final Cartela dele = Cartela.de(mc.player);
		// a cartela se apresenta quando já há o que ver nela: os primeiros carimbos chegam juntos, num aviso só
		if (dele.fechadas() == 0 && Integer.bitCount(dele.feitas()) < PRIMEIROS || GuiaNaTela.donoDoCanto())
			return;
		mc.getToastManager().addToast(new AvisoDaCartela(mc.font, List.copyOf(CHEGARAM), dele.fechadas() == 0 && Integer.bitCount(dele.feitas()) <= CHEGARAM.size()));
		CHEGARAM.clear();
	}

	private Component titulo() {
		return metas.size() == 1 ? Textos.t("cartela.carimbou") : Textos.t("cartela.carimbou.n", metas.size());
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
		return largura;
	}

	@Override
	public int height() {
		return (metas.size() == 1 ? Math.max(38, 9 * linhas.size() + 20) : 50) + 9 * onde.size();
	}

	@Override
	public void render(GuiGraphics g, Font font, long tempo) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, TelaCartela.sprite("papel"), 0, 0, width(), height());
		if (metas.size() == 1) {
			TelaCartela.desenho(g, metas.getFirst(), null, MARGEM, (height() - DESENHO) / 2, DESENHO);
			final int x = MARGEM * 2 + DESENHO;
			int y = linhas.size() + onde.size() > 1 ? 6 : 10;
			g.drawString(font, titulo(), x, y, LivroAntigo.TINTA_VERMELHA, false);
			for (FormattedCharSequence l : linhas)
				g.drawString(font, l, x, y += 9, LivroAntigo.TINTA, false);
			onde(g, font, x, y + 10);
			return;
		}
		g.drawString(font, titulo(), MARGEM, 6, LivroAntigo.TINTA_VERMELHA, false);
		for (int i = 0; i < metas.size(); i++)
			TelaCartela.desenho(g, metas.get(i), null, MARGEM + i * (DESENHO + 3), 18, DESENHO);
		onde(g, font, MARGEM, 45);
	}

	private void onde(GuiGraphics g, Font font, int x, int y) {
		for (FormattedCharSequence l : onde) {
			g.drawString(font, l, x, y, LivroAntigo.TINTA_SUAVE, false);
			y += 9;
		}
	}
}
