package br.galetocraft.client.mixin;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.AnimacoesLeves;
import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import software.bernie.geckolib.cache.GeckoLibResources;
import software.bernie.geckolib.loading.object.BakedAnimations;

/** As animações dos galetos, assim que o GeckoLib acaba de lê-las, perdem o que está repetido ({@link AnimacoesLeves}). As dos outros mods ficam como estão. */
@Mixin(value = GeckoLibResources.class, remap = false)
abstract class AnimacoesLevesMixin {
	@ModifyReturnValue(method = "bakeAnimations", at = @At("RETURN"), require = 0)
	private static BakedAnimations galetocraft$enxugar(BakedAnimations lidas, @Local(argsOnly = true) Identifier arquivo, @Local(argsOnly = true) JsonObject json) {
		return arquivo.getNamespace().equals(GaletocraftMod.MOD_ID) ? AnimacoesLeves.enxugar(lidas) : lidas;
	}
}
