package br.galetocraft.captura;

import java.util.List;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Cada Mestre deixa uma Pena Mestra na primeira vez que perde para alguém. Quem já tinha plumas pintadas antes de a Pena
 * Mestra existir recebe as que faltam quando entra no mundo.
 */
final class PenasMestras {
	/** Os Mestres que já pagaram a este jogador. */
	private static final AttachmentType<List<String>> PAGAS = AttachmentRegistry.create(GaletocraftMod.id("penas_mestras"),
			b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());

	private PenasMestras() {}

	static void registrar() {
		EventosRinha.VENCEU_MESTRE.register((jogador, slug, primeira) -> pagar(jogador));
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> pagar(conexao.getPlayer()));
	}

	private static void pagar(ServerPlayer jogador) {
		final List<String> venceu = Plumas.vencidos(jogador), pagas = jogador.getAttachedOrElse(PAGAS, List.of());
		final int faltam = (int) venceu.stream().filter(m -> !pagas.contains(m)).count();
		if (faltam == 0)
			return;
		jogador.setAttached(PAGAS, List.copyOf(venceu));
		final ItemStack penas = new ItemStack(ModItens.PENAS_ESPECIAIS.get(PenaEspecial.MESTRA), faltam);
		// caído, o que entra na mochila se perde ao renascer; e a mochila cheia do criativo "aceita" o que não cabe e some com ele
		if (!jogador.isAlive() || jogador.getInventory().getFreeSlot() < 0 || !jogador.getInventory().add(penas))
			jogador.drop(penas, false);
		Recados.avisar(jogador, Recados.Assunto.PENA, faltam == 1 ? Textos.t("pena_mestra.ganhou") : Textos.t("pena_mestra.ganhou.varias", faltam), ChatFormatting.LIGHT_PURPLE, false, null);
	}
}
