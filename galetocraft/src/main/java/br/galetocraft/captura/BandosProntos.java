package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.cura.Saude;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Três Bandos prontos (cartão 30): cada um é só a lista de quem entra, na ordem. Os galetos continuam no bando ou no plantel;
 * quem saiu do plantel deixa a vaga vazia. O servidor confere cada pedido; durante uma Rinha nada muda.
 */
public final class BandosProntos {
	public static final int QUANTOS = 3;

	private static final Codec<List<List<UUID>>> CODEC = UUIDUtil.CODEC.listOf().listOf();

	public static final AttachmentType<List<List<UUID>>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("bandos_prontos"),
			b -> b.persistent(CODEC).initializer(List::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	private BandosProntos() {}

	/** Cliente → servidor: guarda o bando de agora na vaga ({@code guardar}) ou troca de time para o que está nela. */
	public record Pedido(boolean guardar, int vaga) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("bando_pronto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, Pedido::guardar, ByteBufCodecs.VAR_INT, Pedido::vaga, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		GaletocraftMod.LOGGER.debug("Bandos prontos: {}", TIPO);
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> atender(ctx.player(), p));
	}

	/** Quem está guardado nesta vaga, na ordem (vazio = vaga nunca usada). */
	public static List<UUID> de(Player jogador, int vaga) {
		final List<List<UUID>> todos = jogador.getAttachedOrElse(TIPO, List.of());
		return vaga >= 0 && vaga < todos.size() ? todos.get(vaga) : List.of();
	}

	/** Atende o pedido, se ele vale: vaga que existe, fora de Rinha e com alguém para entrar. */
	public static void atender(ServerPlayer jogador, Pedido p) {
		if (p.vaga() < 0 || p.vaga() >= QUANTOS || GerenciadorRinhas.emRinha(jogador))
			return;
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		if (p.guardar()) {
			if (eq.equipe().isEmpty())
				return;
			final List<List<UUID>> todos = new ArrayList<>();
			for (int i = 0; i < QUANTOS; i++)
				todos.add(i == p.vaga() ? eq.equipe().stream().map(EquipeTreinador.Guardado::id).toList() : de(jogador, i));
			jogador.setAttached(TIPO, List.copyOf(todos));
			return;
		}
		final EquipeTreinador depois = eq.comBando(de(jogador, p.vaga()));
		if (depois == null || !Caixas.pertoDela(jogador))
			return;
		EquipeTreinador.gravar(jogador, depois);
		Saude.soOBando(jogador);
		Vozes.tocar(Vozes.Som.CHAMADO, jogador.level(), jogador, depois.equipe().get(0).especie(), 0.6f);
	}
}
