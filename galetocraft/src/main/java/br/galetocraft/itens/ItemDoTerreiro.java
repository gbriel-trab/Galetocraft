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
		linhas.accept(Component.translatable(getDescriptionId() + ".dica").withStyle(ChatFormatting.GOLD));
		if (Language.getInstance().has(getDescriptionId() + ".como"))
			linhas.accept(Component.translatable(getDescriptionId() + ".como").withStyle(ChatFormatting.GRAY));
	}
}
