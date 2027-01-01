package br.galetocraft.mixin;

import java.util.UUID;

import net.minecraft.world.entity.item.ItemEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** De quem é o item que está no chão: um prêmio só vai para quem o ganhou. */
@Mixin(ItemEntity.class)
public interface ItemNoChaoAcesso {
	@Accessor("target")
	@Nullable UUID galetocraft$deQuem();
}
