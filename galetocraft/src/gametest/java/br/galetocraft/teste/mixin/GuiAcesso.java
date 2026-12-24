package br.galetocraft.teste.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Só nos testes: o que está escrito em cima da barra. */
@Mixin(Gui.class)
public interface GuiAcesso {
	@Accessor("overlayMessageString")
	@Nullable Component galetocraft$aviso();
}
