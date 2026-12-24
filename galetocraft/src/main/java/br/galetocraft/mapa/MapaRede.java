package br.galetocraft.mapa;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.registro.ModRegras;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * O pouco que o mapa precisa do servidor: que mundo é este (o chão já visto fica guardado no computador do jogador, por mundo),
 * se a regra deixa os galetos aparecerem e os lugares que a pessoa conhece.
 */
public final class MapaRede {
	/** No mundo principal: o nome secreto dele, para o mapa guardado não se confundir se a pasta ou o endereço mudarem. */
	private static final AttachmentType<UUID> MUNDO = AttachmentRegistry.create(GaletocraftMod.id("mundo_do_mapa"),
			b -> b.persistent(UUIDUtil.CODEC).initializer(UUID::randomUUID));
	/** O que cada jogador já recebeu: só o que mudou vai de novo. */
	private static final Map<UUID, Conhecidos> MANDADO = new HashMap<>();

	private MapaRede() {}

	/** Servidor → cliente, ao entrar: que mundo é este. */
	public record Mundo(UUID id) implements CustomPacketPayload {
		public static final Type<Mundo> TIPO = new Type<>(GaletocraftMod.id("mapa_mundo"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mundo> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Mundo::id, Mundo::new);

		@Override
		public Type<Mundo> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: a lista inteira de cada vez (são poucos) e se os galetos por perto podem aparecer. */
	public record Conhecidos(boolean galetos, List<Lugar> lugares) implements CustomPacketPayload {
		public static final Type<Conhecidos> TIPO = new Type<>(GaletocraftMod.id("mapa_lugares"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Conhecidos> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Conhecidos::galetos,
				Lugar.CODEC.apply(ByteBufCodecs.list()), Conhecidos::lugares, Conhecidos::new);

		@Override
		public Type<Conhecidos> type() {
			return TIPO;
		}
	}

	static void registrar() {
		PayloadTypeRegistry.playS2C().register(Mundo.TIPO, Mundo.CODEC);
		PayloadTypeRegistry.playS2C().register(Conhecidos.TIPO, Conhecidos.CODEC);
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> {
			envio.sendPacket(new Mundo(servidor.overworld().getAttachedOrCreate(MUNDO)));
			MANDADO.remove(conexao.getPlayer().getUUID());
			conferir(conexao.getPlayer());
		});
		ServerTickEvents.END_SERVER_TICK.register(servidor -> {
			for (ServerPlayer p : servidor.getPlayerList().getPlayers())
				if ((servidor.getTickCount() + p.getId()) % DadosMapa.get().aCada() == 0)
					conferir(p);
		});
		ServerPlayerEvents.LEAVE.register(p -> MANDADO.remove(p.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> MANDADO.clear());
	}

	/** Manda os lugares deste jogador, se algo mudou. */
	private static void conferir(ServerPlayer p) {
		final Conhecidos agora = new Conhecidos(((ServerLevel) p.level()).getGameRules().get(ModRegras.MAPA_MOSTRA_GALETOS), Lugares.de(p));
		if (!agora.equals(MANDADO.put(p.getUUID(), agora)))
			ServerPlayNetworking.send(p, agora);
	}
}
