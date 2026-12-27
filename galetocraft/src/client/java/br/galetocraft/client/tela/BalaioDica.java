package br.galetocraft.client.tela;

import java.util.List;

import br.galetocraft.casa.BalaioRegras;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Nomes;
import br.galetocraft.galo.Individuo;
import br.galetocraft.texto.Textos;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

/** Na dica de um galeto, o presente que ele deixa no balaio: os itens possíveis e, em cinco balaios, o degrau e de onde ele vem. */
final class BalaioDica implements ClientTooltipComponent {
	private static final int ITEM = 18, MARCA = 11, FILA = 11;

	private final List<ItemStack> itens;
	private final int daRaridade, degrau;
	private final String titulo, porque;

	private BalaioDica(Especie e, Individuo i) {
		final int sangue = BalaioRegras.sangue(i);
		final String raridade = Nomes.raridade(Textos.Lingua.daTela(), e.raridade());
		itens = BalaioRegras.possiveis(e, i);
		daRaridade = BalaioRegras.daRaridade(e.raridade());
		degrau = BalaioRegras.degrau(e.raridade(), sangue);
		titulo = Textos.s(itens.size() == 1 ? "balaio.traz" : "balaio.um_destes");
		porque = degrau > daRaridade ? Textos.s("balaio.sangue_sobe", raridade, sangue)
				: degrau == BalaioRegras.DEGRAUS ? raridade : Textos.s("balaio.sangue_falta", raridade, BalaioRegras.sangueQueSobe());
	}

	/** null para quem não deixa nada. */
	static BalaioDica de(Especie e, Individuo i) {
		final BalaioDica d = e == null ? null : new BalaioDica(e, i);
		return d == null || d.itens.isEmpty() ? null : d;
	}

	/** Um presente só cabe ao lado do título. */
	private boolean aoLado() {
		return itens.size() == 1;
	}

	@Override
	public int getHeight(Font font) {
		return (aoLado() ? ITEM : FILA + ITEM) + FILA + 2;
	}

	@Override
	public int getWidth(Font font) {
		final int presentes = aoLado() ? font.width(titulo) + 4 + ITEM : Math.max(font.width(titulo), itens.size() * ITEM);
		return Math.max(presentes, BalaioRegras.DEGRAUS * MARCA + 4 + font.width(porque));
	}

	@Override
	public void renderImage(Font font, int x, int y, int w, int h, GuiGraphics g) {
		final boolean aoLado = aoLado();
		g.drawString(font, titulo, x, y + (aoLado ? 5 : 2), 0xFFF4E4C4, true);
		final int ix = aoLado ? x + font.width(titulo) + 4 : x, iy = aoLado ? y : y + FILA;
		for (int i = 0; i < itens.size(); i++) {
			g.fill(ix + i * ITEM, iy, ix + i * ITEM + ITEM - 1, iy + ITEM - 1, 0x50F4E4C4);
			g.renderItem(itens.get(i), ix + i * ITEM, iy);
			g.renderItemDecorations(font, itens.get(i), ix + i * ITEM, iy);
		}
		final int my = iy + ITEM + 1;
		for (int i = 0; i < BalaioRegras.DEGRAUS; i++)
			TelaPoleiro.sprite(g, i < daRaridade ? "balaio_raridade" : i < degrau ? "balaio_sangue" : "balaio_falta", x + i * MARCA, my, 10, 8, 0xFFFFFFFF);
		g.drawString(font, porque, x + BalaioRegras.DEGRAUS * MARCA + 4, my, 0xFF000000 | Galinheiro.DICA_SUAVE, true);
	}
}
