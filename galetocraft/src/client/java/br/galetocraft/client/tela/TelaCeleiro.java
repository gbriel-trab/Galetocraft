package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.evento.Trio;
import br.galetocraft.evento.TrioRegras;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.PovoEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** A conversa com quem cuida do celeiro: o que sumiu, o saco furado com o rastro que ele deixou, e a resposta. */
public class TelaCeleiro extends TelaBase {
	private static final int LARGURA = 268, ALTURA = 172, RETRATO_L = 88, RETRATO_A = 128, LADO = 108, LADO_L = 148, BALAO_A = 66, BOTAO_A = 18, SACO = 48;
	/** Longe disso a conversa acaba (o servidor aceita até 16 blocos). */
	private static final double LONGE = 14;
	private static final float ESCALA = 64;
	private static final int TINTA = 0xFF4A2A16;
	private static final Identifier BALAO = GaletocraftMod.id("loja/balao"), RABO = GaletocraftMod.id("loja/rabo"), DO_SACO = GaletocraftMod.id("textures/gui/trio/saco.png");

	private final Trio.Pedido pedido;

	public TelaCeleiro(Trio.Pedido pedido) {
		super(nome(pedido.entidade()));
		this.pedido = pedido;
	}

	private static Component nome(int entidade) {
		final PovoEntity p = pessoa(entidade);
		return p == null || p.getCustomName() == null ? Component.empty() : p.getCustomName();
	}

	private static @Nullable PovoEntity pessoa(int entidade) {
		final Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.getEntity(entidade) instanceof PovoEntity p && !p.isRemoved() ? p : null;
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	private void responder(boolean topa) {
		ClientPlayNetworking.send(new Trio.Responder(pedido.praca(), topa));
		onClose();
	}

	@Override
	public void tick() {
		final PovoEntity p = pessoa(pedido.entidade());
		if (p == null || minecraft.player == null || p.distanceTo(minecraft.player) > LONGE)
			onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0(), fundo = y + ALTURA - 10;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.plumagem(g, x + 12, y + 16, RETRATO_L, RETRATO_A, 0xFF7A4A1E);
		gente(g, pessoa(pedido.entidade()), x + 12, y + 16, RETRATO_L, RETRATO_A, ESCALA, mx, my, tick);
		g.renderOutline(x + 11, y + 15, RETRATO_L + 2, RETRATO_A + 2, COR_BORDA_FRACA);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERMELHO);
		dizer(g, Textos.t("trio.pedido", Trio.grao(pedido.estilo())), x + LADO, y + 16);
		saco(g, x + LADO + 6, y + 16 + BALAO_A + 3);
		botao(g, "vou", x + LADO + LADO_L - 76, fundo - 2 * BOTAO_A - 4, 76, BOTAO_A, Textos.s("trio.vou"), true, mx, my, () -> responder(true));
		botao(g, "hoje_nao", x + LADO + LADO_L - 76, fundo - BOTAO_A, 76, BOTAO_A, Textos.s("trio.nao"), true, mx, my, () -> responder(false));
		toque.contorno(g);
	}

	private void dizer(GuiGraphics g, Component fala, int x, int y) {
		g.blitSprite(RenderPipelines.GUI_TEXTURED, BALAO, x, y, LADO_L, BALAO_A);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, RABO, x - 8, y + 12, 9, 11);
		final List<FormattedCharSequence> linhas = font.split(fala, LADO_L - 14);
		int ly = y + (BALAO_A - linhas.size() * 10) / 2 + 1;
		for (FormattedCharSequence l : linhas) {
			g.drawString(font, l, x + 7, ly, TINTA, false);
			ly += 10;
		}
	}

	/** O saco e o grão que cai do furo, na cor do que aquela vila guarda: um pulinho de cada vez, para o lado de fora. */
	private void saco(GuiGraphics g, int x, int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, DO_SACO, x, y, 0, 0, SACO, SACO, 32, 32, 32, 32);
		final int cor = 0xFF000000 | TrioRegras.N.celeiros().get(pedido.estilo()).cor(), sombra = LivroAntigo.misturar(cor, 0xFF000000, 0.35);
		final int[][] chao = { { 40, 47 }, { 46, 49 }, { 51, 46 }, { 57, 49 }, { 60, 45 }, { 35, 50 } };
		for (int[] p : chao)
			graozinho(g, x + p[0], y + p[1], cor, sombra);
		final float t = System.currentTimeMillis() % 1100 / 1100f;
		graozinho(g, x + 31 + Math.round(16 * t), y + 39 + Math.round(-10 * t + 18 * t * t), cor, sombra);
	}

	private static void graozinho(GuiGraphics g, int x, int y, int cor, int sombra) {
		g.fill(x, y, x + 3, y + 2, cor);
		g.fill(x, y + 2, x + 3, y + 3, sombra);
	}
}
