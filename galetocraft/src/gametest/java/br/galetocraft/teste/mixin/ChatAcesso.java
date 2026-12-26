package br.galetocraft.teste.mixin;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Só nos testes: o que já apareceu na conversa. */
@Mixin(ChatComponent.class)
public interface ChatAcesso {
	@Accessor("allMessages")
	List<GuiMessage> galetocraft$linhas();
}
