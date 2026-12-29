package br.galetocraft.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Onde está a janela da mochila, que anda para o lado quando o livro de receitas abre: o time mora à esquerda dela. */
@Mixin(AbstractContainerScreen.class)
public interface JanelaAcesso {
	@Accessor("leftPos")
	int galetocraft$esquerda();

	@Accessor("imageWidth")
	int galetocraft$largura();
}
