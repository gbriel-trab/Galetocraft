package br.galetocraft.mixin;

import br.galetocraft.casa.Cochilo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quem dorme na rede fica no meio do pano, na altura dele: a cama do jogo põe a cabeça sempre no mesmo lugar do bloco. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin extends Entity {
	private LivingEntityMixin(EntityType<?> tipo, Level mundo) {
		super(tipo, mundo);
	}

	@Inject(method = "setPosToBed", at = @At("TAIL"))
	private void galetocraft$naRede(BlockPos onde, CallbackInfo info) {
		final Vec3 p = Cochilo.deitado(level(), onde);
		if (p == null)
			return;
		setPos(p);
		if (getInterpolation() != null) // na tela dos outros, o passo que faltava até aqui o levaria para além da rede
			getInterpolation().cancel();
	}
}
