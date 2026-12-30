package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * O escolhido: o galeto do Bando com quem a pessoa está agora. É dele que falam todas as teclas (soltar, levar, ajudar) e é ele que entra
 * primeiro na Rinha. Trocar de escolhido não mexe na ordem do Bando: cada um continua no lugar dele na barra do time.
 */
public final class Escolhido {
	/** Quem ela escolheu. Se ele saiu do Bando, ou se ela nunca escolheu, vale o primeiro. */
	private static final AttachmentType<UUID> TIPO = AttachmentRegistry.create(GaletocraftMod.id("escolhido"),
			b -> b.persistent(UUIDUtil.CODEC).copyOnDeath().syncWith(UUIDUtil.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	private Escolhido() {}

	/** Cliente → servidor: agora é este. */
	public record Pedido(UUID galeto) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("escolher_galeto"));
		static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Pedido::galeto, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	static void registrar() {
		GaletocraftMod.LOGGER.debug("Escolhido: {}", TIPO);
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> {
			if (escolher(ctx.player(), p.galeto()))
				Guia.marcar(ctx.player(), Passo.TROCAR);
		});
	}

	/** Passa a ser este. Devolve false se ele não está no Bando ou se já era ele. */
	public static boolean escolher(ServerPlayer p, UUID galeto) {
		final Guardado antes = de(p);
		if (antes == null || EquipeTreinador.de(p).equipe().stream().noneMatch(g -> g.id().equals(galeto)))
			return false;
		p.setAttached(TIPO, galeto);
		return !antes.id().equals(galeto);
	}

	/** Quem esta pessoa escolheu, esteja ele no Bando ou não. */
	public static @Nullable UUID qual(Player p) {
		return p.getAttached(TIPO);
	}

	/** O escolhido desta pessoa (null = o Bando está vazio). */
	public static @Nullable Guardado de(Player p) {
		return de(EquipeTreinador.de(p).equipe(), p.getAttached(TIPO));
	}

	/** O escolhido deste Bando: este, se está nele; senão, o primeiro. */
	public static @Nullable Guardado de(List<Guardado> bando, @Nullable UUID qual) {
		return bando.stream().filter(g -> g.id().equals(qual)).findFirst().orElse(bando.isEmpty() ? null : bando.getFirst());
	}

	/** O Bando na ordem em que entra na Rinha: o escolhido e, depois dele, os outros como estão na barra. */
	public static List<Guardado> time(Player p) {
		return time(EquipeTreinador.de(p).equipe(), p.getAttached(TIPO));
	}

	public static List<Guardado> time(List<Guardado> bando, @Nullable UUID qual) {
		final Guardado ele = de(bando, qual);
		if (ele == null || ele == bando.getFirst())
			return bando;
		final List<Guardado> l = new ArrayList<>(bando);
		l.remove(ele);
		l.addFirst(ele);
		return List.copyOf(l);
	}
}
