package br.galetocraft.jogador;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.PenaCapturaItem;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.registro.ModItens;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * O nível da Pena de Captura é do jogador, não do item (ideia 29): perder a Pena não perde o nível, e a Pena de outra
 * pessoa age no nível de quem a usa. Até a versão 0.1 a XP morava no item ({@link ModItens#PENA_XP}); {@link #recolher}
 * passa esse valor para o jogador uma vez e zera o item.
 */
public final class PenaDoJogador {
	/** XP da Pena. Todos veem (o desenho da Pena na mão muda com o nível). */
	public static final AttachmentType<Long> TIPO = AttachmentRegistry.create(GaletocraftMod.id("pena_xp"),
			b -> b.persistent(Codec.LONG).initializer(() -> 0L).copyOnDeath().syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all()));

	private PenaDoJogador() {}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Nível da Pena no jogador: {}", TIPO);
	}

	public static long xp(Player jogador) {
		return jogador == null ? 0 : jogador.getAttachedOrElse(TIPO, 0L);
	}

	/** Nível da Pena deste jogador (1 a 5). */
	public static int nivel(Player jogador) {
		return Regras.nivelPena(DadosGaletocraft.get(), xp(jogador));
	}

	/** Soma XP à Pena do jogador. */
	public static void ganhar(ServerPlayer jogador, long quanto) {
		if (quanto > 0)
			jogador.setAttached(TIPO, xp(jogador) + quanto);
	}

	/**
	 * Pena de mundo antigo: o valor sai do item e entra no jogador (fica o maior dos dois), e o item zera. Assim uma Pena
	 * emprestada não sobe o nível de várias pessoas.
	 */
	public static void recolher(ServerPlayer jogador, ItemStack pena) {
		final long noItem = PenaCapturaItem.xpAntiga(pena);
		if (noItem <= 0)
			return;
		pena.set(ModItens.PENA_XP, 0L);
		if (noItem > xp(jogador))
			jogador.setAttached(TIPO, noItem);
	}

	/** Na entrada: recolhe das Penas que estão com ele (mãos, mochila e baú do Fim), para a descrição já sair certa. */
	public static void recolherTudo(ServerPlayer jogador) {
		for (ItemStack i : jogador.getInventory())
			recolher(jogador, i);
		for (ItemStack i : jogador.getEnderChestInventory())
			recolher(jogador, i);
	}
}
