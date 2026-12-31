package br.galetocraft.client.tela;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.itens.FichaDoItem;
import br.galetocraft.itens.FichaDoItem.Tipo;
import br.galetocraft.registro.AbaDoMod;
import br.galetocraft.texto.Textos;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * A figura no alto da dica de todo item do mod: ele em 3D, girando num nicho com a luz da cor do assunto, e a fita que diz para que ele serve.
 * O ovo que faz nascer um galeto mostra o próprio galeto.
 */
public record FichaNaTela(FichaDoItem ficha, Component tipo) implements ClientTooltipComponent {
	private static final Identifier NICHO = GaletocraftMod.id("ficha/nicho"), LUZ = GaletocraftMod.id("ficha/luz"), SOMBRA = GaletocraftMod.id("ficha/sombra");
	/** Altura do nicho e o quanto a fita desce dele. */
	private static final int ALTO = 56, FITA = 5;
	/** Até onde vai uma linha de texto antes de descer para a de baixo. */
	private static final int LINHA = 176;

	public static void registrar() {
		ItemGirando.registrar();
		TooltipComponentCallback.EVENT.register(d -> d instanceof FichaDoItem f ? new FichaNaTela(f, Textos.t("ficha.tipo." + f.tipo().id)) : null);
		ItemTooltipCallback.EVENT.register((pilha, contexto, jeito, linhas) -> {
			if (AbaDoMod.de(pilha.getItem()) != null)
				arrumar(pilha, linhas);
		});
	}

	/** A ficha é um cartão estreito: linha comprida desce para a de baixo, e o enfeite que não dizia nada passa a dizer de onde vem. */
	private static void arrumar(ItemStack pilha, List<Component> linhas) {
		final String dica = pilha.getItem().getDescriptionId() + ".dica";
		if (linhas.size() == 1 && Language.getInstance().has(dica))
			linhas.add(Component.translatable(dica).withStyle(ChatFormatting.GOLD));
		final Font font = Minecraft.getInstance().font;
		for (int i = linhas.size() - 1; i >= 0; i--)
			if (font.width(linhas.get(i)) > LINHA) {
				final List<Component> partes = new ArrayList<>();
				for (FormattedText parte : font.getSplitter().splitLines(linhas.get(i), LINHA, Style.EMPTY)) {
					final MutableComponent c = Component.empty();
					parte.visit((jeito, texto) -> {
						c.append(Component.literal(texto).withStyle(jeito));
						return Optional.empty();
					}, Style.EMPTY);
					partes.add(c);
				}
				linhas.remove(i);
				linhas.addAll(i, partes);
			}
	}

	@Override
	public int getHeight(Font font) {
		return ALTO + FITA + 4;
	}

	@Override
	public int getWidth(Font font) {
		return Math.max(96, font.width(tipo) + 22);
	}

	@Override
	public void renderImage(Font font, int x, int y, int largura, int altura, GuiGraphics g) {
		final int w = Math.max(getWidth(font), largura), meio = x + w / 2, cor = ficha.tipo().cor;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, NICHO, x, y, w, ALTO);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, LUZ, meio - 44, y + 1, 88, ALTO - 2, 0xFF000000 | cor);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, SOMBRA, meio - 20, y + ALTO - 13, 40, 8, 0xFF000000);
		if (ficha.tipo() == Tipo.GALETO) {
			final String nome = BuiltInRegistries.ITEM.getKey(ficha.pilha().getItem()).getPath();
			TelaBase.modeloGirado(g, nome.substring(0, nome.length() - "_spawn_egg".length()), meio - 40, y + 2, meio + 40, y + ALTO - 6, (System.currentTimeMillis() % 3_600_000L) / 1000f * 42 % 360, 8, 0.8f);
		} else
			ItemGirando.desenhar(g, ficha.pilha(), meio - 40, y + 2, meio + 40, y + ALTO - 7);
		final int l = font.width(tipo) + 10;
		g.nextStratum(); // a fita fica na frente do item
		Terreiro.flamula(g, font, meio - l / 2, y + ALTO - 8, l, 12, LivroAntigo.misturar(0xFF000000 | cor, 0xFF2A1810, 0.52), tipo.getString());
	}
}
