package br.galetocraft.captura;

import br.galetocraft.GaletocraftMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** O que se usa no mato: Quirera, Café Coado, Vassoura Atrás da Porta, Apito de Taquara e a Pena Mestra que cada Mestre deixa. */
public final class CoisasDoMato {
	/** Quirera no chão: os grãos aparecem ali e, quando alguém começa a comer, vão sumindo. */
	public record Milho(Vec3 onde, boolean comendo) implements CustomPacketPayload {
		public static final Type<Milho> TIPO = new Type<>(GaletocraftMod.id("milho"));
		static final StreamCodec<RegistryFriendlyByteBuf, Milho> CODEC = StreamCodec.composite(Vec3.STREAM_CODEC, Milho::onde, ByteBufCodecs.BOOL, Milho::comendo, Milho::new);

		/** A todos que veem quem vai comer. */
		static void mostrar(Entity quem, Vec3 onde, boolean comendo) {
			PlayerLookup.tracking(quem).forEach(p -> ServerPlayNetworking.send(p, new Milho(onde, comendo)));
		}

		@Override
		public Type<Milho> type() {
			return TIPO;
		}
	}

	/** O Apito achou este galeto: penas douradas até ele, e ele no mapa por estes tiques. */
	public record Apito(int galeto, Vec3 onde, int noMapa) implements CustomPacketPayload {
		public static final Type<Apito> TIPO = new Type<>(GaletocraftMod.id("apito"));
		static final StreamCodec<RegistryFriendlyByteBuf, Apito> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Apito::galeto, Vec3.STREAM_CODEC, Apito::onde,
				ByteBufCodecs.VAR_INT, Apito::noMapa, Apito::new);

		@Override
		public Type<Apito> type() {
			return TIPO;
		}
	}

	private CoisasDoMato() {}

	public static void registrar() {
		PayloadTypeRegistry.playS2C().register(Milho.TIPO, Milho.CODEC);
		PayloadTypeRegistry.playS2C().register(Apito.TIPO, Apito.CODEC);
		QuireraGoal.registrar();
		ApitoItem.registrar();
		VassouraBlock.carregar();
		PenasMestras.registrar();
	}
}
