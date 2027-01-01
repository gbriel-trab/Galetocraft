package br.galetocraft.client.tela;

import br.galetocraft.client.mapa.Marco;
import br.galetocraft.mapa.Notas;
import br.galetocraft.mapa.Notas.Nota;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import org.jspecify.annotations.Nullable;

/** Uma marca do mapa: o nome dela e um de oito desenhos. */
public class TelaNota extends TelaBase {
	private static final int LARGURA = 216, ALTURA = 112, MARGEM = 10, DESENHO = 24;

	private final @Nullable Screen anterior;
	private final Nota nota;
	private final boolean existe;
	private int desenho;
	private EditBox caixa;

	/**
	 * @param anterior para onde voltar; null = para o jogo
	 * @param existe   a marca já está no mapa: dá para apagar
	 */
	public TelaNota(@Nullable Screen anterior, Nota nota, boolean existe) {
		super(Textos.t(existe ? "mapa.nota.mudar" : "mapa.nota.nova"));
		this.anterior = anterior;
		this.nota = nota;
		this.existe = existe;
		desenho = nota.desenho();
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	@Override
	protected void init() {
		final boolean abriu = caixa == null;
		final String antes = abriu ? nota.nome() : caixa.getValue();
		caixa = new EditBox(font, x0() + MARGEM + 5, y0() + 29, LARGURA - 2 * MARGEM - 10, 10, Textos.t("mapa.nota.nome"));
		caixa.setBordered(false);
		caixa.setTextColor(Terreiro.TEXTO);
		caixa.setMaxLength(Notas.NOME);
		caixa.setValue(antes);
		if (abriu)
			caixa.setHighlightPos(0); // tudo escolhido: escrever já troca o nome do bioma
		addWidget(caixa);
		setInitialFocus(caixa);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float tick) {
		super.render(g, mx, my, tick);
		toque.comecar();
		final int x = x0() + MARGEM, y = y0(), l = LARGURA - 2 * MARGEM;
		Terreiro.tabua(g, x0(), y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x0() + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_VERDE);
		g.drawString(font, Textos.t("mapa.nota.nome"), x, y + 13, Terreiro.SUAVE, true);
		g.fill(x, y + 24, x + l, y + 42, 0xFF1A0E07);
		g.renderOutline(x, y + 24, l, 18, caixa.isFocused() ? Terreiro.DOURADO : Terreiro.APAGADO);
		toque.por("nome", x, y + 24, l, 18, mx, my, () -> setFocused(caixa));
		caixa.render(g, mx, my, tick);
		for (int i = 0; i < Notas.DESENHOS; i++) {
			final int k = i, dx = x + i * (l - DESENHO) / (Notas.DESENHOS - 1), dy = y + 50;
			final boolean sobre = toque.por("desenho." + i, dx, dy, DESENHO, DESENHO, mx, my, () -> desenho = k);
			Terreiro.placa(g, dx, dy, DESENHO, DESENHO, sobre || desenho == i, true);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, Marco.desenhoDaNota(i), dx + 4, dy + 4, 15, 15);
			if (desenho == i)
				g.fill(dx + 4, dy + DESENHO, dx + DESENHO - 4, dy + DESENHO + 2, Terreiro.DOURADO);
		}
		final int meia = (l - 4) / 2, by = y + ALTURA - 28;
		botao(g, "guardar", x, by, meia, mx, my, this::guardar);
		botao(g, existe ? "apagar" : "voltar", x + meia + 4, by, l - meia - 4, mx, my, existe ? this::apagar : this::onClose);
		toque.contorno(g);
	}

	private void botao(GuiGraphics g, String nome, int x, int y, int w, int mx, int my, Runnable acao) {
		final boolean sobre = toque.por(nome, x, y, w, 18, mx, my, acao);
		Terreiro.botao(g, font, x, y, w, 18, Textos.s("mapa.nota." + nome), sobre, true, tom(nome));
	}

	private void guardar() {
		mandar(new Nota(nota.mundo(), nota.onde(), caixa.getValue(), desenho), true);
	}

	private void apagar() {
		mandar(nota, false);
	}

	private void mandar(Nota n, boolean fica) {
		ClientPlayNetworking.send(new Notas.Mexer(n, fica));
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (caixa.isFocused() && e.isConfirmation()) {
			guardar();
			return true;
		}
		return super.keyPressed(e);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(anterior);
	}

	/** Para o teste automático. */
	public EditBox caixa() {
		return caixa;
	}
}
