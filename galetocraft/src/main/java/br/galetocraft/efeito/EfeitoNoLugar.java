package br.galetocraft.efeito;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Servidor → quem vê o galeto: um efeito 3D num lugar do mundo, e não em volta de um corpo (a Pancada de Mestre no bloco que ele quebra).
 *
 * @param qual o sinal, sem o "sinal:" ("pancada_fogo")
 * @param de   o galeto que o fez
 */
public record EfeitoNoLugar(String qual, int de, Vec3 onde) implements CustomPacketPayload {
	public static final Type<EfeitoNoLugar> TIPO = new Type<>(GaletocraftMod.id("efeito_no_lugar"));
	static final StreamCodec<RegistryFriendlyByteBuf, EfeitoNoLugar> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, EfeitoNoLugar::qual,
			ByteBufCodecs.VAR_INT, EfeitoNoLugar::de, Vec3.STREAM_CODEC, EfeitoNoLugar::onde, EfeitoNoLugar::new);

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(TIPO, CODEC);
	}

	@Override
	public Type<EfeitoNoLugar> type() {
		return TIPO;
	}

	public static void soltar(ServerLevel mundo, String qual, Entity de, Vec3 onde) {
		final EfeitoNoLugar e = new EfeitoNoLugar(qual, de.getId(), onde);
		PlayerLookup.tracking(mundo, de.blockPosition()).stream().filter(p -> p.position().closerThan(onde, 48)).forEach(p -> ServerPlayNetworking.send(p, e));
	}
}
