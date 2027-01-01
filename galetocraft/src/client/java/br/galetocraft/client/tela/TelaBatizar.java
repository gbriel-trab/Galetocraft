package br.galetocraft.client.tela;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

import br.galetocraft.casa.NomeDoTerreiro;
import br.galetocraft.texto.Textos;

/** O nome do terreiro: uma caixa para escrever, um dado que traz ideias e "Pronto". */
public final class TelaBatizar extends TelaBase {
	private static final int LARGURA = 220, ALTURA = 88;

	private final @Nullable Screen pai;
	private final BlockPos onde;
	private final RandomSource sorte = RandomSource.create();
	private String nome;
	private EditBox caixa;

	public TelaBatizar(@Nullable Screen pai, BlockPos onde) {
		super(Textos.t("terreiro.batizar"));
		this.pai = pai;
		this.onde = onde;
		this.nome = AbasDoPoleiro.nome(onde);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(pai);
	}

	private int x0() {
		return (width - LARGURA) / 2;
	}

	private int y0() {
		return (height - ALTURA) / 2 + 4;
	}

	@Override
	protected void init() {
		caixa = new EditBox(font, x0() + 18, y0() + 26, LARGURA - 66, 10, Textos.t("terreiro.batizar"));
		caixa.setBordered(false);
		caixa.setTextColor(Terreiro.TEXTO);
		caixa.setMaxLength(NomeDoTerreiro.TAMANHO);
		caixa.setValue(nome);
		caixa.setResponder(t -> nome = t);
		addWidget(caixa);
	}

	@Override
	protected void setInitialFocus() {
		setInitialFocus(caixa);
	}

	private void sortear() {
		final String[] ideias = Textos.s("terreiro.ideias").split(",");
		String nova;
		do
			nova = ideias[sorte.nextInt(ideias.length)].strip();
		while (nova.equals(caixa.getValue()) && ideias.length > 1);
		caixa.setValue(nova);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float tick) {
		super.render(g, mouseX, mouseY, tick);
		toque.comecar();
		final int mx = toque.ponteiroX(mouseX), my = toque.ponteiroY(mouseY), x = x0(), y = y0();
		Terreiro.tabua(g, x, y, LARGURA, ALTURA, false);
		Terreiro.faixaTitulo(g, font, x + LARGURA / 2, y - 7, title.getString(), Terreiro.PANO_DOURADO);
		g.fill(x + 12, y + 20, x + LARGURA - 40, y + 40, 0xFF1A0E07);
		g.renderOutline(x + 12, y + 20, LARGURA - 52, 20, caixa.isFocused() ? COR_BORDA : COR_BORDA_FRACA);
		caixa.render(g, mx, my, tick);
		final boolean sobreDado = toque.por("sortear", x + LARGURA - 36, y + 20, 24, 20, mx, my, this::sortear);
		Terreiro.botao(g, font, x + LARGURA - 36, y + 20, 24, 20, "", sobreDado, true);
		TelaRenomear.dado(g, x + LARGURA - 30, y + 24);
		botao(g, "pronto", x + 12, y + ALTURA - 32, LARGURA - 24, 20, Textos.s("nome.pronto"), true, mx, my, this::confirmar);
		toque.contorno(g);
	}

	private void confirmar() {
		ClientPlayNetworking.send(new NomeDoTerreiro.Batizar(onde, NomeDoTerreiro.limpar(nome)));
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent tecla) {
		if (caixa.isFocused() && tecla.isConfirmation()) {
			confirmar();
			return true;
		}
		return super.keyPressed(tecla);
	}
}
