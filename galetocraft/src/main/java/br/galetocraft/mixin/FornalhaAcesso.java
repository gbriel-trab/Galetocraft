package br.galetocraft.mixin;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** O fogo de uma fornalha, para o companheiro de Fogo mantê-la acesa sem carvão. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface FornalhaAcesso {
	@Accessor("litTimeRemaining")
	int galetocraft$fogo();

	@Accessor("litTimeRemaining")
	void galetocraft$fogo(int ticks);

	@Accessor("litTotalTime")
	void galetocraft$fogoInteiro(int ticks);

	@Accessor("cookingTimer")
	int galetocraft$assando();
}
