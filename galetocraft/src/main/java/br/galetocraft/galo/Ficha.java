package br.galetocraft.galo;

import java.util.ArrayList;
import java.util.List;

import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Ficha curta de um Cocorídeo, mostrada no chat (Shift + clique direito com a mão vazia). */
public final class Ficha {
	private Ficha() {}

	public static List<Component> linhas(Especie especie, Individuo ind) {
		final List<Component> linhas = new ArrayList<>();

		final MutableComponent titulo = Component.literal(especie.codigo() + " " + especie.nome() + " ")
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
				.append(Component.literal(ind.sexo().simbolo + " ").withStyle(
						ind.sexo() == Individuo.Sexo.MACHO ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE))
				.append(Component.literal("Nv. " + ind.nivel()).withStyle(ChatFormatting.WHITE));
		linhas.add(titulo);

		final MutableComponent tipo = Component.empty();
		for (int i = 0; i < especie.elementos().size(); i++) {
			final Elemento e = especie.elementos().get(i);
			if (i > 0)
				tipo.append(Component.literal(" / ").withStyle(ChatFormatting.DARK_GRAY));
			tipo.append(Component.literal(e.nome).withColor(e.cor));
		}
		tipo.append(Component.literal("  •  " + especie.raridade()).withStyle(ChatFormatting.GRAY));
		linhas.add(tipo);

		final MutableComponent atributos = Component.empty();
		for (Atributo a : Atributo.values()) {
			if (a.ordinal() > 0)
				atributos.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));
			atributos.append(Component.literal(a.sigla + " ").withStyle(ChatFormatting.GRAY))
					.append(Component.literal(String.valueOf(ind.atributo(especie, a))).withStyle(ChatFormatting.WHITE));
		}
		linhas.add(atributos);

		final StringBuilder ivs = new StringBuilder("IVs ");
		for (Atributo a : Atributo.values())
			ivs.append(a.ordinal() > 0 ? "/" : "").append(ind.iv(a));
		linhas.add(Component.literal(ivs.toString()).withStyle(ChatFormatting.DARK_GRAY));

		if (especie.passiva() != null)
			linhas.add(Component.literal("Passiva: ").withStyle(ChatFormatting.GRAY)
					.append(Component.literal(especie.passiva()).withStyle(ChatFormatting.YELLOW)));
		return linhas;
	}
}
