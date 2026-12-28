package br.galetocraft.itens;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Item do mod que diz o que faz em uma ou duas linhas, tiradas dos textos: {@code item.galetocraft.<id>.dica} (o que faz) e
 * {@code item.galetocraft.<id>.como} (como se usa; nem todos têm).
 */
public class ItemDoTerreiro extends Item {
	public ItemDoTerreiro(Properties propriedades) {
		super(propriedades);
	}

	@Override
	public void appendHoverText(ItemStack pilha, TooltipContext contexto, TooltipDisplay exibicao, Consumer<Component> linhas, TooltipFlag flag) {
		dizer(this, linhas);
	}

	/** As linhas do item, também para quem não pode ser desta classe (o que se planta). */
	public static void dizer(Item item, Consumer<Component> linhas) {
		final String id = item.getDescriptionId();
		linhas.accept(Component.translatable(id + ".dica").withStyle(ChatFormatting.GOLD));
		if (Language.getInstance().has(id + ".como"))
			linhas.accept(Component.translatable(id + ".como").withStyle(ChatFormatting.GRAY));
	}
}
