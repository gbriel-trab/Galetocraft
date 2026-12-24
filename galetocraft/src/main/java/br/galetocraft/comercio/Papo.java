package br.galetocraft.comercio;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** O Papo: quantos Grãos o jogador tem. Continua ao morrer, e só ele vê. De grão em grão, a galinha enche o papo. */
public final class Papo {
	/** O maior número que cabe na tela da loja. */
	public static final int CHEIO = 999_999;

	static final AttachmentType<Integer> TIPO = AttachmentRegistry.create(GaletocraftMod.id("papo"),
			b -> b.persistent(Codec.INT).copyOnDeath().syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	private Papo() {}

	static void registrar() {}

	/** Vale nos dois lados: no cliente, só para o próprio jogador. */
	public static int de(Player jogador) {
		return jogador.getAttachedOrElse(TIPO, 0);
	}

	public static void guardar(ServerPlayer jogador, int graos) {
		jogador.setAttached(TIPO, (int) Mth.clamp((long) de(jogador) + graos, 0, CHEIO));
	}

	/** Tira Grãos do Papo. Se não há tantos, não tira nenhum e devolve false. */
	public static boolean tirar(ServerPlayer jogador, int graos) {
		if (graos < 0 || de(jogador) < graos)
			return false;
		guardar(jogador, -graos);
		return true;
	}
}
