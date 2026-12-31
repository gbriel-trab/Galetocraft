package br.galetocraft.itens;

import br.galetocraft.evento.encantado.Encantados;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Corneta do Céu: tocou até o fim, o evento de um Encantado começa ali perto. Só se gasta se ele começar mesmo. */
public final class CornetaItem extends ItemDoTerreiro {
	private static final int SOPRO = 40;

	public CornetaItem(Properties propriedades) {
		super(propriedades);
	}

	@Override
	public InteractionResult use(Level mundo, Player quem, InteractionHand mao) {
		quem.startUsingItem(mao);
		mundo.playSound(quem, quem.getX(), quem.getY(), quem.getZ(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 1.4f, 1.5f);
		return InteractionResult.CONSUME;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack pilha, Level mundo, LivingEntity quem) {
		if (quem instanceof ServerPlayer p) {
			p.getCooldowns().addCooldown(pilha, 60);
			if (Encantados.chamar(p, null))
				pilha.consume(1, p);
		}
		return pilha;
	}

	@Override
	public int getUseDuration(ItemStack pilha, LivingEntity quem) {
		return SOPRO;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack pilha) {
		return ItemUseAnimation.TOOT_HORN;
	}
}
