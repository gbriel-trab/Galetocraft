package br.galetocraft.casa;

import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * O galeto pequeno debaixo do braço de um jogador. Não existe criatura nenhuma no mundo: é uma anotação no jogador, que todos em
 * volta recebem, e cada computador desenha o galeto ali. Assim nada o derruba: nado, barco, cama, portal. Fica com o jogador
 * quando ele sai do mundo; ao morrer, volta para o Bando.
 */
public record Colo(UUID galeto, String especie) {
	private static final Codec<Colo> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("galeto").forGetter(Colo::galeto),
			Codec.STRING.fieldOf("especie").forGetter(Colo::especie)).apply(i, Colo::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, Colo> PACOTE = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Colo::galeto,
			ByteBufCodecs.STRING_UTF8, Colo::especie, Colo::new);

	public static final AttachmentType<Colo> TIPO = AttachmentRegistry.create(GaletocraftMod.id("no_braco"),
			b -> b.persistent(CODEC).syncWith(PACOTE, AttachmentSyncPredicate.all()));

	/** Quem este jogador leva no braço agora (null = ninguém). Vale nos dois lados. */
	public static Colo de(Player jogador) {
		return jogador.getAttached(TIPO);
	}

	/** O braço que carrega: o que não segura a ferramenta (o esquerdo, para quem é destro). */
	public static boolean bracoEsquerdo(HumanoidArm principal) {
		return principal != HumanoidArm.LEFT;
	}

	/** O lugar dele no mundo, debaixo do braço: é dali que ele pula para a arena. */
	static Vec3 lugar(Player jogador, String especie) {
		final ColoFichas.Braco b = ColoFichas.braco(especie);
		final double lado = (b == null ? 0.44 : b.lado()) * (bracoEsquerdo(jogador.getMainArm()) ? 1 : -1);
		return jogador.position().add(new Vec3(lado, 1.35 + (b == null ? -0.7 : b.cima()), 0.1).yRot(-jogador.yBodyRot * Mth.DEG_TO_RAD));
	}
}
