package br.galetocraft.captura;

import java.util.function.Consumer;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModItens;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Pena de Captura com rubi central: o único instrumento de captura do treinador (v1216). Não é arremessada nem
 * consumida: mirar no Cocorídeo selvagem e usar o botão direito. Evolui do nível 1 ao 5 com a XP das capturas.
 */
public class PenaCapturaItem extends Item {
	public PenaCapturaItem(Properties propriedades) {
		super(propriedades);
	}

	public static long xp(ItemStack pena) {
		return pena.getOrDefault(ModItens.PENA_XP, 0L);
	}

	public static int nivel(ItemStack pena) {
		return Regras.nivelPena(DadosGaletocraft.get(), xp(pena));
	}

	/** Mirando de longe (até 12 blocos). */
	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		final GaloEntity alvo = CapturaPena.alvoNaMira(jogador);
		if (alvo == null)
			return InteractionResult.PASS;
		if (jogador instanceof ServerPlayer sp)
			CapturaPena.tentar(sp, jogador.getItemInHand(mao), alvo);
		return InteractionResult.SUCCESS;
	}

	/** Clicando de perto, direto no galo. */
	@Override
	public InteractionResult interactLivingEntity(ItemStack pena, Player jogador, LivingEntity alvo, InteractionHand mao) {
		if (!(alvo instanceof GaloEntity galo))
			return InteractionResult.PASS;
		if (jogador instanceof ServerPlayer sp)
			CapturaPena.tentar(sp, pena, galo);
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isFoil(ItemStack pena) {
		return nivel(pena) >= 5;
	}

	@Override
	public void appendHoverText(ItemStack pena, TooltipContext contexto, TooltipDisplay exibicao,
			Consumer<Component> linhas, TooltipFlag flag) {
		final DadosGaletocraft d = DadosGaletocraft.get();
		final int nivel = nivel(pena);
		linhas.accept(Component.literal("Nível " + nivel + " de 5").withStyle(ChatFormatting.GOLD));
		if (nivel < 5)
			linhas.accept(Component.literal(xp(pena) + " / " + d.xpTotalPena(nivel + 1) + " XP").withStyle(ChatFormatting.GRAY));
		else
			linhas.accept(Component.literal("Captura Lendários").withStyle(ChatFormatting.LIGHT_PURPLE));
		linhas.accept(Component.literal("Mire num galeto selvagem e clique com o botão direito")
				.withStyle(ChatFormatting.DARK_GRAY));
	}
}
