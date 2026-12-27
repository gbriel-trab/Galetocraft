package br.galetocraft.client.mixin;

import java.util.Map;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.multiplayer.ClientAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** As metas da Caderneta que o jogador já cumpriu: o Minecraft guarda isto no cliente, mas só mostra na tela Progressos. */
@Mixin(ClientAdvancements.class)
public interface ClientAdvancementsAcesso {
	@Accessor("progress")
	Map<AdvancementHolder, AdvancementProgress> galetocraft$progresso();
}
