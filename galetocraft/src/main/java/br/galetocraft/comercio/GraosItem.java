package br.galetocraft.comercio;

import br.galetocraft.itens.ItemDoTerreiro;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Um punhado de Grãos, para dar a um amigo ou guardar no baú. Clicando, vai para o Papo; agachado, vai a pilha toda. */
public class GraosItem extends ItemDoTerreiro {
	public GraosItem(Properties propriedades) {
		super(propriedades);
	}

	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		if (jogador instanceof ServerPlayer p) {
			final ItemStack pilha = p.getItemInHand(mao);
			final int punhados = p.isSecondaryUseActive() ? pilha.getCount() : 1, graos = punhados * DadosComercio.get().punhado();
			pilha.consume(punhados, p);
			Papo.guardar(p, graos);
			mundo.playSound(null, p.blockPosition(), Comercio.NO_PAPO, SoundSource.PLAYERS, 0.8f, 1);
			p.displayClientMessage(Textos.t("comercio.guardou", graos, Papo.de(p)).withStyle(ChatFormatting.GOLD), true);
		}
		return InteractionResult.SUCCESS;
	}
}
