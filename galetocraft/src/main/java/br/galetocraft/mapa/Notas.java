package br.galetocraft.mapa;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Os lugares que a própria pessoa marcou no mapa, com nome e desenho. Ficam salvos com ela e só ela vê. */
public final class Notas {
	/** Quantos desenhos há: sprites mapa/nota_0 a nota_7. */
	public static final int DESENHOS = 8;
	/** Até quantas letras tem o nome: cabe o do maior bioma do jogo. */
	public static final int NOME = 40;

	/** Uma marca. O lugar visto de cima é a identidade dela: marcar de novo ali troca o nome e o desenho. */
	public record Nota(ResourceKey<Level> mundo, BlockPos onde, String nome, int desenho) {
		static final Codec<Nota> CODEC = RecordCodecBuilder.create(i -> i.group(Level.RESOURCE_KEY_CODEC.fieldOf("mundo").forGetter(Nota::mundo),
				BlockPos.CODEC.fieldOf("onde").forGetter(Nota::onde), Codec.STRING.optionalFieldOf("nome", "").forGetter(Nota::nome),
				Codec.INT.optionalFieldOf("desenho", 0).forGetter(Nota::desenho)).apply(i, Nota::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Nota> REDE = StreamCodec.composite(ResourceKey.streamCodec(Registries.DIMENSION), Nota::mundo,
				BlockPos.STREAM_CODEC, Nota::onde, ByteBufCodecs.stringUtf8(4 * NOME), Nota::nome, ByteBufCodecs.VAR_INT, Nota::desenho, Nota::new);

		public boolean mesmoLugar(Nota outra) {
			return mundo == outra.mundo && onde.getX() == outra.onde.getX() && onde.getZ() == outra.onde.getZ();
		}
	}

	private static final AttachmentType<List<Nota>> TIPO = AttachmentRegistry.create(GaletocraftMod.id("notas_do_mapa"),
			b -> b.persistent(Nota.CODEC.listOf()).initializer(List::of).copyOnDeath()
					.syncWith(Nota.REDE.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly()));

	private Notas() {}

	/** Cliente → servidor: guarda esta marca ({@code fica}) ou apaga a que está neste lugar. */
	public record Mexer(Nota nota, boolean fica) implements CustomPacketPayload {
		public static final Type<Mexer> PEDIDO = new Type<>(GaletocraftMod.id("mapa_nota"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mexer> CODEC = StreamCodec.composite(Nota.REDE, Mexer::nota, ByteBufCodecs.BOOL,
				Mexer::fica, Mexer::new);

		@Override
		public Type<Mexer> type() {
			return PEDIDO;
		}
	}

	static void registrar() {
		PayloadTypeRegistry.playC2S().register(Mexer.PEDIDO, Mexer.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mexer.PEDIDO, (m, ctx) -> atender(ctx.player(), m));
	}

	public static List<Nota> de(Player p) {
		return p.getAttachedOrElse(TIPO, List.of());
	}

	/** Guarda ou apaga, se o pedido vale: lugar que existe, nome limpo, desenho da lista e vaga. Devolve se mudou alguma coisa. */
	public static boolean atender(ServerPlayer p, Mexer m) {
		final Nota pedida = m.nota();
		final List<Nota> l = new ArrayList<>(de(p));
		final int i = l.stream().filter(pedida::mesmoLugar).findFirst().map(l::indexOf).orElse(-1);
		if (!m.fica()) {
			if (i < 0)
				return false;
			l.remove(i);
		} else {
			if (pedida.desenho() < 0 || pedida.desenho() >= DESENHOS || p.level().getServer().getLevel(pedida.mundo()) == null
					|| !Level.isInSpawnableBounds(pedida.onde()) || i < 0 && l.size() >= DadosMapa.get().notas())
				return false;
			final Nota nova = new Nota(pedida.mundo(), pedida.onde().immutable(), Apelidos.limpar(pedida.nome(), NOME), pedida.desenho());
			if (i < 0)
				l.add(nova);
			else
				l.set(i, nova);
		}
		p.setAttached(TIPO, List.copyOf(l));
		return true;
	}
}
