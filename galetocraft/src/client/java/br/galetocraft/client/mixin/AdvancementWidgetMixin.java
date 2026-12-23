package br.galetocraft.client.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.galetocraft.GaletocraftMod;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Na caderneta do galista, a caixinha da meta é larga o bastante para o verso não quebrar no meio. Se outro mod trocar essa
 * tela, nada disto é exigido: o verso só volta a quebrar onde der.
 */
@Mixin(AdvancementWidget.class)
abstract class AdvancementWidgetMixin {
	/** O que a tela já soma à largura do título (o quadro do ícone). */
	@Unique
	private static final int QUADRO = 29;

	@Shadow
	@Final
	private AdvancementNode advancementNode;
	@Shadow
	@Final
	private DisplayInfo display;
	@Shadow
	@Final
	private Minecraft minecraft;

	@Unique
	private boolean galetocraft$daCaderneta() {
		final Identifier id = advancementNode.holder().id();
		return id.getNamespace().equals(GaletocraftMod.MOD_ID) && id.getPath().startsWith("caderneta/");
	}

	@ModifyConstant(method = "<init>", constant = @Constant(intValue = 80), require = 0)
	private int galetocraft$cabeOVerso(int menor) {
		if (!galetocraft$daCaderneta() || display.getDescription().getSiblings().isEmpty())
			return menor;
		int largura = menor;
		for (String linha : display.getDescription().getSiblings().getFirst().getString().split("\n"))
			largura = Math.max(largura, minecraft.font.width(linha) - QUADRO);
		return largura;
	}

	@Inject(method = "findOptimalLines", at = @At("HEAD"), cancellable = true, require = 0)
	private void galetocraft$semQuebrarOVerso(Component texto, int largura, CallbackInfoReturnable<List<FormattedText>> volta) {
		if (galetocraft$daCaderneta())
			volta.setReturnValue(minecraft.font.getSplitter().splitLines(texto, largura, Style.EMPTY));
	}
}
