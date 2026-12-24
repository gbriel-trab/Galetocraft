package br.galetocraft.itens;

import java.util.function.Consumer;

import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Marmita, adereço ou Ração de Treino: com ele na mão, um clique no ar pergunta quem do Bando recebe. */
public class AgradoItem extends ItemDoTerreiro {
	/** Abre a escolha no computador de quem clicou. O cliente troca na inicialização; no servidor não há tela. */
	public static Consumer<InteractionHand> escolher = mao -> {};

	public AgradoItem(Properties propriedades) {
		super(propriedades);
	}

	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		if (mundo.isClientSide())
			escolher.accept(mao);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack pilha, TooltipContext contexto, TooltipDisplay exibicao, Consumer<Component> linhas, TooltipFlag flag) {
		super.appendHoverText(pilha, contexto, exibicao, linhas, flag);
		linhas.accept(Textos.t("agrado.como").withStyle(ChatFormatting.GRAY));
	}
}
