package br.galetocraft.teste.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.teste.cena.MapaCusto;
import net.minecraft.client.Minecraft;

/** Só nos testes: quanto tempo o mapa gasta em cada tique do jogo de verdade ({@link MapaCusto}). */
@Mixin(Mapa.class)
abstract class MapaRelogioMixin {
	@Inject(method = "tique", at = @At("HEAD"))
	private static void galetocraft$comeca(Minecraft mc, CallbackInfo ci) {
		MapaCusto.TIQUE.comeca();
	}

	@Inject(method = "tique", at = @At("RETURN"))
	private static void galetocraft$acaba(Minecraft mc, CallbackInfo ci) {
		MapaCusto.TIQUE.acaba();
	}
}
