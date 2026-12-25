package br.galetocraft.trabalho.companheiro;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.trabalho.Talento;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * Quem anda ao lado desta pessoa. Fica anotado nela: ao voltar para o mundo, ele volta junto; e a tela dela sabe quem está fora.
 * Morreu, ele volta para o Bando.
 */
public record Dupla(UUID galeto, String especie) {
	private static final Codec<Dupla> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("galeto").forGetter(Dupla::galeto),
			Codec.STRING.fieldOf("especie").forGetter(Dupla::especie)).apply(i, Dupla::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, Dupla> PACOTE = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Dupla::galeto, ByteBufCodecs.STRING_UTF8, Dupla::especie, Dupla::new);

	public static final AttachmentType<Dupla> TIPO = AttachmentRegistry.create(GaletocraftMod.id("ao_lado"), b -> b.persistent(CODEC).syncWith(PACOTE, AttachmentSyncPredicate.targetOnly()));

	/** Quantas vezes a pessoa já pediu cada trabalho com a tecla: quem já sabe não precisa mais da dica. */
	public static final AttachmentType<Map<String, Integer>> PEDIDOS = AttachmentRegistry.create(GaletocraftMod.id("ajudas_pedidas"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).initializer(Map::of).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(Codec.unboundedMap(Codec.STRING, Codec.INT)), AttachmentSyncPredicate.targetOnly()));

	/** Quantas vezes ela já pediu este trabalho. Vale nos dois lados. */
	public static int pedidos(Player quem, Talento t) {
		return quem.getAttachedOrElse(PEDIDOS, Map.of()).getOrDefault(t.id(), 0);
	}

	/** Já usou a tecla da ajuda alguma vez na vida? */
	public static boolean jaPediu(Player quem) {
		return !quem.getAttachedOrElse(PEDIDOS, Map.of()).isEmpty();
	}

	static void pediu(Player quem, Talento t) {
		final Map<String, Integer> m = new HashMap<>(quem.getAttachedOrElse(PEDIDOS, Map.of()));
		m.merge(t.id(), 1, Integer::sum);
		quem.setAttached(PEDIDOS, Map.copyOf(m));
	}
}
