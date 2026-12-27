package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.rasgado.Rasgado;
import br.galetocraft.rasgado.RasgadoRegras;
import br.galetocraft.rasgado.RasgadoRegras.Tesouro;
import br.galetocraft.registro.EnfeitesDoMapa;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** O que havia no baú do mapa rasgado: o enfeite que veio de longe, o bilhete de quem o enterrou e, na primeira vez, um desenho de estandarte. */
public final class TelaAchado extends TelaBase {
	private static final int CARTA_A = 142, LADO = 108, BILHETE = 144, VAO = 8, MARGEM = 14, ALTURA = 214;

	private final Tesouro t;
	private final boolean novo;
	private final long abriu = System.currentTimeMillis();

	public TelaAchado(int qual, boolean novo) {
		super(Textos.t("rasgado.bau.titulo"));
		t = RasgadoRegras.N.tesouros().get(Math.clamp(qual, 0, RasgadoRegras.N.tesouros().size() - 1));
		this.novo = novo;
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(Rasgado.Achou.TIPO, (a, ctx) -> {
			if (ctx.client().screen == null)
				ctx.client().setScreen(new TelaAchado(a.tesouro(), a.novo()));
		});
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), largura = 2 * MARGEM + LADO + VAO + BILHETE + (novo ? VAO + LADO : 0);
		final int x = (width - largura) / 2, y = (height - ALTURA) / 2 + 5;
		final List<FormattedCharSequence> dica = new ArrayList<>();
		Terreiro.tabua(g, x, y, largura, ALTURA, false);
		enfeite(g, x + MARGEM, y + 20, mx, my, dica);
		bilhete(g, x + MARGEM + LADO + VAO, y + 20);
		if (novo)
			estandarte(g, x + MARGEM + LADO + VAO + BILHETE + VAO, y + 20, mx, my, dica);
		botao(g, "guardar", x + largura / 2 - 60, y + ALTURA - 34, 120, 20, Textos.s("rasgado.bau.guardar"), true, mx, my, this::onClose);
		Terreiro.faixaTitulo(g, font, x + largura / 2, y - 8, title.getString(), Terreiro.PANO_VERMELHO);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	private boolean carta(GuiGraphics g, String nome, int x, int y, int mx, int my) {
		final boolean sobre = toque.ler(nome, x, y, LADO, CARTA_A, mx, my);
		g.fill(x, y, x + LADO, y + CARTA_A, sobre ? 0x80563721 : 0x66140A04);
		g.renderOutline(x, y, LADO, CARTA_A, sobre ? Terreiro.DOURADO : COR_BORDA_FRACA);
		return sobre;
	}

	private void nomes(GuiGraphics g, Component nome, Component embaixo, int x, int y) {
		int ly = y;
		for (FormattedCharSequence l : font.split(nome, LADO - 10).stream().limit(2).toList()) {
			g.drawString(font, l, x + (LADO - font.width(l)) / 2, ly, Terreiro.DOURADO, true);
			ly += 10;
		}
		ly += 2;
		for (FormattedCharSequence l : font.split(embaixo, (int) ((LADO - 10) / 0.75f)).stream().limit(3).toList()) {
			g.pose().pushMatrix();
			g.pose().translate(x + (LADO - font.width(l) * 0.75f) / 2, ly).scale(0.75f, 0.75f);
			g.drawString(font, l, 0, 0, Terreiro.SUAVE, true);
			g.pose().popMatrix();
			ly += 8;
		}
	}

	/** Ele sai do baú: sobe e cresce, e depois só balança. */
	private void enfeite(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		final ItemStack coisa = new ItemStack(EnfeitesDoMapa.de(t.id()));
		if (carta(g, "enfeite", x, y, mx, my))
			getTooltipFromItem(minecraft, coisa).forEach(l -> dica.addAll(font.split(l, 200)));
		final float s = Math.min(1, (System.currentTimeMillis() - abriu) / 450f), k = 4.6f * (1 - (1 - s) * (1 - s) * (1 - s));
		g.pose().pushMatrix();
		g.pose().translate(x + LADO / 2f - 8 * k, y + 50 + 30 * (1 - s) - 8 * k + 1.5f * Mth.sin((System.currentTimeMillis() - abriu) % 6283 / 500f)).scale(k, k);
		g.renderItem(coisa, 0, 0);
		g.pose().popMatrix();
		nomes(g, coisa.getHoverName(), Textos.t("rasgado.bau.de." + t.id()), x, y + 96);
	}

	/** Um papel de carta, escrito com o pé. */
	private void bilhete(GuiGraphics g, int x, int y) {
		g.fill(x - 1, y - 1, x + BILHETE + 1, y + CARTA_A + 1, 0xFF1D0F08);
		g.fill(x, y, x + BILHETE, y + CARTA_A, LivroAntigo.PERGAMINHO);
		LivroAntigo.prancha(g, x + 3, y + 3, BILHETE - 6, CARTA_A - 6, LivroAntigo.SEPIA);
		int ly = y + 16;
		for (FormattedCharSequence l : font.split(Textos.t("rasgado.bilhete." + t.id()), BILHETE - 26).stream().limit(7).toList()) {
			g.drawString(font, l, x + 13, ly, LivroAntigo.TINTA, false);
			ly += 11;
		}
		final String quem = DadosGaletocraft.get().especie(t.galeto()).nome();
		figura(g, t.galeto(), x + BILHETE - 48, y + CARTA_A - 47, 38, 0xFFFFFFFF);
		g.drawString(font, "— " + quem, x + BILHETE - 54 - font.width("— " + quem), y + CARTA_A - 24, LivroAntigo.TINTA_VERMELHA, false);
	}

	private void estandarte(GuiGraphics g, int x, int y, int mx, int my, List<FormattedCharSequence> dica) {
		if (carta(g, "estandarte", x, y, mx, my))
			dica.addAll(font.split(Textos.t("rasgado.bau.estandarte.dica"), 190));
		g.fill(x + LADO / 2 - 36, y + 12, x + LADO / 2 + 36, y + 84, 0xFF8E2B22);
		g.renderOutline(x + LADO / 2 - 36, y + 12, 72, 72, 0xFFC98A1E);
		g.pose().pushMatrix();
		g.pose().translate(x + LADO / 2f - 32, y + 16).scale(2, 2);
		g.blit(RenderPipelines.GUI_TEXTURED, GaletocraftMod.id("textures/item/estandarte/" + t.trofeu() + ".png"), 0, 0, 0, 0, 32, 32, 32, 32, 32, 32, -1);
		g.pose().popMatrix();
		nomes(g, Textos.t("estandarte.desenho." + t.trofeu()), Textos.t("rasgado.bau.estandarte"), x, y + 96);
	}
}
