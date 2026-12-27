package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.CapturaPena;
import br.galetocraft.chefe.CasaDaMata;
import br.galetocraft.chefe.CasaRegras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** A casa que não estava ali ontem quer saber para onde vai. São dois quadros: a mata, de onde ela vem junto, e a vila, onde ela vai morar. */
public class TelaCasa extends TelaBase {
	private static final int LARGURA = 296, ALTURA = 154, QUADRO_L = 128, QUADRO_A = 100, BOTAO_A = 20;
	private static final double LONGE = 13;
	/** Os dois fundos, lado a lado ({@code ferramentas/gerar_casa.py}). */
	private static final Identifier FUNDOS = GaletocraftMod.id("textures/gui/casa/escolha.png");

	private final CasaDaMata.Abrir a;

	public TelaCasa(CasaDaMata.Abrir a) {
		super(Textos.t("casa.tela.titulo"));
		this.a = a;
	}

	@Override
	public void tick() {
		if (minecraft == null || minecraft.player == null || minecraft.level == null || !(minecraft.level.getEntity(a.entidade()) instanceof GaloEntity g) || g.isRemoved()
				|| g.distanceTo(minecraft.player) > LONGE)
			onClose();
	}

	private void responder(boolean vem) {
		ClientPlayNetworking.send(new CasaDaMata.Responder(a.entidade(), vem));
		onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 4;
		final List<String> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		final boolean pena = minecraft != null && minecraft.player != null && CapturaPena.temPena(minecraft.player);
		final Optional<String> vila = a.vila().map(Component::getString);
		quadro(g, "vem", x + 14, y + 16, 0, pena, true, Textos.s(pena ? "casa.tela.vem.dica" : "casa.tela.vem.sem_pena", a.nivel()), mx, my, dica);
		quadro(g, "vila", x + LARGURA - 14 - QUADRO_L, y + 16, QUADRO_L, vila.isPresent(), false,
				vila.isPresent() ? Textos.s("casa.tela.vila.dica", vila.get()) : Textos.s("casa.tela.vila.nenhuma"), mx, my, dica);
		toque.contorno(g);
		if (!dica.isEmpty()) {
			final List<FormattedCharSequence> l = new ArrayList<>();
			dica.forEach(d -> l.addAll(font.split(Component.literal(d), 190)));
			Terreiro.dica(g, font, l, mx, my);
		}
	}

	/** Um quadro com a casa viva na frente do fundo pintado, e o botão dele embaixo: clicar em qualquer um dos dois serve. */
	private void quadro(GuiGraphics g, String qual, int x, int y, int u, boolean pode, boolean vem, String explica, int mx, int my, List<String> dica) {
		final int alto = QUADRO_A + 4 + BOTAO_A;
		final boolean sobre = pode ? toque.por(qual, x, y, QUADRO_L, alto, mx, my, () -> responder(vem)) : toque.ler(qual, x, y, QUADRO_L, alto, mx, my);
		g.fill(x - 2, y - 2, x + QUADRO_L + 2, y + QUADRO_A + 2, 0xFF1D0F08);
		g.blit(RenderPipelines.GUI_TEXTURED, FUNDOS, x, y, u, 0, QUADRO_L, QUADRO_A, 2 * QUADRO_L, QUADRO_A, pode ? -1 : 0xFF6A6A72);
		if (pode)
			modelo(g, CasaRegras.ESPECIE, x + 24, y + 22, x + QUADRO_L - 24, y + QUADRO_A - 2, mx, my);
		g.renderOutline(x - 1, y - 1, QUADRO_L + 2, QUADRO_A + 2, sobre && pode ? Terreiro.DOURADO : COR_BORDA_FRACA);
		Terreiro.placa(g, x, y + QUADRO_A + 4, QUADRO_L, BOTAO_A, sobre && pode, pode);
		final Component t = Textos.t("casa.tela." + qual);
		g.drawString(font, t, x + (QUADRO_L - font.width(t)) / 2, y + QUADRO_A + 4 + (BOTAO_A - 8) / 2, pode ? Terreiro.TEXTO : Terreiro.APAGADO, true);
		if (sobre)
			dica.add(explica);
	}
}
