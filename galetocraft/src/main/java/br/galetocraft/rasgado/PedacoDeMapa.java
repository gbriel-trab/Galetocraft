package br.galetocraft.rasgado;

import br.galetocraft.itens.ItemDoTerreiro;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Um pedaço de papel rasgado. Usado, vai para a mesa da pessoa; o que há nele se decide ali, porque o lugar depende de onde ela está. */
public class PedacoDeMapa extends ItemDoTerreiro {
	public PedacoDeMapa(Properties propriedades) {
		super(propriedades);
	}

	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		if (jogador instanceof ServerPlayer p)
			Rasgado.usar(p);
		return InteractionResult.SUCCESS;
	}
}
