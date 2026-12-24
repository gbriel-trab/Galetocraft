package br.galetocraft.jogador;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.ContaDaPena;
import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.PenaCapturaItem;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Regras;
import br.galetocraft.registro.ModItens;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * O nível da Pena de Captura é do jogador, não do item (ideia 29): perder a Pena não perde o nível, e a Pena de outra
 * pessoa age no nível de quem a usa. Até a versão 0.1 a XP morava no item ({@link ModItens#PENA_XP}); {@link #recolher}
 * passa esse valor para o jogador uma vez e zera o item.
 */
public final class PenaDoJogador {
	/** O nível guardado como a XP que ele custava antes. Todos veem (o desenho da Pena na mão muda com o nível). */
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

	/**
	 * A Pena sobe com o álbum: um nível a cada tantas espécies diferentes que o jogador já capturou ({@link ContaDaPena}).
	 * Quem já tinha nível maior, do tempo em que cada captura dava XP a ela, não perde nada.
	 */
	public static void acompanhar(ServerPlayer jogador) {
		final int merece = ContaDaPena.nivelDaPena(Descobertas.de(jogador).capturadas());
		if (merece <= nivel(jogador))
			return;
		jogador.setAttached(TIPO, DadosGaletocraft.get().xpTotalPena(merece));
		jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
		Recados.avisar(jogador, Recados.Assunto.PENA, Textos.t("captura.pena_subiu", merece), ChatFormatting.LIGHT_PURPLE, false, null);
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
