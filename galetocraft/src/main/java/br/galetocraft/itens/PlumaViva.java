package br.galetocraft.itens;

import java.util.List;
import java.util.function.Consumer;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.evento.encantado.Encantados;
import br.galetocraft.evento.encantado.EncantadosRegras;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** A pluma de um Encantado: cada um tem a sua. Vem com o evento dele, e com {@link Numeros#PLUMAS_CHAMAM} iguais ele acontece de novo. */
public final class PlumaViva extends ItemDoTerreiro {
	public PlumaViva(Properties propriedades) {
		super(propriedades);
	}

	/** Tantas plumas desta espécie. */
	public static ItemStack com(String especie, int quantas) {
		final ItemStack pilha = new ItemStack(ModItens.PLUMA_VIVA, quantas);
		pilha.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(especie), List.of()));
		return pilha;
	}

	/** De quem ela é; "" = de ninguém (só com o comando {@code /give}). */
	public static String especie(ItemStack pilha) {
		final CustomModelData d = pilha.get(DataComponents.CUSTOM_MODEL_DATA);
		return d == null || d.strings().isEmpty() ? "" : d.strings().getFirst();
	}

	/** Uma de cada, para a aba do criativo. */
	public static List<ItemStack> exemplos() {
		return EncantadosRegras.N.eventos().stream().map(e -> com(e.especie(), 1)).toList();
	}

	@Override
	public InteractionResult use(Level mundo, Player quem, InteractionHand mao) {
		final ItemStack pilha = quem.getItemInHand(mao);
		if (quem instanceof ServerPlayer p) {
			final int tem = pilha.getCount();
			if (tem < Numeros.PLUMAS_CHAMAM && !p.hasInfiniteMaterials())
				p.displayClientMessage(Textos.t("pluma_viva.faltam", tem, Numeros.PLUMAS_CHAMAM).withStyle(ChatFormatting.GRAY), true);
			else if (Encantados.chamar(p, especie(pilha)))
				pilha.consume(Numeros.PLUMAS_CHAMAM, p);
			p.getCooldowns().addCooldown(pilha, 20);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public Component getName(ItemStack pilha) {
		final Especie e = DadosGaletocraft.get().especie(especie(pilha));
		return e == null ? super.getName(pilha) : Textos.t("pluma_viva.de", e.nome());
	}

	@Override
	public void appendHoverText(ItemStack pilha, TooltipContext contexto, TooltipDisplay exibicao, Consumer<Component> linhas, TooltipFlag flag) {
		super.appendHoverText(pilha, contexto, exibicao, linhas, flag);
		linhas.accept(Textos.t("pluma_viva.conta", Math.min(pilha.getCount(), Numeros.PLUMAS_CHAMAM), Numeros.PLUMAS_CHAMAM)
				.withStyle(pilha.getCount() >= Numeros.PLUMAS_CHAMAM ? ChatFormatting.GREEN : ChatFormatting.GRAY));
	}
}
