package br.galetocraft.teste.mixin;

import java.util.List;

import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Só nos testes: as linhas e a largura da caixinha de um progresso. */
@Mixin(AdvancementWidget.class)
public interface AdvancementWidgetAcesso {
	@Accessor("description")
	List<FormattedCharSequence> galetocraft$linhas();

	@Accessor("width")
	int galetocraft$largura();
}
