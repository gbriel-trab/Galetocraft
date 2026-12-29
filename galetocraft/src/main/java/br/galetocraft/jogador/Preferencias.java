package br.galetocraft.jogador;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.trabalho.companheiro.Companheiro;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/**
 * Escolhas do jogador que o servidor precisa conhecer (as que só mudam a tela ou o som ficam no computador dele, em
 * client/Opcoes). Salvas no jogador. A tela muda com {@code ClientPlayNetworking.send(new Preferencias.Mudar(...))}.
 */
public final class Preferencias {
	/** O Bando inteiro ganha XP na vitória (ideia 15). */
	public static final String DIVIDIR_XP = "dividir_xp";

	/** Valor de cada escolha em quem nunca mexeu. Só estas chaves existem. */
	private static final Map<String, Boolean> PADRAO = Map.of(DIVIDIR_XP, true, Companheiro.AJUDA, true, Companheiro.SOZINHO, false);

	public static final AttachmentType<Map<String, Boolean>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("preferencias"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.BOOL)).initializer(Map::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.unboundedMap(Codec.STRING, Codec.BOOL)), AttachmentSyncPredicate.targetOnly()));

	private Preferencias() {}

	/** Cliente → servidor: muda uma escolha. */
	public record Mudar(String chave, boolean valor) implements CustomPacketPayload {
		public static final Type<Mudar> TIPO = new Type<>(GaletocraftMod.id("preferencia"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mudar> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Mudar::chave,
				ByteBufCodecs.BOOL, Mudar::valor, Mudar::new);

		@Override
		public Type<Mudar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Mudar.TIPO, Mudar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mudar.TIPO, (p, ctx) -> {
			if (!PADRAO.containsKey(p.chave()))
				return;
			final Map<String, Boolean> m = new HashMap<>(ctx.player().getAttachedOrElse(TIPO, Map.of()));
			m.put(p.chave(), p.valor());
			ctx.player().setAttached(TIPO, Map.copyOf(m));
		});
	}

	public static boolean de(Player jogador, String chave) {
		return jogador.getAttachedOrElse(TIPO, Map.of()).getOrDefault(chave, PADRAO.getOrDefault(chave, false));
	}
}
