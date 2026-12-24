package br.galetocraft.captura;

import br.galetocraft.itens.ItemDoTerreiro;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Uma pena especial ({@link PenaEspecial}). Mira e clica como a Pena de Captura; só se gasta quando captura. */
public class PenaEspecialItem extends ItemDoTerreiro {
	public final PenaEspecial pena;

	public PenaEspecialItem(PenaEspecial pena, Properties propriedades) {
		super(propriedades);
		this.pena = pena;
	}

	@Override
	public InteractionResult use(Level mundo, Player jogador, InteractionHand mao) {
		return CapturaPena.usar(mundo, jogador, mao);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack pilha, Player jogador, LivingEntity alvo, InteractionHand mao) {
		return CapturaPena.usarEm(pilha, jogador, alvo);
	}
}
