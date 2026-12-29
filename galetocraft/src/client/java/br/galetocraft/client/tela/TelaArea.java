package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.obra.Demarcar;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.area.AreaNaTela;
import br.galetocraft.trabalho.area.Faina;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FormattedCharSequence;

/**
 * O que se vai fazer com esta estaca: quatro desenhos grandes, e em cada um as caras de quem do time sabe aquilo. Escolhido, a tela
 * fecha e se aponta a área no próprio mundo ({@link Demarcar}).
 */
public final class TelaArea extends TelaBase {
	private static final int CARTA_L = 84, CARTA_A = 100, VAO = 6, MARGEM = 14, LARGURA = 4 * CARTA_L + 3 * VAO + 2 * MARGEM, ALTURA = 150;
	private static final int DESENHO = 48, CARA = 16;

	private final BlockPos estaca;
	private Faina lendo = Faina.CAVAR;

	public TelaArea(BlockPos estaca) {
		super(Textos.t("area.titulo"));
		this.estaca = estaca;
	}

	public static void registrar() {
		ClientPlayNetworking.registerGlobalReceiver(AreaNaTela.Escolher.TIPO, (p, ctx) -> ctx.client().setScreen(new TelaArea(p.estaca())));
	}

	/** O mundo continua à vista: é nele que se vai marcar. */
	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float tick) {}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = (width - LARGURA) / 2, y = (height - ALTURA) / 2 + 6;
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERDE);
		final EquipeTreinador eq = minecraft.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA);
		for (Faina f : Faina.values())
			carta(g, f, eq.equipe(), x + MARGEM + f.ordinal() * (CARTA_L + VAO), y + 17, mx, my);
		final List<FormattedCharSequence> frase = font.split(lendo.frase(), LARGURA - 2 * MARGEM);
		for (int i = 0; i < Math.min(2, frase.size()); i++)
			g.drawCenteredString(font, frase.get(i), x + LARGURA / 2, y + 17 + CARTA_A + (frase.size() == 1 ? 12 : 7) + 10 * i, Terreiro.TEXTO);
		toque.contorno(g);
	}

	private void carta(GuiGraphics g, Faina f, List<Guardado> time, int x, int y, int mx, int my) {
		final boolean acesa = toque.por("area." + f.id(), x, y, CARTA_L, CARTA_A, mx, my, () -> escolher(f));
		if (acesa)
			lendo = f;
		Terreiro.placa(g, x, y, CARTA_L, CARTA_A, acesa, true);
		g.fill(x + 3, y + 3, x + CARTA_L - 3, y + 6, f.cor());
		g.blitSprite(RenderPipelines.GUI_TEXTURED, f.talento().desenho(), x + (CARTA_L - DESENHO) / 2, y + 10, DESENHO, DESENHO);
		g.drawCenteredString(font, f.nome(), x + CARTA_L / 2, y + 63, acesa ? Terreiro.TEXTO_SOBRE : Terreiro.DOURADO);
		// quem do time dá conta disto; sem ninguém, o vulto de um galeto
		final List<Guardado> sabem = time.stream().filter(d -> Talentos.nivel(d, f.talento()) > 0).limit(4).toList();
		final int w = Math.max(1, sabem.size()) * (CARA + 1) - 1;
		int cx = x + (CARTA_L - w) / 2;
		if (sabem.isEmpty())
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Terreiro.sprite("corpo_contorno"), cx, y + 77, CARA, CARA, 0x70FFF4E0);
		for (Guardado d : sabem) {
			figura(g, d.especie(), cx, y + 77, CARA, -1);
			cx += CARA + 1;
		}
	}

	private void escolher(Faina f) {
		minecraft.setScreen(null);
		Demarcar.comecar(estaca, f);
	}
}
