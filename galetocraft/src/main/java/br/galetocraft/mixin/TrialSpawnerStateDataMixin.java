package br.galetocraft.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import br.galetocraft.mundo.SemBichos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerStateData;

/**
 * O gerador das câmaras de provas não sabe desistir: sem bicho para soltar ({@link SemBichos}), ele ficaria aceso para sempre,
 * tentando a cada tick. Apagado é o jeito que o próprio jogo dá a um gerador sem ninguém dentro.
 */
@Mixin(TrialSpawnerStateData.class)
abstract class TrialSpawnerStateDataMixin {
	@Shadow
	protected abstract SpawnData getOrCreateNextSpawnData(TrialSpawner gerador, RandomSource sorte);

	@ModifyReturnValue(method = "hasMobToSpawn", at = @At("RETURN"))
	private boolean galetocraft$semBichos(boolean tem, TrialSpawner gerador, RandomSource sorte) {
		return tem && getOrCreateNextSpawnData(gerador, sorte).getEntityToSpawn().read("id", EntityType.CODEC).filter(SemBichos::bicho).isEmpty();
	}
}
