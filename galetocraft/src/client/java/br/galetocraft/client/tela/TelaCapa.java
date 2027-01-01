package br.galetocraft.client.tela;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.captura.Caixas;
import br.galetocraft.captura.Capas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.regiao.Andancas;
import br.galetocraft.regiao.Regioes;
import br.galetocraft.regiao.Regioes.Regiao;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * A cara de uma caixa: o nome e a paisagem do fundo. Na esquerda, como ela fica, com os galetos que moram nela; na direita, os ninhos
 * de palha e as quinze regiões. Só dá para usar a paisagem de uma região que a pessoa já conheceu.
 */
public class TelaCapa extends TelaBase {
	private static final int COLUNAS = 4, PASSO_L = Paisagem.L + 8, PASSO_A = Paisagem.A + 9;
	private static final int MARGEM = 14, CELULA = 34, VER_L = 3 * CELULA, VER_A = 2 * CELULA;

	private final Screen pai;
	private final int caixa;
	private String nome, fundo;
	private EditBox escrita;
	private int x0, y0, largura, altura;

	public TelaCapa(Screen pai, int caixa) {
		super(Textos.t("caixa.capa"));
		this.pai = pai;
		this.caixa = caixa;
		final var eu = net.minecraft.client.Minecraft.getInstance().player;
		this.nome = Capas.de(eu, caixa).nome();
		this.fundo = Capas.de(eu, caixa).fundo();
	}

	@Override
	protected void init() {
		final int linhas = (Regioes.todas().size() + COLUNAS) / COLUNAS;
		largura = 3 * MARGEM + VER_L + COLUNAS * PASSO_L - 8;
		altura = 32 + linhas * PASSO_A;
		x0 = (width - largura) / 2;
		y0 = (height - altura) / 2 + 4;
		escrita = new EditBox(font, x0 + MARGEM + 5, y0 + 20 + VER_A + 15, VER_L - 10, 10, Textos.t("caixa.capa.nome"));
		escrita.setBordered(false);
		escrita.setTextColor(Terreiro.TEXTO);
		escrita.setMaxLength(Capas.TAMANHO);
		escrita.setValue(nome);
		escrita.setResponder(t -> nome = t);
		addWidget(escrita);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(pai);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		if (minecraft.player == null)
			return;
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY);
		final List<FormattedCharSequence> dica = new ArrayList<>();
		Terreiro.tabua(g, x0, y0, largura, altura, false);
		Terreiro.faixaTitulo(g, font, x0 + largura / 2, y0 - 7, title.getString(), Terreiro.PANO_DOURADO);
		amostra(g, x0 + MARGEM, y0 + 20, mx, my);

		// o nome; sem nada escrito, ela se chama pelo número
		final int x = x0 + MARGEM, ny = y0 + 20 + VER_A + 9;
		Terreiro.nicho(g, x, ny, VER_L, 20, escrita.isFocused());
		toque.por("nome", x, ny, VER_L, 20, mx, my, () -> setFocused(escrita));
		escrita.render(g, mx, my, tick);
		if (nome.isEmpty())
			g.drawString(font, Textos.s("caixa.numero", caixa + 1), x + 5 + (escrita.isFocused() ? 6 : 0), ny + 6, 0xFF8A6A48, false);
		botao(g, "pronto", x, y0 + altura - 34, VER_L, 20, Textos.s("nome.pronto"), true, mx, my, this::confirmar);

		cartao(g, null, 0, mx, my, dica);
		for (int i = 0; i < Regioes.todas().size(); i++)
			cartao(g, Regioes.todas().get(i), i + 1, mx, my, dica);
		toque.contorno(g);
		if (!dica.isEmpty())
			Terreiro.dica(g, font, dica, mx, my);
	}

	/** Um pedaço da caixa como ela vai ficar, com os primeiros que moram nela. */
	private void amostra(GuiGraphics g, int x, int y, int mx, int my) {
		if (!fundo.isEmpty())
			Cenario.lugar(g, fundo, x, y, VER_L, VER_A, y + VER_A - 8, mx, my);
		final EquipeTreinador eq = Caixas.arrumar(EquipeTreinador.de(minecraft.player));
		for (int i = 0; i < 6; i++) {
			final int cx = x + i % 3 * CELULA, cy = y + i / 3 * CELULA;
			final Guardado mora = Caixas.em(eq, caixa * Caixas.LUGARES + i / 3 * Caixas.COLUNAS + i % 3);
			if (fundo.isEmpty())
				Galinheiro.sprite(g, "ninho_" + (1 + i * 7 % 3), cx, cy, CELULA, CELULA);
			else
				TelaCaixa.vidro(g, cx, cy, mora != null);
			if (mora != null)
				figura(g, mora.especie(), cx + 1, cy + 1, CELULA - 2, -1);
		}
		Cenario.moldura(g, x, y, VER_L, VER_A);
	}

	/** Um fundo para escolher; null = os ninhos de palha. De onde a pessoa nunca foi, só o vulto. */
	private void cartao(GuiGraphics g, @Nullable Regiao r, int i, int mx, int my, List<FormattedCharSequence> dica) {
		final int x = x0 + 2 * MARGEM + VER_L + i % COLUNAS * PASSO_L, y = y0 + 20 + i / COLUNAS * PASSO_A;
		final String id = r == null ? "" : r.id();
		final boolean pode = r == null || Andancas.conhece(minecraft.player, r), este = id.equals(fundo);
		final String onde = "fundo." + (r == null ? "palha" : id);
		final boolean acesa = pode ? toque.por(onde, x - 1, y - 1, Paisagem.L + 2, Paisagem.A + 2, mx, my, () -> fundo = id)
				: toque.ler(onde, x - 1, y - 1, Paisagem.L + 2, Paisagem.A + 2, mx, my);
		if (r != null)
			Paisagem.cartao(g, r, x, y, pode, este, acesa);
		else {
			g.fill(x - 1, y - 1, x + Paisagem.L + 1, y + Paisagem.A + 1, este ? Terreiro.DOURADO : acesa ? 0xFFC98A1E : 0xFF3A2410);
			g.enableScissor(x, y, x + Paisagem.L, y + Paisagem.A);
			Galinheiro.sprite(g, "ninho_1", x - 7, y - 4, CELULA, CELULA);
			Galinheiro.sprite(g, "ninho_2", x - 7 + CELULA, y - 4, CELULA, CELULA);
			g.disableScissor();
		}
		if (este)
			Galinheiro.sprite(g, "certo", x + Paisagem.L - 12, y + 2, 9, 9);
		if (acesa) {
			dica.add((r == null ? Textos.t("caixa.capa.palha") : r.nome()).withStyle(ChatFormatting.GOLD).getVisualOrderText());
			if (!pode)
				dica.add(Textos.t("caixa.capa.falta").withStyle(ChatFormatting.GRAY).getVisualOrderText());
		}
	}

	private void confirmar() {
		ClientPlayNetworking.send(new Capas.Mudar(new Capas.Capa(caixa, Capas.limpar(nome), fundo)));
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent tecla) {
		if (escrita.isFocused() && tecla.isConfirmation()) {
			confirmar();
			return true;
		}
		return super.keyPressed(tecla);
	}

	/** Para o teste automático: a caixa de escrever. */
	public EditBox testeEscrita() {
		return escrita;
	}
}
